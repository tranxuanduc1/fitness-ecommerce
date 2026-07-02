package com.duc.order_payment_service.order.dto.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.duc.order_payment_service.payment.dto.response.PaymentTransactionResponse;

public record OrderDetailResponse(
        UUID id,
        String orderCode,
        UUID checkoutSessionId,
        UUID customerId,
        String customerName,
        String customerPhone,
        String customerEmail,
        Map<String, Object> shippingAddress,
        String status,
        String paymentStatus,
        Long subtotal,
        Long discountTotal,
        Long shippingFee,
        Long grandTotal,
        String currency,
        String customerNote,
        String d365Status,
        String d365SalesOrderId,
        OffsetDateTime cancelledAt,
        OffsetDateTime completedAt,
        List<OrderItemResponse> items,
        PaymentTransactionResponse latestPayment,
        List<OrderTimelineResponse> timeline,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
