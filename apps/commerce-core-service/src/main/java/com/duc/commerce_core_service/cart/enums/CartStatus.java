package com.duc.commerce_core_service.cart.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum CartStatus implements TransitionableStatus<CartStatus> {
    ACTIVE,
    CHECKED_OUT,
    EXPIRED;

    @Override
    public Set<CartStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(CHECKED_OUT, EXPIRED);
            case CHECKED_OUT, EXPIRED -> EnumSet.noneOf(CartStatus.class);
        };
    }
}
