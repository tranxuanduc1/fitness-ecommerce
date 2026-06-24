package com.duc.commerce_core_service.customer.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum CustomerStatus implements TransitionableStatus<CustomerStatus> {
    ACTIVE,
    INACTIVE,
    BLOCKED;

    @Override
    public Set<CustomerStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(INACTIVE, BLOCKED);
            case INACTIVE -> EnumSet.of(ACTIVE, BLOCKED);
            case BLOCKED -> EnumSet.of(ACTIVE, INACTIVE);
        };
    }
}
