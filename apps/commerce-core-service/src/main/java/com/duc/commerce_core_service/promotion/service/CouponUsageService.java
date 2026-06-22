package com.duc.commerce_core_service.promotion.service;

import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.promotion.dto.request.CouponUsageSearchRequest;
import com.duc.commerce_core_service.promotion.dto.request.RecordCouponUsageRequest;
import com.duc.commerce_core_service.promotion.dto.response.CouponUsageResponse;
import com.duc.commerce_core_service.promotion.entity.Coupon;
import com.duc.commerce_core_service.promotion.entity.CouponUsage;
import com.duc.commerce_core_service.promotion.mapper.CouponUsageMapper;
import com.duc.commerce_core_service.promotion.repository.CouponUsageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CouponUsageService {

    private final CouponUsageRepository repository;
    private final CouponService couponService;
    private final CouponUsageMapper mapper;

    public CouponUsageService(CouponUsageRepository repository, CouponService couponService, CouponUsageMapper mapper) {
        this.repository = repository;
        this.couponService = couponService;
        this.mapper = mapper;
    }

    @Transactional
    public CouponUsageResponse recordUsage(RecordCouponUsageRequest request) {
        return mapper.toResponse(recordUsage(request.couponCode(), request.customerId(), request.cartId(),
                request.checkoutSessionId(), request.usedAmount()));
    }

    @Transactional
    public CouponUsage recordUsage(
            String couponCode,
            UUID customerId,
            UUID cartId,
            UUID checkoutSessionId,
            BigDecimal usedAmount
    ) {
        Coupon coupon = couponService.validateUsable(couponCode, customerId);

        CouponUsage usage = new CouponUsage();
        usage.setCoupon(coupon);
        usage.setCustomerId(customerId);
        usage.setCartId(cartId);
        usage.setCheckoutSessionId(checkoutSessionId);
        usage.setUsedAmount(usedAmount == null ? BigDecimal.ZERO : usedAmount);
        usage.setUsedAt(OffsetDateTime.now());

        CouponUsage saved = repository.save(usage);
        couponService.increaseUsedCount(coupon.getId());
        return saved;
    }

    @Transactional(readOnly = true)
    public CouponUsage getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.COUPON_USAGE_NOT_FOUND,
                        "Coupon usage not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public CouponUsageResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public List<CouponUsage> listByCoupon(UUID couponId) {
        return repository.findByCouponId(couponId);
    }

    @Transactional(readOnly = true)
    public List<CouponUsageResponse> listResponseByCoupon(UUID couponId) {
        return listByCoupon(couponId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<CouponUsage> search(UUID couponId, UUID customerId, UUID cartId, UUID checkoutSessionId, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (couponId != null) {
            return repository.findByCouponId(couponId, pageable);
        }

        if (customerId != null) {
            return repository.findByCustomerId(customerId, pageable);
        }

        if (cartId != null) {
            return repository.findByCartId(cartId, pageable);
        }

        if (checkoutSessionId != null) {
            return repository.findByCheckoutSessionId(checkoutSessionId, pageable);
        }

        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<CouponUsageResponse> search(CouponUsageSearchRequest request) {
        return search(request.couponId(), request.customerId(), request.cartId(), request.checkoutSessionId(),
                request.page(), request.pageSize()).map(mapper::toResponse);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
