package com.duc.commerce_core_service.promotion.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.promotion.dto.request.CouponSearchRequest;
import com.duc.commerce_core_service.promotion.dto.request.CreateCouponRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdateCouponRequest;
import com.duc.commerce_core_service.promotion.dto.response.CouponResponse;
import com.duc.commerce_core_service.promotion.entity.Coupon;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import com.duc.commerce_core_service.promotion.mapper.CouponMapper;
import com.duc.commerce_core_service.promotion.repository.CouponRepository;
import com.duc.commerce_core_service.promotion.repository.CouponUsageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CouponService {

    private final CouponRepository repository;
    private final CouponUsageRepository usageRepository;
    private final PromotionService promotionService;
    private final CouponMapper mapper;

    public CouponService(
            CouponRepository repository,
            CouponUsageRepository usageRepository,
            PromotionService promotionService,
            CouponMapper mapper
    ) {
        this.repository = repository;
        this.usageRepository = usageRepository;
        this.promotionService = promotionService;
        this.mapper = mapper;
    }

    @Transactional
    public CouponResponse create(CreateCouponRequest request) {
        if (repository.existsByCouponCodeAndDeletedAtIsNull(request.couponCode())) {
            throw new BusinessException(ErrorCode.COUPON_ALREADY_EXISTS, "Coupon code already exists: " + request.couponCode());
        }
        Promotion promotion = request.promotionId() == null ? null : promotionService.findActiveById(request.promotionId());
        return mapper.toResponse(repository.save(mapper.toEntity(request, promotion)));
    }

    @Transactional
    public Coupon create(
            UUID promotionId,
            String couponCode,
            Integer totalQuota,
            Integer perCustomerLimit,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt
    ) {
        if (repository.existsByCouponCodeAndDeletedAtIsNull(couponCode)) {
            throw new BusinessException(ErrorCode.COUPON_ALREADY_EXISTS, "Coupon code already exists: " + couponCode);
        }

        Promotion promotion = promotionId == null ? null : promotionService.findActiveById(promotionId);
        Coupon coupon = new Coupon();
        coupon.setPromotion(promotion);
        coupon.setCouponCode(couponCode);
        coupon.setTotalQuota(totalQuota);
        coupon.setPerCustomerLimit(perCustomerLimit);
        coupon.setStartsAt(startsAt == null ? OffsetDateTime.now() : startsAt);
        coupon.setEndsAt(endsAt);
        coupon.setStatus(CouponStatus.ACTIVE);
        return repository.save(coupon);
    }

    @Transactional(readOnly = true)
    public Coupon getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public CouponResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public Coupon getByCode(String couponCode) {
        return repository.findByCouponCodeAndDeletedAtIsNull(couponCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.COUPON_NOT_FOUND,
                        "Coupon not found with code: " + couponCode
                ));
    }

    @Transactional(readOnly = true)
    public CouponResponse getResponseByCode(String couponCode) {
        return mapper.toResponse(getByCode(couponCode));
    }

    @Transactional(readOnly = true)
    public List<Coupon> listByPromotion(UUID promotionId) {
        return repository.findByPromotionIdAndDeletedAtIsNull(promotionId);
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> listResponseByPromotion(UUID promotionId) {
        return listByPromotion(promotionId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<Coupon> search(UUID promotionId, CouponStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (promotionId != null) {
            return repository.findByPromotionIdAndDeletedAtIsNull(promotionId, pageable);
        }

        if (status != null) {
            return repository.findByStatusAndDeletedAtIsNull(status, pageable);
        }

        return repository.findByDeletedAtIsNull(pageable);
    }

    @Transactional(readOnly = true)
    public Page<CouponResponse> search(CouponSearchRequest request) {
        return search(request.promotionId(), request.status(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional
    public CouponResponse update(UUID id, UpdateCouponRequest request) {
        Coupon coupon = findActiveById(id);
        Promotion promotion = request.promotionId() == null ? null : promotionService.findActiveById(request.promotionId());
        mapper.updateEntity(coupon, request, promotion);
        return mapper.toResponse(repository.save(coupon));
    }

    @Transactional(readOnly = true)
    public Coupon validateUsable(String couponCode, UUID customerId) {
        Coupon coupon = getByCode(couponCode);
        OffsetDateTime now = OffsetDateTime.now();

        if (coupon.getStatus() != CouponStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon is not active: " + couponCode);
        }

        if (coupon.getStartsAt().isAfter(now) || (coupon.getEndsAt() != null && !coupon.getEndsAt().isAfter(now))) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon is outside its usable date range: " + couponCode);
        }

        if (coupon.getTotalQuota() != null && coupon.getUsedCount() >= coupon.getTotalQuota()) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon quota has been exhausted: " + couponCode);
        }

        if (customerId != null && coupon.getPerCustomerLimit() != null
                && usageRepository.countByCouponIdAndCustomerId(coupon.getId(), customerId) >= coupon.getPerCustomerLimit()) {
            throw new BusinessException(ErrorCode.INVALID_COUPON, "Coupon customer limit has been reached: " + couponCode);
        }

        return coupon;
    }

    @Transactional
    public Coupon increaseUsedCount(UUID id) {
        Coupon coupon = findActiveById(id);
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        if (coupon.getTotalQuota() != null && coupon.getUsedCount() >= coupon.getTotalQuota()) {
            coupon.setStatus(CouponStatus.EXHAUSTED);
        }
        return repository.save(coupon);
    }

    @Transactional
    public CouponResponse increaseUsedCountResponse(UUID id) {
        return mapper.toResponse(increaseUsedCount(id));
    }

    @Transactional
    public Coupon updateStatus(UUID id, CouponStatus status) {
        Coupon coupon = findActiveById(id);
        coupon.setStatus(status);
        return repository.save(coupon);
    }

    @Transactional
    public CouponResponse updateStatusResponse(UUID id, CouponStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional
    public void delete(UUID id) {
        Coupon coupon = findActiveById(id);
        coupon.setDeletedAt(OffsetDateTime.now());
        repository.save(coupon);
    }

    Coupon findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.COUPON_NOT_FOUND,
                        "Coupon not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
