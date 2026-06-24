package com.duc.commerce_core_service.promotion.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum PromotionStatus implements TransitionableStatus<PromotionStatus> {
    ACTIVE,
    INACTIVE,
    EXPIRED;

    @Override
    public Set<PromotionStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(INACTIVE, EXPIRED);
            case INACTIVE -> EnumSet.of(ACTIVE, EXPIRED);
            case EXPIRED -> EnumSet.noneOf(PromotionStatus.class);
        };
    }
}
