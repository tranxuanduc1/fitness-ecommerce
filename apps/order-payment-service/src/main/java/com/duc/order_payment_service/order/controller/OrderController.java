package com.duc.order_payment_service.order.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.duc.order_payment_service.order.dto.request.CreateOrderRequest;
import com.duc.order_payment_service.order.dto.response.OrderDetailResponse;
import com.duc.order_payment_service.order.dto.response.OrderSummaryResponse;
import com.duc.order_payment_service.order.dto.response.OrderTimelineResponse;
import com.duc.order_payment_service.order.service.OrderCheckoutService;
import com.duc.order_payment_service.order.service.OrderService;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderCheckoutService checkoutService;

    public OrderController(OrderService orderService, OrderCheckoutService checkoutService) {
        this.orderService = orderService;
        this.checkoutService = checkoutService;
    }

    @PostMapping
    public ResponseEntity<OrderDetailResponse> createOrder(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        return ResponseEntity.ok(checkoutService.createOrderAndCheckout(idempotencyKey, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDetailResponse> getOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getOrder(id));
    }

    @GetMapping
    public ResponseEntity<Page<OrderSummaryResponse>> listOrders(
            @RequestParam UUID customerId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ResponseEntity.ok(orderService.searchByCustomer(customerId, page, size));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderDetailResponse> cancelOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.cancelOrder(id));
    }

    @GetMapping("/{id}/timeline")
    public ResponseEntity<List<OrderTimelineResponse>> getTimeline(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getTimeline(id));
    }

    @GetMapping("/{id}/payments")
    public ResponseEntity<List<com.duc.order_payment_service.payment.dto.response.PaymentTransactionResponse>> getPayments(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getPayments(id));
    }
}
