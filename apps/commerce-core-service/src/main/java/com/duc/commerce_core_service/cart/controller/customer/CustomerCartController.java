package com.duc.commerce_core_service.cart.controller.customer;

import com.duc.commerce_core_service.cart.dto.request.AddCartItemRequest;
import com.duc.commerce_core_service.cart.dto.request.ApplyCouponRequest;
import com.duc.commerce_core_service.cart.dto.request.CreateCustomerCartRequest;
import com.duc.commerce_core_service.cart.dto.request.CreateGuestCartRequest;
import com.duc.commerce_core_service.cart.dto.request.GetOrCreateCartRequest;
import com.duc.commerce_core_service.cart.dto.request.MergeGuestCartRequest;
import com.duc.commerce_core_service.cart.dto.request.UpdateCartItemByIdRequest;
import com.duc.commerce_core_service.cart.dto.request.UpdateCartItemQuantityRequest;
import com.duc.commerce_core_service.cart.dto.response.CartItemResponse;
import com.duc.commerce_core_service.cart.dto.response.CartResponse;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/customer/commerce/carts")
public class CustomerCartController {

    private final CartService service;

    public CustomerCartController(CartService service) {
        this.service = service;
    }

    @PostMapping("/customer")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateCustomerCart(@Valid @RequestBody CreateCustomerCartRequest request) {
        return ApiResponse.success(service.getOrCreateCustomerCartResponse(request));
    }

    @PostMapping("/guest")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateGuestCart(@Valid @RequestBody CreateGuestCartRequest request) {
        return ApiResponse.success(service.getOrCreateGuestCartResponse(request));
    }

    @PostMapping("/get-or-create")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateCart(@RequestBody GetOrCreateCartRequest request) {
        return ApiResponse.success(service.getOrCreateCartResponse(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CartResponse> getCustomerCart(@PathVariable UUID id) {
        return ApiResponse.success(service.getCartResponseById(id));
    }

    @GetMapping("/{id}/items")
    public ApiResponse<List<CartItemResponse>> listCustomerCartItems(@PathVariable UUID id) {
        return ApiResponse.success(service.listCartItemResponses(id));
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> addItemToResolvedCart(@Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.success(service.addItemToResolvedCart(request));
    }

    @PostMapping("/{id}/items")
    public ApiResponse<CartResponse> addItemToCustomerCart(
            @PathVariable UUID id,
            @Valid @RequestBody AddCartItemRequest request
    ) {
        return ApiResponse.success(service.addItemToCart(id, request));
    }

    @PatchMapping("/{id}/items")
    public ApiResponse<CartResponse> updateCustomerCartItemQuantity(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCartItemQuantityRequest request
    ) {
        return ApiResponse.success(service.updateCartItemQuantity(id, request));
    }

    @PatchMapping("/{id}/items/{itemId}")
    public ApiResponse<CartResponse> updateCustomerCartItemQuantityById(
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @RequestBody UpdateCartItemByIdRequest request
    ) {
        return ApiResponse.success(service.updateCartItemQuantityById(itemId, request));
    }

    @DeleteMapping("/{id}/items/{skuId}")
    public ApiResponse<CartResponse> removeCustomerCartItem(@PathVariable UUID id, @PathVariable UUID skuId) {
        return ApiResponse.success(service.removeCartItemBySku(id, skuId));
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartResponse> removeCustomerCartItemById(@PathVariable UUID itemId) {
        return ApiResponse.success(service.removeCartItemById(itemId));
    }

    @PostMapping("/merge-guest")
    public ApiResponse<CartResponse> mergeGuestCart(@Valid @RequestBody MergeGuestCartRequest request) {
        return ApiResponse.success(service.mergeGuestCartResponse(request));
    }

    @PatchMapping("/{id}/coupon")
    public ApiResponse<CartResponse> applyCouponToCustomerCart(
            @PathVariable UUID id,
            @Valid @RequestBody ApplyCouponRequest request
    ) {
        return ApiResponse.success(service.applyCouponToCart(id, request));
    }

    @DeleteMapping("/{id}/coupon")
    public ApiResponse<CartResponse> clearCustomerCartCoupon(@PathVariable UUID id) {
        return ApiResponse.success(service.clearCartCoupon(id));
    }
}
