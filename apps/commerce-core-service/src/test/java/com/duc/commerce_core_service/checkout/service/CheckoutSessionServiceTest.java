package com.duc.commerce_core_service.checkout.service;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import com.duc.commerce_core_service.checkout.mapper.CheckoutSessionMapper;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionItemRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.inventory.service.AvailabilityService;
import com.duc.commerce_core_service.inventory.service.StockReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckoutSessionServiceTest {

    @Mock private CheckoutSessionRepository repository;
    @Mock private CheckoutSessionItemRepository itemRepository;
    @Mock private CartService cartService;
    @Mock private CustomerService customerService;
    @Mock private AvailabilityService availabilityService;
    @Mock private StockReservationService stockReservationService;
    @Mock private CheckoutSessionMapper mapper;
    @Mock private ApplicationEventPublisher eventPublisher;

    private CheckoutSessionService service;

    @BeforeEach
    void setUp() {
        service = new CheckoutSessionService(
                repository,
                itemRepository,
                cartService,
                customerService,
                availabilityService,
                stockReservationService,
                mapper,
                new PaginationHelper(new PaginationProperties(20, 100)),
                eventPublisher
        );
    }

    @ParameterizedTest
    @MethodSource("invalidCompletionStatuses")
    void completeRejectsInvalidStatuses(CheckoutSessionStatus status) {
        CheckoutSession session = session(status);
        when(repository.findById(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> service.complete(session.getId()))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));

        verify(repository, never()).save(session);
    }

    @ParameterizedTest
    @EnumSource(value = CheckoutSessionStatus.class, names = {"COMPLETED", "CANCELLED", "EXPIRED"})
    void cancelRejectsTerminalStatuses(CheckoutSessionStatus status) {
        CheckoutSession session = session(status);
        when(repository.findById(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> service.cancel(session.getId()))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    @ParameterizedTest
    @EnumSource(value = CheckoutSessionStatus.class, names = {"COMPLETED", "CANCELLED", "EXPIRED"})
    void expireRejectsTerminalStatuses(CheckoutSessionStatus status) {
        CheckoutSession session = session(status);
        when(repository.findById(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> service.expire(session.getId()))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    private static Stream<CheckoutSessionStatus> invalidCompletionStatuses() {
        return Stream.of(CheckoutSessionStatus.COMPLETED, CheckoutSessionStatus.CANCELLED, CheckoutSessionStatus.EXPIRED);
    }

    private CheckoutSession session(CheckoutSessionStatus status) {
        Cart cart = new Cart();
        cart.setId(UUID.randomUUID());

        CheckoutSession session = new CheckoutSession();
        session.setId(UUID.randomUUID());
        session.setCart(cart);
        session.setStatus(status);
        return session;
    }
}
