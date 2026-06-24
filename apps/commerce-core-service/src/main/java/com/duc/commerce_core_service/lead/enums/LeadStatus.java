package com.duc.commerce_core_service.lead.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum LeadStatus implements TransitionableStatus<LeadStatus> {
    NEW,
    ASSIGNED,
    CONTACTED,
    QUALIFIED,
    CLOSED,
    CANCELLED;

    @Override
    public Set<LeadStatus> allowedTransitions() {
        return switch (this) {
            case NEW -> EnumSet.of(ASSIGNED, CONTACTED, CLOSED, CANCELLED);
            case ASSIGNED -> EnumSet.of(CONTACTED, QUALIFIED, CLOSED, CANCELLED);
            case CONTACTED -> EnumSet.of(QUALIFIED, CLOSED, CANCELLED);
            case QUALIFIED -> EnumSet.of(CLOSED, CANCELLED);
            case CLOSED, CANCELLED -> EnumSet.noneOf(LeadStatus.class);
        };
    }
}
