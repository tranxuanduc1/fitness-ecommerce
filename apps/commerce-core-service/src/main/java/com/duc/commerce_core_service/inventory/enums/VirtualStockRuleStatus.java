package com.duc.commerce_core_service.inventory.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum VirtualStockRuleStatus implements TransitionableStatus<VirtualStockRuleStatus> {
    ACTIVE,
    INACTIVE,
    EXPIRED;

    @Override
    public Set<VirtualStockRuleStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(INACTIVE, EXPIRED);
            case INACTIVE -> EnumSet.of(ACTIVE, EXPIRED);
            case EXPIRED -> EnumSet.noneOf(VirtualStockRuleStatus.class);
        };
    }
}
