package com.duc.order_payment_service.order.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.duc.order_payment_service.order.dto.request.CreateOrderRequest;
import com.duc.order_payment_service.order.dto.response.OrderDetailResponse;
import com.duc.order_payment_service.payment.dto.request.CheckoutPaymentRequest;
import com.duc.order_payment_service.payment.dto.response.CheckoutPaymentResponse;
import com.duc.order_payment_service.payment.service.PaymentService;

@Service
public class OrderCheckoutService {

    private final OrderService orderService;
    private final PaymentService paymentService;

    public OrderCheckoutService(OrderService orderService, PaymentService paymentService) {
        this.orderService = orderService;
        this.paymentService = paymentService;
    }

    @Transactional
    public OrderDetailResponse createOrderAndCheckout(String idempotencyKey, CreateOrderRequest request) {
        OrderDetailResponse order = orderService.createOrderRecord(idempotencyKey, request);
        CheckoutPaymentResponse paymentResponse = paymentService.createCheckout(
                new CheckoutPaymentRequest(order.id(), request.paymentMethod(), request.provider(), null)
        );
        OrderDetailResponse response = orderService.getOrderDetail(order.id(), paymentResponse.paymentTransactionId());
        orderService.completeIdempotencyResponse(idempotencyKey, response);
        return response;
    }
}
