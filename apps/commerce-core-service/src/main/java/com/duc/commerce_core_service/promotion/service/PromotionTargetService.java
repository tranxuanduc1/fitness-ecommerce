package com.duc.commerce_core_service.promotion.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.promotion.dto.request.CreatePromotionTargetRequest;
import com.duc.commerce_core_service.promotion.dto.request.PromotionTargetSearchRequest;
import com.duc.commerce_core_service.promotion.dto.response.PromotionTargetResponse;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.entity.PromotionTarget;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import com.duc.commerce_core_service.promotion.mapper.PromotionTargetMapper;
import com.duc.commerce_core_service.promotion.repository.PromotionTargetRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class PromotionTargetService {

    private final PromotionTargetRepository repository;
    private final PromotionService promotionService;
    private final PromotionTargetMapper mapper;
    private final PaginationHelper paginationHelper;

    public PromotionTargetService(PromotionTargetRepository repository, PromotionService promotionService, PromotionTargetMapper mapper, PaginationHelper paginationHelper) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.promotionService = promotionService;
        this.mapper = mapper;
    }

    @Transactional
    public PromotionTargetResponse create(CreatePromotionTargetRequest request) {
        return mapper.toResponse(create(request.promotionId(), request.targetScope(), request.targetId()));
    }

    @Transactional
    public PromotionTarget create(UUID promotionId, PromotionTargetScope targetScope, UUID targetId) {
        if (repository.existsByPromotionIdAndTargetScopeAndTargetId(promotionId, targetScope, targetId)) {
            throw new BusinessException(
                    ErrorCode.PROMOTION_TARGET_ALREADY_EXISTS,
                    "Promotion target already exists for promotion: " + promotionId
            );
        }

        Promotion promotion = promotionService.findActiveById(promotionId);
        PromotionTarget target = new PromotionTarget();
        target.setPromotion(promotion);
        target.setTargetScope(targetScope);
        target.setTargetId(targetId);
        PromotionTarget saved = repository.save(target);
        promotionService.publishTargetsChanged(promotion);
        return saved;
    }

    @Transactional(readOnly = true)
    public PromotionTarget getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PROMOTION_TARGET_NOT_FOUND,
                        "Promotion target not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public PromotionTargetResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public List<PromotionTarget> listByPromotion(UUID promotionId) {
        return repository.findByPromotionId(promotionId);
    }

    @Transactional(readOnly = true)
    public List<PromotionTargetResponse> listResponseByPromotion(UUID promotionId) {
        return listByPromotion(promotionId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PromotionTarget> listByTarget(PromotionTargetScope targetScope, UUID targetId) {
        return repository.findByTargetScopeAndTargetId(targetScope, targetId);
    }

    @Transactional(readOnly = true)
    public List<PromotionTargetResponse> listResponseByTarget(PromotionTargetScope targetScope, UUID targetId) {
        return listByTarget(targetScope, targetId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<PromotionTarget> search(UUID promotionId, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (promotionId != null) {
            return repository.findByPromotionId(promotionId, pageable);
        }

        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<PromotionTargetResponse> search(PromotionTargetSearchRequest request) {
        return search(request.promotionId(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional
    public void delete(UUID id) {
        PromotionTarget target = getById(id);
        repository.delete(target);
        promotionService.publishTargetsChanged(target.getPromotion());
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
