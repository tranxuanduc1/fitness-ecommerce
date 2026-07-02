package com.duc.commerce_core_service.checkout.mapper;

import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionItemResponse;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionAddressResponse;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.entity.CheckoutSessionItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CheckoutSessionMapper {

    public CheckoutSessionResponse toResponse(CheckoutSession session) {
        return toResponse(session, List.of());
    }

    public CheckoutSessionResponse toResponse(CheckoutSession session, List<CheckoutSessionItem> items) {
        return new CheckoutSessionResponse(
                session.getId(),
                session.getCart().getId(),
                session.getCustomer() == null ? null : session.getCustomer().getId(),
                session.getSessionCode(),
                session.getStatus(),
                session.getSubtotalAmount(),
                session.getDiscountAmount(),
                session.getShippingFee(),
                session.getInstallFee(),
                session.getTotalAmount(),
                session.getCouponCode(),
                toAddressResponse(session),
                session.getReservedUntil(),
                session.getExpiresAt(),
                items.stream().map(this::toItemResponse).toList(),
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }

    public CheckoutSessionItemResponse toItemResponse(CheckoutSessionItem item) {
        return new CheckoutSessionItemResponse(
                item.getId(),
                item.getCheckoutSession().getId(),
                item.getSku().getId(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    private CheckoutSessionAddressResponse toAddressResponse(CheckoutSession session) {
        if (session.getShippingAddressId() == null
                && session.getReceiverName() == null
                && session.getReceiverPhone() == null
                && session.getProvince() == null
                && session.getDistrict() == null
                && session.getWard() == null
                && session.getAddressLine() == null) {
            return null;
        }
        return new CheckoutSessionAddressResponse(
                session.getShippingAddressId(),
                session.getReceiverName(),
                session.getReceiverPhone(),
                session.getProvince(),
                session.getDistrict(),
                session.getWard(),
                session.getAddressLine()
        );
    }
}
