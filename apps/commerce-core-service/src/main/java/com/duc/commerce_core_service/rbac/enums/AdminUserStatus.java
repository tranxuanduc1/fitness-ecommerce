package com.duc.commerce_core_service.rbac.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum AdminUserStatus implements TransitionableStatus<AdminUserStatus> {
    ACTIVE,
    INACTIVE,
    LOCKED;

    @Override
    public Set<AdminUserStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(INACTIVE, LOCKED);
            case INACTIVE -> EnumSet.of(ACTIVE, LOCKED);
            case LOCKED -> EnumSet.of(ACTIVE, INACTIVE);
        };
    }
}
