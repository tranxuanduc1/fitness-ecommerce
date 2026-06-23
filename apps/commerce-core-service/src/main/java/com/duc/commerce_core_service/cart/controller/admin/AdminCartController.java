package com.duc.commerce_core_service.cart.controller.admin;

import com.duc.commerce_core_service.cart.dto.request.*;
import com.duc.commerce_core_service.cart.dto.response.CartItemResponse;
import com.duc.commerce_core_service.cart.dto.response.CartResponse;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/carts")
public class AdminCartController {

    private final CartService service;

    public AdminCartController(CartService service) {
        this.service = service;
    }

    @PostMapping("/customer")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateCustomerCartForAdmin(@Valid @RequestBody CreateCustomerCartRequest request) {
        return ApiResponse.success(service.getOrCreateCustomerCartResponse(request));
    }

    @PostMapping("/guest")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateGuestCartForAdmin(@Valid @RequestBody CreateGuestCartRequest request) {
        return ApiResponse.success(service.getOrCreateGuestCartResponse(request));
    }

    @PostMapping("/get-or-create")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateCartForAdmin(@RequestBody GetOrCreateCartRequest request) {
        return ApiResponse.success(service.getOrCreateCartResponse(request));
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> addItemToResolvedCartForAdmin(@Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.success(service.addItemToResolvedCart(request));
    }

    @PostMapping("/merge-guest")
    public ApiResponse<CartResponse> mergeGuestCartForAdmin(@Valid @RequestBody MergeGuestCartRequest request) {
        return ApiResponse.success(service.mergeGuestCartResponse(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CartResponse> getCartForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getCartResponseById(id));
    }

    @GetMapping("/{id}/items")
    public ApiResponse<List<CartItemResponse>> listCartItemsForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.listCartItemResponses(id));
    }

    @GetMapping
    public ApiResponse<PageResponse<CartResponse>> searchCartsForAdmin(
            @RequestParam(required = false) CartStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CartResponse> result = service.searchCartResponsesForAdmin(new CartSearchRequest(status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PostMapping("/{id}/items")
    public ApiResponse<CartResponse> addItemToCartForAdmin(@PathVariable UUID id, @Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.success(service.addItemToCart(id, request));
    }

    @PatchMapping("/{id}/items")
    public ApiResponse<CartResponse> updateCartItemQuantityForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCartItemQuantityRequest request
    ) {
        return ApiResponse.success(service.updateCartItemQuantity(id, request));
    }

    @PatchMapping("/{id}/items/{itemId}")
    public ApiResponse<CartResponse> updateCartItemQuantityByIdForAdmin(
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @RequestBody UpdateCartItemByIdRequest request
    ) {
        return ApiResponse.success(service.updateCartItemQuantityById(itemId, request));
    }

    @DeleteMapping("/{id}/items/{skuId}")
    public ApiResponse<CartResponse> removeCartItemBySkuForAdmin(@PathVariable UUID id, @PathVariable UUID skuId) {
        return ApiResponse.success(service.removeCartItemBySku(id, skuId));
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartResponse> removeCartItemByIdForAdmin(@PathVariable UUID itemId) {
        return ApiResponse.success(service.removeCartItemById(itemId));
    }

    @PatchMapping("/{id}/coupon")
    public ApiResponse<CartResponse> applyCouponToCartForAdmin(@PathVariable UUID id, @Valid @RequestBody ApplyCouponRequest request) {
        return ApiResponse.success(service.applyCouponToCart(id, request));
    }

    @DeleteMapping("/{id}/coupon")
    public ApiResponse<CartResponse> clearCartCouponForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.clearCartCoupon(id));
    }

    @PatchMapping("/{id}/expire")
    public ApiResponse<CartResponse> expireCartForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.expireCartAndReturnResponse(id));
    }

    @PatchMapping("/{id}/checked-out")
    public ApiResponse<CartResponse> markCartCheckedOutForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.markCartCheckedOutAndReturnResponse(id));
    }
}
