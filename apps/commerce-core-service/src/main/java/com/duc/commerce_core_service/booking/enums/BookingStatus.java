package com.duc.commerce_core_service.booking.enums;

import com.duc.commerce_core_service.common.status.TransitionableStatus;

import java.util.EnumSet;
import java.util.Set;

public enum BookingStatus implements TransitionableStatus<BookingStatus> {
    PENDING_CONFIRMATION,
    CONFIRMED,
    COMPLETED,
    CANCELLED,
    NO_SHOW;

    @Override
    public Set<BookingStatus> allowedTransitions() {
        return switch (this) {
            case PENDING_CONFIRMATION -> EnumSet.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> EnumSet.of(COMPLETED, CANCELLED, NO_SHOW);
            case COMPLETED, CANCELLED, NO_SHOW -> EnumSet.noneOf(BookingStatus.class);
        };
    }
}
