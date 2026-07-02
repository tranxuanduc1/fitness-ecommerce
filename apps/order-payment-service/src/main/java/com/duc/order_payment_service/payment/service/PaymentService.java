package com.duc.order_payment_service.payment.service;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.duc.order_payment_service.common.exception.ConflictException;
import com.duc.order_payment_service.common.exception.NotFoundException;
import com.duc.order_payment_service.common.util.JsonSupport;
import com.duc.order_payment_service.order.dto.response.OrderDetailResponse;
import com.duc.order_payment_service.order.dto.response.OrderSummaryResponse;
import com.duc.order_payment_service.order.entity.Order;
import com.duc.order_payment_service.order.enums.OrderStatus;
import com.duc.order_payment_service.order.enums.PaymentStatus;
import com.duc.order_payment_service.order.repository.OrderRepository;
import com.duc.order_payment_service.order.service.OrderService;
import com.duc.order_payment_service.outbox_event.entity.OutboxEvent;
import com.duc.order_payment_service.outbox_event.repository.OutboxEventRepository;
import com.duc.order_payment_service.payment.dto.request.CheckoutPaymentRequest;
import com.duc.order_payment_service.payment.dto.response.CheckoutPaymentResponse;
import com.duc.order_payment_service.payment.dto.response.PaymentTransactionResponse;
import com.duc.order_payment_service.payment.dto.response.PaymentWebhookLogResponse;
import com.duc.order_payment_service.payment.dto.response.PaymentWebhookProcessingResponse;
import com.duc.order_payment_service.payment.provider.PaymentCheckoutData;
import com.duc.order_payment_service.payment.provider.PaymentProviderAdapter;
import com.duc.order_payment_service.payment.provider.PaymentProviderRegistry;
import com.duc.order_payment_service.payment.provider.WebhookNormalizationResult;
import com.duc.order_payment_service.payment.entity.PaymentTransaction;
import com.duc.order_payment_service.payment.repository.PaymentTransactionRepository;
import com.duc.order_payment_service.payment.entity.PaymentWebhookLog;
import com.duc.order_payment_service.payment.repository.PaymentWebhookLogRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentWebhookLogRepository paymentWebhookLogRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final PaymentProviderRegistry paymentProviderRegistry;
    private final ObjectMapper objectMapper;
    private final OrderService orderService;

    public PaymentService(
            OrderRepository orderRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            PaymentWebhookLogRepository paymentWebhookLogRepository,
            OutboxEventRepository outboxEventRepository,
            PaymentProviderRegistry paymentProviderRegistry,
            ObjectMapper objectMapper,
            OrderService orderService
    ) {
        this.orderRepository = orderRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.paymentWebhookLogRepository = paymentWebhookLogRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.paymentProviderRegistry = paymentProviderRegistry;
        this.objectMapper = objectMapper;
        this.orderService = orderService;
    }

    @Transactional
    public CheckoutPaymentResponse createCheckout(CheckoutPaymentRequest request) {
        Order order = orderRepository.findById(request.orderId())
                .orElseThrow(() -> new NotFoundException("Order not found: " + request.orderId()));

        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.COMPLETED) {
            throw new ConflictException("Cannot create payment checkout for closed order");
        }

        PaymentTransaction latest = paymentTransactionRepository.findTopByOrderIdOrderByCreatedAtDesc(order.getId()).orElse(null);
        if (latest != null && "PENDING".equalsIgnoreCase(latest.getStatus()) && (latest.getExpiredAt() == null || latest.getExpiredAt().isAfter(OffsetDateTime.now()))) {
            return toCheckoutResponse(order, latest);
        }

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setOrderId(order.getId());
        transaction.setPaymentMethod(request.paymentMethod());
        transaction.setProvider(normalizedProvider(request.provider()));
        transaction.setAmount(order.getGrandTotal());
        transaction.setCurrency(order.getCurrency());
        transaction.setStatus("PENDING");
        transaction.setMetadata(JsonSupport.toJson(objectMapper, request.metadata() == null ? Map.of() : request.metadata()));
        transaction = paymentTransactionRepository.save(transaction);

        PaymentProviderAdapter adapter = paymentProviderRegistry.resolve(transaction.getProvider());
        PaymentCheckoutData checkoutData = adapter.createCheckout(order, transaction, request);
        transaction.setTransactionRef(checkoutData.transactionRef());
        transaction.setProviderTransactionId(checkoutData.providerTransactionId());
        transaction.setPaymentUrl(checkoutData.paymentUrl());
        transaction.setQrCodeUrl(checkoutData.qrCodeUrl());
        transaction.setExpiredAt(checkoutData.expiredAt());
        Map<String, Object> mergedMetadata = new LinkedHashMap<>();
        if (request.metadata() != null) {
            mergedMetadata.putAll(request.metadata());
        }
        if (checkoutData.metadata() != null) {
            mergedMetadata.putAll(checkoutData.metadata());
        }
        transaction.setMetadata(JsonSupport.toJson(objectMapper, mergedMetadata));
        paymentTransactionRepository.save(transaction);

        orderService.recordTimeline(order.getId(), "PAYMENT_PENDING", "Payment checkout created", "SYSTEM", null, Map.of(
                "paymentTransactionId", transaction.getId(),
                "provider", transaction.getProvider(),
                "paymentMethod", transaction.getPaymentMethod()
        ));

        orderService.enqueueOutbox(
                "payment.checkout.created",
                "commerce.payment.checkout.created",
                Map.of(
                        "orderId", order.getId(),
                        "orderCode", order.getOrderCode(),
                        "paymentTransactionId", transaction.getId(),
                        "transactionRef", transaction.getTransactionRef(),
                        "provider", transaction.getProvider(),
                        "status", transaction.getStatus()
                )
        );

        return toCheckoutResponse(order, transaction);
    }

    @Transactional
    public PaymentWebhookProcessingResponse processWebhook(String provider, JsonNode payload, String signatureHeader) {
        PaymentProviderAdapter adapter = paymentProviderRegistry.resolve(provider);
        WebhookNormalizationResult normalized = adapter.normalizeWebhook(provider, payload, signatureHeader);
        PaymentWebhookLog log = new PaymentWebhookLog();
        log.setProvider(normalized.provider());
        log.setOrderCode(normalized.orderCode());
        log.setTransactionRef(normalized.transactionRef());
        log.setSignatureValid(normalized.signatureValid());
        log.setStatus(normalized.status());
        log.setRawPayload(payload.toString());
        log.setNormalizedPayload(JsonSupport.toJson(objectMapper, normalized.normalizedPayload()));
        log.setErrorMessage(normalized.errorMessage());
        log = paymentWebhookLogRepository.save(log);

        if (!normalized.signatureValid()) {
            log.setErrorMessage("Invalid signature");
            paymentWebhookLogRepository.save(log);
            return new PaymentWebhookProcessingResponse(normalized.provider(), "IGNORED", false, normalized.orderCode(), normalized.transactionRef(), "Invalid signature");
        }

        PaymentTransaction transaction = resolveTransaction(normalized);
        if (transaction == null) {
            log.setErrorMessage("Payment transaction not found");
            paymentWebhookLogRepository.save(log);
            return new PaymentWebhookProcessingResponse(normalized.provider(), "IGNORED", true, normalized.orderCode(), normalized.transactionRef(), "Payment transaction not found");
        }

        transaction.setProvider(normalized.provider());
        transaction.setProviderTransactionId(firstNonBlank(normalized.providerTransactionId(), transaction.getProviderTransactionId()));
        transaction.setTransactionRef(firstNonBlank(normalized.transactionRef(), transaction.getTransactionRef()));

        switch (normalized.status()) {
            case "PAID" -> {
                transaction.setStatus("PAID");
                transaction.setPaidAt(OffsetDateTime.now());
                transaction.setFailedReason(null);
                paymentTransactionRepository.save(transaction);
                orderService.markPaymentPaid(transaction.getOrderId(), transaction, normalized.normalizedPayload());
                log.setProcessedAt(OffsetDateTime.now());
                paymentWebhookLogRepository.save(log);
                return new PaymentWebhookProcessingResponse(normalized.provider(), "PROCESSED", true, normalized.orderCode(), normalized.transactionRef(), "Payment confirmed");
            }
            case "FAILED" -> {
                transaction.setStatus("FAILED");
                transaction.setFailedReason(firstNonBlank(normalized.errorMessage(), "Payment failed from webhook"));
                paymentTransactionRepository.save(transaction);
                orderService.markPaymentFailed(transaction.getOrderId(), transaction, transaction.getFailedReason(), normalized.normalizedPayload());
                log.setProcessedAt(OffsetDateTime.now());
                paymentWebhookLogRepository.save(log);
                return new PaymentWebhookProcessingResponse(normalized.provider(), "PROCESSED", true, normalized.orderCode(), normalized.transactionRef(), transaction.getFailedReason());
            }
            case "EXPIRED" -> {
                transaction.setStatus("EXPIRED");
                transaction.setFailedReason("Payment expired");
                paymentTransactionRepository.save(transaction);
                orderService.markPaymentExpired(transaction.getOrderId(), transaction, normalized.normalizedPayload());
                log.setProcessedAt(OffsetDateTime.now());
                paymentWebhookLogRepository.save(log);
                return new PaymentWebhookProcessingResponse(normalized.provider(), "PROCESSED", true, normalized.orderCode(), normalized.transactionRef(), "Payment expired");
            }
            default -> {
                log.setProcessedAt(OffsetDateTime.now());
                paymentWebhookLogRepository.save(log);
                return new PaymentWebhookProcessingResponse(normalized.provider(), "IGNORED", true, normalized.orderCode(), normalized.transactionRef(), "Webhook status not actionable");
            }
        }
    }

    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> getPayments(UUID orderId) {
        return paymentTransactionRepository.findByOrderIdOrderByCreatedAtDesc(orderId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentWebhookLogResponse> getWebhookLogs(String provider) {
        return paymentWebhookLogRepository.findByProviderOrderByReceivedAtDesc(provider).stream()
                .map(this::toWebhookLogResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentTransactionResponse getLatestPayment(UUID orderId) {
        return paymentTransactionRepository.findTopByOrderIdOrderByCreatedAtDesc(orderId)
                .map(this::toResponse)
                .orElse(null);
    }

    private PaymentTransaction resolveTransaction(WebhookNormalizationResult normalized) {
        if (normalized.transactionRef() != null && !normalized.transactionRef().isBlank()) {
            PaymentTransaction byRef = paymentTransactionRepository.findByTransactionRef(normalized.transactionRef()).orElse(null);
            if (byRef != null) {
                return byRef;
            }
        }
        if (normalized.orderCode() != null && !normalized.orderCode().isBlank()) {
            Order order = orderRepository.findByOrderCode(normalized.orderCode()).orElse(null);
            if (order != null) {
                return paymentTransactionRepository.findTopByOrderIdOrderByCreatedAtDesc(order.getId()).orElse(null);
            }
        }
        return null;
    }

    private CheckoutPaymentResponse toCheckoutResponse(Order order, PaymentTransaction transaction) {
        return new CheckoutPaymentResponse(
                order.getId(),
                order.getOrderCode(),
                transaction.getId(),
                transaction.getPaymentMethod(),
                transaction.getProvider(),
                transaction.getStatus(),
                transaction.getTransactionRef(),
                transaction.getPaymentUrl(),
                transaction.getQrCodeUrl(),
                JsonSupport.toMap(objectMapper, transaction.getMetadata())
        );
    }

    private PaymentTransactionResponse toResponse(PaymentTransaction transaction) {
        return new PaymentTransactionResponse(
                transaction.getId(),
                transaction.getOrderId(),
                transaction.getPaymentMethod(),
                transaction.getProvider(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getStatus(),
                transaction.getTransactionRef(),
                transaction.getProviderTransactionId(),
                transaction.getPaymentUrl(),
                transaction.getQrCodeUrl(),
                transaction.getPaidAt(),
                transaction.getExpiredAt(),
                transaction.getFailedReason(),
                JsonSupport.toMap(objectMapper, transaction.getMetadata()),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt()
        );
    }

    private PaymentWebhookLogResponse toWebhookLogResponse(PaymentWebhookLog log) {
        return new PaymentWebhookLogResponse(
                log.getId(),
                log.getProvider(),
                log.getOrderCode(),
                log.getTransactionRef(),
                log.isSignatureValid(),
                log.getStatus(),
                JsonSupport.toMap(objectMapper, log.getRawPayload()),
                JsonSupport.toMap(objectMapper, log.getNormalizedPayload()),
                log.getErrorMessage(),
                log.getReceivedAt(),
                log.getProcessedAt()
        );
    }

    private String normalizedProvider(String provider) {
        return provider == null || provider.isBlank() ? "generic" : provider.trim().toLowerCase();
    }

    private String firstNonBlank(String first, String fallback) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return fallback;
    }
}
