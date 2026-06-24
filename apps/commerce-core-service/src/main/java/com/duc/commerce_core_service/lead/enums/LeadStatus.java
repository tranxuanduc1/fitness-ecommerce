package com.duc.commerce_core_service.lead.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum LeadStatus implements TransitionableStatus<LeadStatus> {
    NEW,
    CONTACTED,
    QUALIFIED,
    CONVERTED,
    CLOSED;

    @Override
    public Set<LeadStatus> allowedTransitions() {
        return switch (this) {
            case NEW -> EnumSet.of(CONTACTED, CLOSED);
            case CONTACTED -> EnumSet.of(QUALIFIED, CLOSED);
            case QUALIFIED -> EnumSet.of(CONVERTED, CLOSED);
            case CONVERTED, CLOSED -> EnumSet.noneOf(LeadStatus.class);
        };
    }
}
