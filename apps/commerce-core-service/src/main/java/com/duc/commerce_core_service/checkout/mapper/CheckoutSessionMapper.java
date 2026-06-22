package com.duc.commerce_core_service.checkout.mapper;

import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import org.springframework.stereotype.Component;

@Component
public class CheckoutSessionMapper {

    public CheckoutSessionResponse toResponse(CheckoutSession session) {
        return new CheckoutSessionResponse(
                session.getId(),
                session.getCart().getId(),
                session.getCustomer() == null ? null : session.getCustomer().getId(),
                session.getSessionCode(),
                session.getStatus(),
                session.getSubtotalAmount(),
                session.getDiscountAmount(),
                session.getShippingFee(),
                session.getTotalAmount(),
                session.getCouponCode(),
                session.getReservedUntil(),
                session.getExpiresAt(),
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }
}
