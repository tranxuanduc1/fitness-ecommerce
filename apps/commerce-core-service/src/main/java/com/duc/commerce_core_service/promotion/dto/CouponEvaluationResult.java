package com.duc.commerce_core_service.promotion.dto;

import com.duc.commerce_core_service.promotion.entity.Coupon;

import java.math.BigDecimal;

public record CouponEvaluationResult(
        Coupon coupon,
        BigDecimal eligibleSubtotal,
        BigDecimal discountAmount
) {
}
