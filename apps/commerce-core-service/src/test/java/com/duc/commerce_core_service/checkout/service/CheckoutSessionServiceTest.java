package com.duc.commerce_core_service.checkout.service;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.checkout.dto.request.PrepareCheckoutRequest;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.entity.CheckoutPrepareRequest;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.entity.CheckoutSessionItem;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import com.duc.commerce_core_service.checkout.mapper.CheckoutSessionMapper;
import com.duc.commerce_core_service.checkout.repository.CheckoutPrepareRequestRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionItemRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.customer.service.CustomerAddressService;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.inventory.repository.InventorySnapshotRepository;
import com.duc.commerce_core_service.inventory.service.AvailabilityService;
import com.duc.commerce_core_service.inventory.service.StockReservationService;
import com.duc.commerce_core_service.product.entity.Sku;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckoutSessionServiceTest {

    @Mock private CheckoutSessionRepository repository;
    @Mock private CheckoutPrepareRequestRepository prepareRequestRepository;
    @Mock private CheckoutSessionItemRepository itemRepository;
    @Mock private CartService cartService;
    @Mock private CustomerService customerService;
    @Mock private CustomerAddressService customerAddressService;
    @Mock private AvailabilityService availabilityService;
    @Mock private InventorySnapshotRepository inventorySnapshotRepository;
    @Mock private StockReservationService stockReservationService;
    @Mock private CheckoutSessionMapper mapper;
    @Mock private ApplicationEventPublisher eventPublisher;

    private CheckoutSessionService service;

    @BeforeEach
    void setUp() {
        service = new CheckoutSessionService(
                repository,
                prepareRequestRepository,
                itemRepository,
                cartService,
                customerService,
                availabilityService,
                inventorySnapshotRepository,
                stockReservationService,
                mapper,
                new PaginationHelper(new PaginationProperties(20, 100)),
                eventPublisher,
                customerAddressService
        );
    }

    @Test
    void retryWithSameKeyReturnsExistingSessionWithoutSideEffects() throws Exception {
        PrepareCheckoutRequest request = prepareRequest("retry-key", UUID.randomUUID(), BigDecimal.ZERO);
        CheckoutSession session = session(CheckoutSessionStatus.COMPLETED);
        CheckoutPrepareRequest claimedRequest = claimedRequest(request, session);
        CheckoutSessionResponse expected = response(session);

        when(prepareRequestRepository.claim(request.idempotencyKey(), claimedRequest.getRequestHash()))
                .thenReturn(0);
        when(prepareRequestRepository.findById(request.idempotencyKey()))
                .thenReturn(Optional.of(claimedRequest));
        when(itemRepository.findByCheckoutSessionId(session.getId())).thenReturn(List.of());
        when(mapper.toResponse(session, List.of())).thenReturn(expected);

        assertThat(service.prepareCheckout(request)).isSameAs(expected);

        verifyNoInteractions(cartService, availabilityService, inventorySnapshotRepository, stockReservationService);
        verify(repository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void retryWithSameKeyAndDifferentPayloadIsRejected() throws Exception {
        UUID cartId = UUID.randomUUID();
        PrepareCheckoutRequest original = prepareRequest("reused-key", cartId, BigDecimal.ZERO);
        PrepareCheckoutRequest changed = prepareRequest("reused-key", cartId, BigDecimal.TEN);
        CheckoutPrepareRequest claimedRequest = claimedRequest(original, session(CheckoutSessionStatus.PREPARED));

        when(prepareRequestRepository.claim(changed.idempotencyKey(), requestHash(changed))).thenReturn(0);
        when(prepareRequestRepository.findById(changed.idempotencyKey()))
                .thenReturn(Optional.of(claimedRequest));

        assertThatThrownBy(() -> service.prepareCheckout(changed))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDEMPOTENCY_KEY_REUSED));

        verifyNoInteractions(cartService, availabilityService, inventorySnapshotRepository, stockReservationService);
    }

    @Test
    void differentKeyReusesCompatibleActiveSession() throws Exception {
        UUID cartId = UUID.randomUUID();
        PrepareCheckoutRequest request = prepareRequest("new-key", cartId, BigDecimal.ZERO);
        CheckoutPrepareRequest claimedRequest = claimedRequest(request, null);
        Cart cart = cart(cartId);
        CartItem cartItem = cartItem();
        CheckoutSession activeSession = compatibleSession(cart, cartItem);
        CheckoutSessionItem sessionItem = sessionItem(activeSession, cartItem);
        CheckoutSessionResponse expected = response(activeSession);

        when(prepareRequestRepository.claim(request.idempotencyKey(), claimedRequest.getRequestHash()))
                .thenReturn(1);
        when(prepareRequestRepository.findById(request.idempotencyKey()))
                .thenReturn(Optional.of(claimedRequest));
        when(cartService.findActiveCartForUpdate(cartId)).thenReturn(cart);
        when(repository.findFirstByCartIdAndStatusInOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.of(activeSession));
        when(cartService.listItems(cartId)).thenReturn(List.of(cartItem));
        when(itemRepository.findByCheckoutSessionId(activeSession.getId()))
                .thenReturn(List.of(sessionItem));
        when(mapper.toResponse(activeSession, List.of(sessionItem))).thenReturn(expected);

        assertThat(service.prepareCheckout(request)).isSameAs(expected);

        assertThat(claimedRequest.getCheckoutSession()).isSameAs(activeSession);
        verify(prepareRequestRepository).save(claimedRequest);
        verify(stockReservationService, never()).reserveForCheckout(any(), any(), any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void differentKeyRejectsIncompatibleActiveSession() throws Exception {
        UUID cartId = UUID.randomUUID();
        PrepareCheckoutRequest request = prepareRequest("new-key", cartId, BigDecimal.TEN);
        CheckoutPrepareRequest claimedRequest = claimedRequest(request, null);
        Cart cart = cart(cartId);
        CartItem cartItem = cartItem();
        CheckoutSession activeSession = compatibleSession(cart, cartItem);

        when(prepareRequestRepository.claim(request.idempotencyKey(), claimedRequest.getRequestHash()))
                .thenReturn(1);
        when(prepareRequestRepository.findById(request.idempotencyKey()))
                .thenReturn(Optional.of(claimedRequest));
        when(cartService.findActiveCartForUpdate(cartId)).thenReturn(cart);
        when(repository.findFirstByCartIdAndStatusInOrderByCreatedAtDesc(any(), any()))
                .thenReturn(Optional.of(activeSession));
        when(cartService.listItems(cartId)).thenReturn(List.of(cartItem));

        assertThatThrownBy(() -> service.prepareCheckout(request))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ACTIVE_CHECKOUT_SESSION_EXISTS));

        verify(prepareRequestRepository, never()).save(claimedRequest);
        verify(stockReservationService, never()).reserveForCheckout(any(), any(), any());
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

    private PrepareCheckoutRequest prepareRequest(String key, UUID cartId, BigDecimal shippingFee) {
        return new PrepareCheckoutRequest(
                key,
                cartId,
                null,
                null,
                shippingFee,
                BigDecimal.ZERO,
                null
        );
    }

    private CheckoutPrepareRequest claimedRequest(
            PrepareCheckoutRequest request,
            CheckoutSession session
    ) throws Exception {
        CheckoutPrepareRequest claimedRequest = new CheckoutPrepareRequest();
        claimedRequest.setIdempotencyKey(request.idempotencyKey());
        claimedRequest.setRequestHash(requestHash(request));
        claimedRequest.setCheckoutSession(session);
        return claimedRequest;
    }

    private String requestHash(PrepareCheckoutRequest request) throws Exception {
        String canonicalRequest = String.join("|",
                request.cartId().toString(),
                request.customerId() == null ? "" : request.customerId().toString(),
                request.addressId() == null ? "" : request.addressId().toString(),
                canonicalAmount(request.shippingFee()),
                canonicalAmount(request.installFee()),
                request.expiresAt() == null ? "" : request.expiresAt().toInstant().toString()
        );
        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                        .digest(canonicalRequest.getBytes(StandardCharsets.UTF_8))
        );
    }

    private String canonicalAmount(BigDecimal amount) {
        return (amount == null ? BigDecimal.ZERO : amount).stripTrailingZeros().toPlainString();
    }

    private Cart cart(UUID cartId) {
        Cart cart = new Cart();
        cart.setId(cartId);
        cart.setSubtotalAmount(new BigDecimal("100.00"));
        cart.setTotalDiscountAmount(BigDecimal.ZERO);
        cart.setTotalAmount(new BigDecimal("100.00"));
        return cart;
    }

    private CartItem cartItem() {
        Sku sku = new Sku();
        sku.setId(UUID.randomUUID());
        CartItem item = new CartItem();
        item.setSku(sku);
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("100.00"));
        item.setLineTotal(new BigDecimal("100.00"));
        return item;
    }

    private CheckoutSession compatibleSession(Cart cart, CartItem item) {
        CheckoutSession session = session(CheckoutSessionStatus.PREPARED);
        session.setCart(cart);
        session.setSubtotalAmount(cart.getSubtotalAmount());
        session.setDiscountAmount(cart.getTotalDiscountAmount());
        session.setShippingFee(BigDecimal.ZERO);
        session.setInstallFee(BigDecimal.ZERO);
        session.setTotalAmount(cart.getTotalAmount());
        session.setExpiresAt(OffsetDateTime.now().plusMinutes(10));
        session.setReservedUntil(session.getExpiresAt());
        return session;
    }

    private CheckoutSessionItem sessionItem(CheckoutSession session, CartItem item) {
        CheckoutSessionItem sessionItem = new CheckoutSessionItem();
        sessionItem.setCheckoutSession(session);
        sessionItem.setSku(item.getSku());
        sessionItem.setQuantity(item.getQuantity());
        sessionItem.setUnitPrice(item.getUnitPrice());
        sessionItem.setLineTotal(item.getLineTotal());
        return sessionItem;
    }

    private CheckoutSessionResponse response(CheckoutSession session) {
        return new CheckoutSessionResponse(
                session.getId(),
                session.getCart().getId(),
                null,
                session.getSessionCode(),
                session.getStatus(),
                session.getSubtotalAmount(),
                session.getDiscountAmount(),
                session.getShippingFee(),
                session.getInstallFee(),
                session.getTotalAmount(),
                session.getCouponCode(),
                null,
                session.getReservedUntil(),
                session.getExpiresAt(),
                List.of(),
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }
}
