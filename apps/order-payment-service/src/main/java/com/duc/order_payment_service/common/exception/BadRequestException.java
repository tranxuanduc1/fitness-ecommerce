package com.duc.order_payment_service.common.exception;

public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super("BAD_REQUEST", message);
    }
}
