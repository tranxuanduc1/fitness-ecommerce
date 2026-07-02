package com.duc.order_payment_service.payment.provider;

import java.util.Map;

import com.duc.order_payment_service.order.entity.Order;
import com.duc.order_payment_service.payment.dto.request.CheckoutPaymentRequest;
import com.duc.order_payment_service.payment.entity.PaymentTransaction;

import com.fasterxml.jackson.databind.JsonNode;

public interface PaymentProviderAdapter {

    String providerKey();

    PaymentCheckoutData createCheckout(Order order, PaymentTransaction transaction, CheckoutPaymentRequest request);

    WebhookNormalizationResult normalizeWebhook(String provider, JsonNode payload, String signatureHeader);

    default String fallbackProviderKey() {
        return "generic";
    }

    default Map<String, Object> enrichMetadata(Map<String, Object> metadata) {
        return metadata;
    }
}
