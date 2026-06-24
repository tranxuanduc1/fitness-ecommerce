package com.duc.commerce_core_service.checkout.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum CheckoutSessionStatus implements TransitionableStatus<CheckoutSessionStatus> {
    PREPARED,
    RESERVED,
    COMPLETED,
    EXPIRED,
    CANCELLED;

    @Override
    public Set<CheckoutSessionStatus> allowedTransitions() {
        return switch (this) {
            case PREPARED -> EnumSet.of(RESERVED, COMPLETED, CANCELLED, EXPIRED);
            case RESERVED -> EnumSet.of(COMPLETED, CANCELLED, EXPIRED);
            case COMPLETED, EXPIRED, CANCELLED -> EnumSet.noneOf(CheckoutSessionStatus.class);
        };
    }
}
