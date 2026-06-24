package com.duc.commerce_core_service.inventory.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum StockReservationStatus implements TransitionableStatus<StockReservationStatus> {
    ACTIVE,
    RELEASED,
    EXPIRED,
    COMPLETED;

    @Override
    public Set<StockReservationStatus> allowedTransitions() {
        return switch (this) {
            case ACTIVE -> EnumSet.of(RELEASED, EXPIRED, COMPLETED);
            case RELEASED, EXPIRED, COMPLETED -> EnumSet.noneOf(StockReservationStatus.class);
        };
    }
}
