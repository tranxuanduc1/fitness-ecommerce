package com.duc.commerce_core_service.common.api;

import java.time.OffsetDateTime;

public record ApiResponse<T>(
        boolean success,
        T data,
        Meta meta
) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(
                true,
                data,
                new Meta(OffsetDateTime.now())
        );
    }

    public record Meta(
            OffsetDateTime timestamp
    ) {
    }
}