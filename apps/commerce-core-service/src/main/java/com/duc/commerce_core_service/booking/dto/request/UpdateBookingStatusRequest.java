package com.duc.commerce_core_service.booking.dto.request;

import com.duc.commerce_core_service.booking.enums.BookingStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateBookingStatusRequest(
        @NotNull(message = "Status is required")
        BookingStatus status
) {
}
