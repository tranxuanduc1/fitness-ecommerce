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

@Service
public class PromotionService {

    private final PromotionRepository repository;
    private final PromotionMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;

    public PromotionService(PromotionRepository repository, PromotionMapper mapper, PaginationHelper paginationHelper, AuditLogService auditLogService) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public PromotionResponse create(CreatePromotionRequest request) {
        if (repository.existsByPromotionCodeAndDeletedAtIsNull(request.promotionCode())) {
            throw new BusinessException(ErrorCode.PROMOTION_ALREADY_EXISTS, "Promotion code already exists: " + request.promotionCode());
        }
        Promotion saved = repository.save(mapper.toEntity(request));
        auditLogService.recordAdminAction("PROMOTION_CREATED", "Promotion", saved.getId(), null, snapshot(saved));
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
        return repository.save(promotion);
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
        return mapper.toResponse(saved);
    }

    @Transactional
    public Promotion updateStatus(UUID id, PromotionStatus status) {
        Promotion promotion = findActiveById(id);
        Map<String, Object> before = snapshot(promotion);
        transitionStatus(promotion, status);
        Promotion saved = repository.save(promotion);
        auditLogService.recordAdminAction("PROMOTION_UPDATED", "Promotion", saved.getId(), before, snapshot(saved));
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

}
