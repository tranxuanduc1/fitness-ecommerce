package com.duc.commerce_core_service.promotion.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.promotion.dto.request.CreatePromotionRequest;
import com.duc.commerce_core_service.promotion.dto.request.PromotionSearchRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdatePromotionRequest;
import com.duc.commerce_core_service.promotion.dto.response.PromotionResponse;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.enums.DiscountType;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import com.duc.commerce_core_service.promotion.mapper.PromotionMapper;
import com.duc.commerce_core_service.promotion.repository.PromotionRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.event.CommerceEventFactory;
import com.duc.commerce_core_service.event.DomainEventPublisher;
import com.duc.commerce_core_service.promotion.repository.PromotionTargetRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;

@Service
public class PromotionService {

    private final PromotionRepository repository;
    private final PromotionMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;
    private final PromotionTargetRepository targetRepository;
    private final SkuRepository skuRepository;
    private final DomainEventPublisher domainEventPublisher;
    private final CommerceEventFactory eventFactory;

    @Autowired
    public PromotionService(PromotionRepository repository, PromotionMapper mapper, PaginationHelper paginationHelper,
                            AuditLogService auditLogService, PromotionTargetRepository targetRepository,
                            SkuRepository skuRepository, DomainEventPublisher domainEventPublisher,
                            CommerceEventFactory eventFactory) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
        this.targetRepository = targetRepository;
        this.skuRepository = skuRepository;
        this.domainEventPublisher = domainEventPublisher;
        this.eventFactory = eventFactory;
    }

    public PromotionService(PromotionRepository repository, PromotionMapper mapper, PaginationHelper paginationHelper,
                            AuditLogService auditLogService) {
        this(repository, mapper, paginationHelper, auditLogService, null, null, null, null);
    }

    @Transactional
    public PromotionResponse create(CreatePromotionRequest request) {
        if (repository.existsByPromotionCodeAndDeletedAtIsNull(request.promotionCode())) {
            throw new BusinessException(ErrorCode.PROMOTION_ALREADY_EXISTS, "Promotion code already exists: " + request.promotionCode());
        }
        Promotion saved = repository.save(mapper.toEntity(request));
        auditLogService.recordAdminAction("PROMOTION_CREATED", "Promotion", saved.getId(), null, snapshot(saved));
        publish(saved, List.of("created"));
        return mapper.toResponse(saved);
    }

    @Transactional
    public Promotion create(
            String promotionCode,
            String name,
            String description,
            DiscountType discountType,
            BigDecimal discountValue,
            BigDecimal maxDiscountAmount,
            BigDecimal minOrderAmount,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
        if (repository.existsByPromotionCodeAndDeletedAtIsNull(promotionCode)) {
            throw new BusinessException(ErrorCode.PROMOTION_ALREADY_EXISTS, "Promotion code already exists: " + promotionCode);
        }

        Promotion promotion = new Promotion();
        promotion.setPromotionCode(promotionCode);
        promotion.setName(name);
        promotion.setDescription(description);
        promotion.setDiscountType(discountType);
        promotion.setDiscountValue(discountValue);
        promotion.setMaxDiscountAmount(maxDiscountAmount);
        promotion.setMinOrderAmount(minOrderAmount);
        promotion.setStartsAt(startsAt == null ? OffsetDateTime.now() : startsAt);
        promotion.setEndsAt(endsAt);
        promotion.setStatus(PromotionStatus.ACTIVE);
        Promotion saved = repository.save(promotion);
        publish(saved, List.of("created"));
        return saved;
    }

    @Transactional(readOnly = true)
    public Promotion getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public PromotionResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public Promotion getByCode(String promotionCode) {
        return repository.findByPromotionCodeAndDeletedAtIsNull(promotionCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PROMOTION_NOT_FOUND,
                        "Promotion not found with code: " + promotionCode
                ));
    }

    @Transactional(readOnly = true)
    public PromotionResponse getResponseByCode(String promotionCode) {
        return mapper.toResponse(getByCode(promotionCode));
    }

    @Transactional(readOnly = true)
    public Page<Promotion> search(String keyword, PromotionStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(normalize(keyword), status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<PromotionResponse> search(PromotionSearchRequest request) {
        return search(request.keyword(), request.status(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional
    public PromotionResponse update(UUID id, UpdatePromotionRequest request) {
        Promotion promotion = findActiveById(id);
        Map<String, Object> before = snapshot(promotion);
        mapper.updateEntity(promotion, request);
        Promotion saved = repository.save(promotion);
        auditLogService.recordAdminAction("PROMOTION_UPDATED", "Promotion", saved.getId(), before, snapshot(saved));
        publish(saved, changedFields(before, snapshot(saved)));
        return mapper.toResponse(saved);
    }

    @Transactional
    public Promotion updateStatus(UUID id, PromotionStatus status) {
        Promotion promotion = findActiveById(id);
        Map<String, Object> before = snapshot(promotion);
        transitionStatus(promotion, status);
        Promotion saved = repository.save(promotion);
        auditLogService.recordAdminAction("PROMOTION_UPDATED", "Promotion", saved.getId(), before, snapshot(saved));
        publish(saved, changedFields(before, snapshot(saved)));
        return saved;
    }

    @Transactional
    public PromotionResponse updateStatusResponse(UUID id, PromotionStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional
    public void delete(UUID id) {
        Promotion promotion = findActiveById(id);
        Map<String, Object> before = snapshot(promotion);
        promotion.setDeletedAt(OffsetDateTime.now());
        repository.save(promotion);
        auditLogService.recordAdminAction("PROMOTION_DELETED", "Promotion", promotion.getId(), before, snapshot(promotion));
        publish(promotion, List.of("deleted_at"));
    }

    Promotion findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PROMOTION_NOT_FOUND,
                        "Promotion not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private void transitionStatus(Promotion promotion, PromotionStatus target) {
        promotion.getStatus().ensureCanTransitionTo(target, "promotion " + promotion.getId());
        promotion.setStatus(target);
    }

    private Map<String, Object> snapshot(Promotion promotion) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", promotion.getId());
        data.put("promotionCode", promotion.getPromotionCode());
        data.put("name", promotion.getName());
        data.put("status", promotion.getStatus());
        data.put("discountType", promotion.getDiscountType());
        data.put("discountValue", promotion.getDiscountValue());
        data.put("maxDiscountAmount", promotion.getMaxDiscountAmount());
        data.put("minOrderAmount", promotion.getMinOrderAmount());
        data.put("startsAt", promotion.getStartsAt());
        data.put("endsAt", promotion.getEndsAt());
        data.put("deletedAt", promotion.getDeletedAt());
        return data;
    }

    void publishTargetsChanged(Promotion promotion) {
        publish(promotion, List.of("affected_skus"));
    }

    private void publish(Promotion promotion, List<String> changedFields) {
        if (domainEventPublisher == null || eventFactory == null) return;
        List<String> affectedSkus = List.of();
        if (targetRepository != null && skuRepository != null) {
            List<UUID> skuIds = targetRepository.findByPromotionId(promotion.getId()).stream()
                    .filter(target -> target.getTargetScope() == PromotionTargetScope.SKU)
                    .map(target -> target.getTargetId()).toList();
            affectedSkus = skuRepository.findAllById(skuIds).stream().map(sku -> sku.getSkuCode()).toList();
        }
        // Keep messages bounded. Consumers re-fetch the promotion when the explicit SKU list is too large.
        if (affectedSkus.size() > 100) affectedSkus = null;
        domainEventPublisher.publish(eventFactory.promotionUpdated(promotion, affectedSkus, changedFields));
    }

    private List<String> changedFields(Map<String, Object> before, Map<String, Object> after) {
        List<String> changed = new ArrayList<>();
        Map<String, String> eventNames = Map.of(
                "name", "name", "status", "status", "discountType", "promotion_type",
                "startsAt", "start_at", "endsAt", "end_at", "discountValue", "discount_value");
        eventNames.forEach((entityField, eventField) -> {
            if (!java.util.Objects.equals(before.get(entityField), after.get(entityField))) changed.add(eventField);
        });
        return changed;
    }

}
