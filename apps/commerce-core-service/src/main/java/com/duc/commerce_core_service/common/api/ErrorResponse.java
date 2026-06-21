package com.duc.commerce_core_service.common.api;

import com.duc.commerce_core_service.common.exception.ErrorCode;

import java.time.OffsetDateTime;
import java.util.List;

public record ErrorResponse(
        boolean success,
        ErrorBody error,
        Meta meta
) {
    public static ErrorResponse of(ErrorCode code, String message) {
        return new ErrorResponse(
                false,
                new ErrorBody(code.name(), message, List.of()),
                new Meta(OffsetDateTime.now())
        );
    }

    public static ErrorResponse of(ErrorCode code, String message, List<FieldError> details) {
        return new ErrorResponse(
                false,
                new ErrorBody(code.name(), message, details),
                new Meta(OffsetDateTime.now())
        );
    }

    public record ErrorBody(
            String code,
            String message,
            List<FieldError> details
    ) {
    }

    public record FieldError(
            String field,
            String message
    ) {
    }

    public record Meta(
            OffsetDateTime timestamp
    ) {
    }
}