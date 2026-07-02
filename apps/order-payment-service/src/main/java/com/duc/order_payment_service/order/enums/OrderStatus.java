package com.duc.order_payment_service.order.enums;

public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    CONFIRMED,
    PUSHING_TO_D365,
    D365_SYNCED,
    PROCESSING,
    READY_TO_SHIP,
    SHIPPING,
    DELIVERED,
    COMPLETED,
    CANCELLED,
    PAYMENT_FAILED,
    D365_SYNC_FAILED

}
