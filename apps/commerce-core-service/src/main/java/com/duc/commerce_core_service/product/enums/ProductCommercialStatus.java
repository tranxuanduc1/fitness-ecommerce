package com.duc.commerce_core_service.product.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum ProductCommercialStatus implements TransitionableStatus<ProductCommercialStatus> {
    ACTIVE,
    INACTIVE,
    DELETED;

    @Override
    public Set<ProductCommercialStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(INACTIVE, DELETED);
            case INACTIVE -> EnumSet.of(ACTIVE, DELETED);
            case DELETED -> EnumSet.noneOf(ProductCommercialStatus.class);
        };
    }
}
