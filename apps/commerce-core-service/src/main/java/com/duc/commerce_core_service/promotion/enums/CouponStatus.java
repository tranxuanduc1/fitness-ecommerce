package com.duc.commerce_core_service.promotion.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum CouponStatus implements TransitionableStatus<CouponStatus> {
    ACTIVE,
    INACTIVE,
    EXHAUSTED,
    EXPIRED;

    @Override
    public Set<CouponStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(INACTIVE, EXPIRED, EXHAUSTED);
            case INACTIVE -> EnumSet.of(ACTIVE, EXPIRED);
            case EXHAUSTED -> EnumSet.of(ACTIVE, INACTIVE);
            case EXPIRED -> EnumSet.noneOf(CouponStatus.class);
        };
    }
}
