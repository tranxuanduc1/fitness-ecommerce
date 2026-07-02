package com.duc.order_payment_service.payment.provider;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.duc.order_payment_service.common.util.JsonSupport;
import com.duc.order_payment_service.order.entity.Order;
import com.duc.order_payment_service.payment.dto.request.CheckoutPaymentRequest;
import com.duc.order_payment_service.payment.entity.PaymentTransaction;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class GenericPaymentProviderAdapter implements PaymentProviderAdapter {

    private final ObjectMapper objectMapper;

    public GenericPaymentProviderAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public String providerKey() {
        return "generic";
    }

    @Override
    public PaymentCheckoutData createCheckout(Order order, PaymentTransaction transaction, CheckoutPaymentRequest request) {
        String transactionRef = transaction.getTransactionRef();
        if (transactionRef == null || transactionRef.isBlank()) {
            transactionRef = "TXN-" + order.getOrderCode() + "-" + UUID.randomUUID().toString().substring(0, 8);
        }
        String provider = normalizedProvider(request.provider());
        String paymentUrl = "https://pay.local/" + provider + "/checkout/" + transactionRef;
        String qrCodeUrl = "https://pay.local/" + provider + "/qr/" + transactionRef + ".png";
        Map<String, Object> metadata = new LinkedHashMap<>();
        if (request.metadata() != null) {
            metadata.putAll(request.metadata());
        }
        metadata.put("simulated", true);
        metadata.put("provider", provider);
        metadata.put("paymentMethod", request.paymentMethod());
        return new PaymentCheckoutData(
                transactionRef,
                provider + "-" + UUID.randomUUID(),
                paymentUrl,
                qrCodeUrl,
                OffsetDateTime.now().plusMinutes(15).truncatedTo(ChronoUnit.SECONDS),
                metadata
        );
    }

    @Override
    public WebhookNormalizationResult normalizeWebhook(String provider, JsonNode payload, String signatureHeader) {
        String orderCode = firstText(payload, "orderCode", "order_code", "vnp_TxnRef", "txnRef", "transactionRef");
        String transactionRef = firstText(payload, "transactionRef", "transaction_ref", "vnp_TxnRef", "txnRef", "orderCode", "order_code");
        String providerTransactionId = firstText(payload, "providerTransactionId", "provider_transaction_id", "vnp_TransactionNo");
        String rawStatus = firstText(payload, "status", "paymentStatus", "transactionStatus", "vnp_ResponseCode", "vnp_TransactionStatus");
        String status = mapStatus(rawStatus, payload);

        Map<String, Object> normalized = new LinkedHashMap<>();
        normalized.put("provider", normalizedProvider(provider));
        normalized.put("orderCode", orderCode);
        normalized.put("transactionRef", transactionRef);
        normalized.put("providerTransactionId", providerTransactionId);
        normalized.put("status", status);
        normalized.put("rawStatus", rawStatus);
        normalized.put("signatureHeaderPresent", signatureHeader != null && !signatureHeader.isBlank());
        normalized.put("payload", JsonSupport.toMap(objectMapper, payload.toString()));

        boolean signatureValid = signatureHeader == null || !signatureHeader.isBlank() || payload.path("signatureValid").asBoolean(true);
        return new WebhookNormalizationResult(
                normalizedProvider(provider),
                orderCode,
                transactionRef,
                providerTransactionId,
                status,
                signatureValid,
                normalized,
                null
        );
    }

    private String mapStatus(String rawStatus, JsonNode payload) {
        if (rawStatus == null) {
            return payload.path("success").asBoolean(false) ? "PAID" : "PENDING";
        }
        String normalized = rawStatus.trim().toUpperCase();
        return switch (normalized) {
            case "00", "SUCCESS", "PAID", "OK", "APPROVED", "COMPLETED" -> "PAID";
            case "24", "EXPIRED" -> "EXPIRED";
            case "FAILED", "ERROR", "01", "99", "CANCELLED", "CANCELED" -> "FAILED";
            default -> "PENDING";
        };
    }

    private String firstText(JsonNode payload, String... fields) {
        for (String field : fields) {
            JsonNode value = payload.get(field);
            if (value != null && !value.isNull() && !value.asText().isBlank()) {
                return value.asText();
            }
        }
        return null;
    }

    private String normalizedProvider(String provider) {
        if (provider == null || provider.isBlank()) {
            return providerKey();
        }
        return provider.trim().toLowerCase();
    }
}
