package com.duc.commerce_core_service.booking.dto.request;

import com.duc.commerce_core_service.booking.enums.BookingStatus;

import java.util.UUID;

public record BookingSearchRequest(
        UUID customerId,
        BookingStatus status,
        String phone,
        String email,
        String showroomCode,
        Integer page,
        Integer pageSize
) {
}
