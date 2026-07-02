package com.duc.order_payment_service.common.exception;

public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super("CONFLICT", message);
    }
}
