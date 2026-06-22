package com.duc.commerce_core_service.cart.mapper;

import com.duc.commerce_core_service.cart.dto.response.CartItemResponse;
import com.duc.commerce_core_service.cart.dto.response.CartResponse;
import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.entity.CartItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CartMapper {

    public CartResponse toResponse(Cart cart) {
        return toResponse(cart, List.of());
    }

    public CartResponse toResponse(Cart cart, List<CartItem> items) {
        return new CartResponse(
                cart.getId(),
                cart.getCustomer() == null ? null : cart.getCustomer().getId(),
                cart.getGuestToken(),
                cart.getStatus(),
                cart.getCouponCode(),
                cart.getSubtotalAmount(),
                cart.getItemDiscountAmount(),
                cart.getCartDiscountAmount(),
                cart.getTotalDiscountAmount(),
                cart.getTotalAmount(),
                cart.getExpiresAt(),
                items.stream().map(this::toItemResponse).toList(),
                cart.getCreatedAt(),
                cart.getUpdatedAt()
        );
    }

    public CartItemResponse toItemResponse(CartItem item) {
        return new CartItemResponse(
                item.getId(),
                item.getCart().getId(),
                item.getSku().getId(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getPromotionDiscountAmount(),
                item.getLineTotal(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
