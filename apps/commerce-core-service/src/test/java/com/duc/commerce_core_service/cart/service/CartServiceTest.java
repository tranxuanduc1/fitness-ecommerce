package com.duc.commerce_core_service.cart.service;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.repository.CartItemRepository;
import com.duc.commerce_core_service.cart.repository.CartRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.inventory.service.AvailabilityService;
import com.duc.commerce_core_service.product.service.SkuService;
import com.duc.commerce_core_service.promotion.service.CouponService;
import com.duc.commerce_core_service.cart.mapper.CartMapper;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock private CartRepository cartRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private CustomerService customerService;
    @Mock private SkuService skuService;
    @Mock private CouponService couponService;
    @Mock private AvailabilityService availabilityService;
    @Mock private CartMapper mapper;
    @Mock private ApplicationEventPublisher eventPublisher;

    private CartService service;

    @BeforeEach
    void setUp() {
        service = new CartService(
                cartRepository,
                cartItemRepository,
                customerService,
                skuService,
                couponService,
                availabilityService,
                mapper,
                new PaginationHelper(new PaginationProperties(20, 100)),
                eventPublisher
        );
    }

    @Test
    void markCheckedOutRejectsNonActiveCart() {
        Cart cart = cart(CartStatus.CHECKED_OUT);
        when(cartRepository.findById(cart.getId())).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> service.markCheckedOut(cart.getId()))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_CART));
    }

    @Test
    void expireRejectsNonActiveCart() {
        Cart cart = cart(CartStatus.EXPIRED);
        when(cartRepository.findById(cart.getId())).thenReturn(Optional.of(cart));

        assertThatThrownBy(() -> service.expire(cart.getId()))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_CART));
    }

    private Cart cart(CartStatus status) {
        Cart cart = new Cart();
        cart.setId(UUID.randomUUID());
        cart.setStatus(status);
        return cart;
    }
}
