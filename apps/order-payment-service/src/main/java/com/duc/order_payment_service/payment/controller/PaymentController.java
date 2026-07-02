package com.duc.order_payment_service.payment.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.duc.order_payment_service.payment.dto.request.CheckoutPaymentRequest;
import com.duc.order_payment_service.payment.dto.response.CheckoutPaymentResponse;
import com.duc.order_payment_service.payment.dto.response.PaymentTransactionResponse;
import com.duc.order_payment_service.payment.dto.response.PaymentWebhookLogResponse;
import com.duc.order_payment_service.payment.dto.response.PaymentWebhookProcessingResponse;
import com.duc.order_payment_service.payment.service.PaymentService;
import com.fasterxml.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutPaymentResponse> checkout(@Valid @RequestBody CheckoutPaymentRequest request) {
        return ResponseEntity.ok(paymentService.createCheckout(request));
    }

    @PostMapping("/webhook/{provider}")
    public ResponseEntity<PaymentWebhookProcessingResponse> webhook(
            @PathVariable String provider,
            @RequestHeader(value = "X-Signature", required = false) String signature,
            @RequestBody JsonNode payload
    ) {
        return ResponseEntity.ok(paymentService.processWebhook(provider, payload, signature));
    }

    @GetMapping("/transactions/{orderId}")
    public ResponseEntity<List<PaymentTransactionResponse>> getTransactions(@PathVariable UUID orderId) {
        return ResponseEntity.ok(paymentService.getPayments(orderId));
    }

    @GetMapping("/webhooks")
    public ResponseEntity<List<PaymentWebhookLogResponse>> getWebhookLogs(@RequestParam String provider) {
        return ResponseEntity.ok(paymentService.getWebhookLogs(provider));
    }
}
