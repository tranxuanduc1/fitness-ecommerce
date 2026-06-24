package com.duc.commerce_core_service.product.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum SkuStatus implements TransitionableStatus<SkuStatus> {
    ACTIVE,
    INACTIVE,
    DISCONTINUED,
    DELETED;

    @Override
    public Set<SkuStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(INACTIVE, DISCONTINUED, DELETED);
            case INACTIVE -> EnumSet.of(ACTIVE, DISCONTINUED, DELETED);
            case DISCONTINUED -> EnumSet.of(ACTIVE, INACTIVE, DELETED);
            case DELETED -> EnumSet.noneOf(SkuStatus.class);
        };
    }
}
