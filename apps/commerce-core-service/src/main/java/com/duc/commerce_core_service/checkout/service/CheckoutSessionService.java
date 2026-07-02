package com.duc.commerce_core_service.checkout.service;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.checkout.dto.request.CheckoutSessionSearchRequest;
import com.duc.commerce_core_service.checkout.dto.request.CreateCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.request.PrepareCheckoutRequest;
import com.duc.commerce_core_service.checkout.dto.request.ReserveCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionAddressResponse;
import com.duc.commerce_core_service.checkout.dto.response.InternalCheckoutOrderItemResponse;
import com.duc.commerce_core_service.checkout.dto.response.InternalCheckoutOrderSnapshotResponse;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.entity.CheckoutPrepareRequest;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.entity.CheckoutSessionItem;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import com.duc.commerce_core_service.checkout.event.CheckoutPreparedEvent;
import com.duc.commerce_core_service.checkout.mapper.CheckoutSessionMapper;
import com.duc.commerce_core_service.checkout.repository.CheckoutPrepareRequestRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionItemRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.customer.entity.CustomerAddress;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerAddressService;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.inventory.repository.InventorySnapshotRepository;
import com.duc.commerce_core_service.inventory.service.AvailabilityService;
import com.duc.commerce_core_service.inventory.service.StockReservationService;
import com.duc.commerce_core_service.event.CommerceEventFactory;
import com.duc.commerce_core_service.event.DomainEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class CheckoutSessionService {

    private static final Collection<CheckoutSessionStatus> ACTIVE_STATUSES =
            List.of(CheckoutSessionStatus.PREPARED, CheckoutSessionStatus.RESERVED);

    private final CheckoutSessionRepository repository;
    private final CheckoutPrepareRequestRepository prepareRequestRepository;
    private final CheckoutSessionItemRepository itemRepository;
    private final CartService cartService;
    private final CustomerService customerService;
    private final AvailabilityService availabilityService;
    private final InventorySnapshotRepository inventorySnapshotRepository;
    private final StockReservationService stockReservationService;
    private final CheckoutSessionMapper mapper;
    private final PaginationHelper paginationHelper;
    private final ApplicationEventPublisher eventPublisher;
    private final DomainEventPublisher domainEventPublisher;
    private final CommerceEventFactory commerceEventFactory;
    private final CustomerAddressService customerAddressService;

    @Autowired
    public CheckoutSessionService(
            CheckoutSessionRepository repository,
            CheckoutPrepareRequestRepository prepareRequestRepository,
            CheckoutSessionItemRepository itemRepository,
            CartService cartService,
            CustomerService customerService,
            AvailabilityService availabilityService,
            InventorySnapshotRepository inventorySnapshotRepository,
            StockReservationService stockReservationService,
            CheckoutSessionMapper mapper,
            PaginationHelper paginationHelper,
            ApplicationEventPublisher eventPublisher,
            DomainEventPublisher domainEventPublisher,
            CommerceEventFactory commerceEventFactory,
            CustomerAddressService customerAddressService
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.prepareRequestRepository = prepareRequestRepository;
        this.itemRepository = itemRepository;
        this.cartService = cartService;
        this.customerService = customerService;
        this.availabilityService = availabilityService;
        this.inventorySnapshotRepository = inventorySnapshotRepository;
        this.stockReservationService = stockReservationService;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
        this.domainEventPublisher = domainEventPublisher;
        this.commerceEventFactory = commerceEventFactory;
        this.customerAddressService = customerAddressService;
    }

    public CheckoutSessionService(
            CheckoutSessionRepository repository,
            CheckoutPrepareRequestRepository prepareRequestRepository,
            CheckoutSessionItemRepository itemRepository,
            CartService cartService,
            CustomerService customerService,
            AvailabilityService availabilityService,
            InventorySnapshotRepository inventorySnapshotRepository,
            StockReservationService stockReservationService,
            CheckoutSessionMapper mapper,
            PaginationHelper paginationHelper,
            ApplicationEventPublisher eventPublisher,
            CustomerAddressService customerAddressService
    ) {
        this(repository, prepareRequestRepository, itemRepository, cartService, customerService, availabilityService,
                inventorySnapshotRepository, stockReservationService, mapper, paginationHelper, eventPublisher, null, null, customerAddressService);
    }

    @Transactional
    public CheckoutSessionResponse create(CreateCheckoutSessionRequest request) {
        CheckoutSession session = create(request.cartId(), request.customerId(), request.addressId(), request.shippingFee(), request.installFee(), request.expiresAt());
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    @Transactional
    public CheckoutSession create(UUID cartId, UUID customerId, UUID addressId, BigDecimal shippingFee, BigDecimal installFee, OffsetDateTime expiresAt) {
        Cart cart = cartService.findActiveCartForUpdate(cartId);
        expireElapsedActiveSession(cart.getId(), OffsetDateTime.now());
        repository.findFirstByCartIdAndStatusInOrderByCreatedAtDesc(cart.getId(), ACTIVE_STATUSES)
                .ifPresent(session -> {
                    throw new BusinessException(
                            ErrorCode.ACTIVE_CHECKOUT_SESSION_EXISTS,
                            "Active checkout session already exists for cart: " + cart.getId()
                    );
                });
        ResolvedCheckoutContext context = resolveCheckoutContext(cart, customerId, addressId);
        return createSession(cart, context.customer(), context.shippingAddress(), shippingFee, installFee, expiresAt);
    }

    private CheckoutSession createSession(
            Cart cart,
            Customer customer,
            CustomerAddress shippingAddress,
            BigDecimal shippingFee,
            BigDecimal installFee,
            OffsetDateTime expiresAt
    ) {
        String sessionCode = generateSessionCode();

        CheckoutSession session = new CheckoutSession();
        session.setCart(cart);
        session.setCustomer(customer);
        session.setSessionCode(sessionCode);
        session.setStatus(CheckoutSessionStatus.PREPARED);
        session.setSubtotalAmount(cart.getSubtotalAmount());
        session.setDiscountAmount(cart.getTotalDiscountAmount());
        session.setShippingFee(shippingFee == null ? BigDecimal.ZERO : shippingFee);
        session.setInstallFee(installFee == null ? BigDecimal.ZERO : installFee);
        session.setTotalAmount(cart.getTotalAmount().add(session.getShippingFee()).add(session.getInstallFee()));
        session.setCouponCode(cart.getCouponCode());
        session.setExpiresAt(expiresAt);
        applyShippingAddressSnapshot(session, shippingAddress);
        return repository.save(session);
    }

    @Transactional
    public CheckoutSessionResponse prepareCheckout(PrepareCheckoutRequest request) {
        String requestHash = hashRequest(request);
        int claimed = prepareRequestRepository.claim(request.idempotencyKey(), requestHash);
        CheckoutPrepareRequest prepareRequest = prepareRequestRepository.findById(request.idempotencyKey())
                .orElseThrow(() -> new IllegalStateException(
                        "Failed to load claimed idempotency key: " + request.idempotencyKey()
                ));

        if (claimed == 0) {
            return resolveExistingPrepareRequest(prepareRequest, requestHash);
        }

        Cart lockedCart = cartService.findActiveCartForUpdate(request.cartId());
        OffsetDateTime now = OffsetDateTime.now();
        CheckoutSession activeSession = expireElapsedActiveSession(lockedCart.getId(), now);
        ResolvedCheckoutContext lockedContext = resolveCheckoutContext(lockedCart, request.customerId(), request.addressId());
        List<CartItem> currentItems = cartService.listItems(lockedCart.getId()).stream()
                .sorted(Comparator.comparing(item -> item.getSku().getId()))
                .toList();

        if (activeSession != null) {
            if (!isCompatible(activeSession, lockedCart, currentItems, request, lockedContext)) {
                throw new BusinessException(
                        ErrorCode.ACTIVE_CHECKOUT_SESSION_EXISTS,
                        "An incompatible active checkout session already exists for cart: " + lockedCart.getId()
                );
            }
            attachPrepareRequest(prepareRequest, activeSession);
            return toResponse(activeSession);
        }

        Cart cart = cartService.validateAndRefreshCart(request.cartId());
        List<CartItem> items = cartService.listItems(cart.getId());
        if (items.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_CART, "Cart is empty: " + cart.getId());
        }

        items = items.stream()
                .sorted(Comparator.comparing(item -> item.getSku().getId()))
                .toList();

        for (CartItem item : items) {
            inventorySnapshotRepository.findBySkuIdForUpdate(item.getSku().getId());
            availabilityService.ensureAvailable(item.getSku().getId(), item.getQuantity());
        }

        OffsetDateTime expiresAt = request.expiresAt() == null ? OffsetDateTime.now().plusMinutes(15) : request.expiresAt();
        ResolvedCheckoutContext refreshedContext = resolveCheckoutContext(cart, request.customerId(), request.addressId());
        CheckoutSession session = createSession(
                cart,
                refreshedContext.customer(),
                refreshedContext.shippingAddress(),
                request.shippingFee(),
                request.installFee(),
                expiresAt
        );
        session.setReservedUntil(expiresAt);
        session = repository.save(session);

        List<CheckoutSessionItem> sessionItems = createSessionItems(session, items);
        itemRepository.saveAll(sessionItems);
        stockReservationService.reserveForCheckout(session, items, expiresAt);
        attachPrepareRequest(prepareRequest, session);
        cart.touch();
        eventPublisher.publishEvent(new CheckoutPreparedEvent(session.getId(), cart.getId()));
        if (domainEventPublisher != null && commerceEventFactory != null) {
            int itemCount = sessionItems.stream().mapToInt(CheckoutSessionItem::getQuantity).sum();
            domainEventPublisher.publish(commerceEventFactory.checkoutPrepared(session, itemCount));
        }
        return toResponse(session);
    }

    @Transactional(readOnly = true)
    public CheckoutSession getById(UUID id) {
        return findById(id);
    }

    @Transactional(readOnly = true)
    public CheckoutSessionResponse getResponseById(UUID id) {
        CheckoutSession session = getById(id);
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    @Transactional(readOnly = true)
    public CheckoutSessionResponse getCheckoutSessionResponseById(UUID id) {
        return getResponseById(id);
    }

    @Transactional(readOnly = true)
    public CheckoutSession getBySessionCode(String sessionCode) {
        return repository.findBySessionCode(sessionCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHECKOUT_SESSION_NOT_FOUND,
                        "Checkout session not found with code: " + sessionCode
                ));
    }

    @Transactional(readOnly = true)
    public CheckoutSessionResponse getResponseBySessionCode(String sessionCode) {
        CheckoutSession session = getBySessionCode(sessionCode);
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    @Transactional(readOnly = true)
    public CheckoutSessionResponse getCheckoutSessionResponseByCode(String sessionCode) {
        return getResponseBySessionCode(sessionCode);
    }

    @Transactional(readOnly = true)
    public InternalCheckoutOrderSnapshotResponse getOrderSnapshot(UUID id) {
        CheckoutSession session = findById(id);
        List<CheckoutSessionItem> items = itemRepository.findByCheckoutSessionId(session.getId());
        return new InternalCheckoutOrderSnapshotResponse(
                session.getId(),
                session.getSessionCode(),
                session.getStatus().name(),
                session.getCart().getId(),
                session.getCustomer() == null ? null : session.getCustomer().getId(),
                session.getCustomer() == null ? null : session.getCustomer().getFullName(),
                session.getCustomer() == null ? null : session.getCustomer().getPhone(),
                session.getCustomer() == null ? null : session.getCustomer().getEmail(),
                session.getSubtotalAmount(),
                session.getDiscountAmount(),
                session.getShippingFee(),
                session.getInstallFee(),
                session.getTotalAmount(),
                "VND",
                toAddressResponse(session),
                session.getReservedUntil(),
                session.getExpiresAt(),
                items.stream()
                        .map(item -> new InternalCheckoutOrderItemResponse(
                                item.getSku().getId(),
                                item.getSku().getSkuCode(),
                                item.getSku().getName(),
                                item.getQuantity(),
                                item.getUnitPrice(),
                                item.getLineTotal()
                        ))
                        .toList()
        );
    }

    @Transactional(readOnly = true)
    public Page<CheckoutSession> search(UUID cartId, UUID customerId, CheckoutSessionStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(cartId, customerId, status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<CheckoutSessionResponse> search(CheckoutSessionSearchRequest request) {
        return search(request.cartId(), request.customerId(), request.status(), request.page(), request.pageSize())
                .map(session -> mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId())));
    }

    @Transactional(readOnly = true)
    public Page<CheckoutSessionResponse> searchCheckoutSessionsForAdmin(CheckoutSessionSearchRequest request) {
        return search(request);
    }

    @Transactional
    public CheckoutSessionResponse reserve(UUID id, ReserveCheckoutSessionRequest request) {
        CheckoutSession session = reserve(id, request.reservedUntil());
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    @Transactional
    public CheckoutSessionResponse reserveCheckoutSession(UUID id, ReserveCheckoutSessionRequest request) {
        return reserve(id, request);
    }

    @Transactional
    public CheckoutSessionResponse completeResponse(UUID id) {
        CheckoutSession session = complete(id);
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    @Transactional
    public CheckoutSessionResponse completeCheckoutSessionAndReturnResponse(UUID id) {
        return completeResponse(id);
    }

    @Transactional
    public CheckoutSessionResponse cancelResponse(UUID id) {
        CheckoutSession session = cancel(id);
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    @Transactional
    public CheckoutSessionResponse cancelCheckoutSessionAndReturnResponse(UUID id) {
        return cancelResponse(id);
    }

    @Transactional
    public CheckoutSessionResponse expireResponse(UUID id) {
        CheckoutSession session = expire(id);
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    @Transactional
    public CheckoutSessionResponse expireCheckoutSessionAndReturnResponse(UUID id) {
        return expireResponse(id);
    }

    @Transactional
    public CheckoutSession reserve(UUID id, OffsetDateTime reservedUntil) {
        CheckoutSession session = findById(id);
        transitionStatus(session, CheckoutSessionStatus.RESERVED);
        session.setReservedUntil(reservedUntil);
        stockReservationService.reserveForCheckout(session, cartService.listItems(session.getCart().getId()), reservedUntil);
        return repository.save(session);
    }

    @Transactional
    public CheckoutSession complete(UUID id) {
        CheckoutSession session = findById(id);
        transitionStatus(session, CheckoutSessionStatus.COMPLETED);
        CheckoutSession saved = repository.save(session);
        stockReservationService.completeByCheckoutSession(session.getId());
        cartService.markCheckedOut(session.getCart().getId());
        return saved;
    }

    @Transactional
    public CheckoutSession cancel(UUID id) {
        CheckoutSession session = findById(id);
        transitionStatus(session, CheckoutSessionStatus.CANCELLED);
        CheckoutSession saved = repository.save(session);
        stockReservationService.releaseByCheckoutSession(session.getId());
        return saved;
    }

    @Transactional
    public CheckoutSession expire(UUID id) {
        CheckoutSession session = findById(id);
        transitionStatus(session, CheckoutSessionStatus.EXPIRED);
        CheckoutSession saved = repository.save(session);
        stockReservationService.expireByCheckoutSession(session.getId());
        return saved;
    }

    private List<CheckoutSessionItem> createSessionItems(CheckoutSession session, List<CartItem> items) {
        return items.stream()
                .map(item -> {
                    CheckoutSessionItem sessionItem = new CheckoutSessionItem();
                    sessionItem.setCheckoutSession(session);
                    sessionItem.setSku(item.getSku());
                    sessionItem.setQuantity(item.getQuantity());
                    sessionItem.setUnitPrice(item.getUnitPrice());
                    sessionItem.setLineTotal(item.getLineTotal());
                    return sessionItem;
                })
                .toList();
    }

    private CheckoutSession findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CHECKOUT_SESSION_NOT_FOUND,
                        "Checkout session not found with id: " + id
                ));
    }

    private CheckoutSessionResponse resolveExistingPrepareRequest(
            CheckoutPrepareRequest prepareRequest,
            String requestHash
    ) {
        if (!prepareRequest.getRequestHash().equals(requestHash)) {
            throw new BusinessException(
                    ErrorCode.IDEMPOTENCY_KEY_REUSED,
                    "Idempotency key was already used with a different request"
            );
        }
        CheckoutSession session = prepareRequest.getCheckoutSession();
        if (session == null) {
            throw new IllegalStateException(
                    "Idempotency key is not linked to a checkout session: " + prepareRequest.getIdempotencyKey()
            );
        }
        return toResponse(session);
    }

    private CheckoutSession expireElapsedActiveSession(UUID cartId, OffsetDateTime now) {
        CheckoutSession session = repository
                .findFirstByCartIdAndStatusInOrderByCreatedAtDesc(cartId, ACTIVE_STATUSES)
                .orElse(null);
        if (session == null) {
            return null;
        }

        OffsetDateTime deadline = session.getReservedUntil() == null
                ? session.getExpiresAt()
                : session.getReservedUntil();
        if (deadline == null || deadline.isAfter(now)) {
            return session;
        }

        transitionStatus(session, CheckoutSessionStatus.EXPIRED);
        repository.save(session);
        stockReservationService.expireByCheckoutSession(session.getId());
        return null;
    }

    private boolean isCompatible(
            CheckoutSession session,
            Cart cart,
            List<CartItem> cartItems,
            PrepareCheckoutRequest request,
            ResolvedCheckoutContext context
    ) {
        UUID expectedCustomerId = context.customer() == null ? null : context.customer().getId();
        UUID sessionCustomerId = session.getCustomer() == null ? null : session.getCustomer().getId();
        if (!Objects.equals(expectedCustomerId, sessionCustomerId)
                || !sameAmount(defaultZero(request.shippingFee()), session.getShippingFee())
                || !sameAmount(defaultZero(request.installFee()), session.getInstallFee())
                || !sameAmount(cart.getSubtotalAmount(), session.getSubtotalAmount())
                || !sameAmount(cart.getTotalDiscountAmount(), session.getDiscountAmount())
                || !sameAmount(
                        cart.getTotalAmount()
                                .add(defaultZero(request.shippingFee()))
                                .add(defaultZero(request.installFee())),
                        session.getTotalAmount()
                )
                || !Objects.equals(cart.getCouponCode(), session.getCouponCode())
                || !sameShippingAddress(session, context.shippingAddress())) {
            return false;
        }

        if (request.expiresAt() != null
                && (session.getExpiresAt() == null
                || !request.expiresAt().toInstant().equals(session.getExpiresAt().toInstant()))) {
            return false;
        }

        List<CheckoutSessionItem> sessionItems = itemRepository.findByCheckoutSessionId(session.getId()).stream()
                .sorted(Comparator.comparing(item -> item.getSku().getId()))
                .toList();
        if (cartItems.size() != sessionItems.size()) {
            return false;
        }

        for (int index = 0; index < cartItems.size(); index++) {
            CartItem cartItem = cartItems.get(index);
            CheckoutSessionItem sessionItem = sessionItems.get(index);
            if (!cartItem.getSku().getId().equals(sessionItem.getSku().getId())
                    || !Objects.equals(cartItem.getQuantity(), sessionItem.getQuantity())
                    || !sameAmount(cartItem.getUnitPrice(), sessionItem.getUnitPrice())
                    || !sameAmount(cartItem.getLineTotal(), sessionItem.getLineTotal())) {
                return false;
            }
        }
        return true;
    }

    private void attachPrepareRequest(CheckoutPrepareRequest prepareRequest, CheckoutSession session) {
        prepareRequest.setCheckoutSession(session);
        prepareRequestRepository.save(prepareRequest);
    }

    private CheckoutSessionResponse toResponse(CheckoutSession session) {
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    private String hashRequest(PrepareCheckoutRequest request) {
        String canonicalRequest = String.join("|",
                request.cartId().toString(),
                request.customerId() == null ? "" : request.customerId().toString(),
                request.addressId() == null ? "" : request.addressId().toString(),
                canonicalAmount(request.shippingFee()),
                canonicalAmount(request.installFee()),
                request.expiresAt() == null ? "" : request.expiresAt().toInstant().toString()
        );
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(canonicalRequest.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private String canonicalAmount(BigDecimal amount) {
        return defaultZero(amount).stripTrailingZeros().toPlainString();
    }

    private BigDecimal defaultZero(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private boolean sameAmount(BigDecimal first, BigDecimal second) {
        return first != null && second != null && first.compareTo(second) == 0;
    }

    private ResolvedCheckoutContext resolveCheckoutContext(Cart cart, UUID customerId, UUID addressId) {
        Customer customer = customerId == null ? cart.getCustomer() : customerService.getById(customerId);
        CustomerAddress shippingAddress = customerAddressService.resolveForCheckout(
                addressId,
                customer == null ? null : customer.getId()
        );
        return new ResolvedCheckoutContext(customer, shippingAddress);
    }

    private void applyShippingAddressSnapshot(CheckoutSession session, CustomerAddress shippingAddress) {
        if (shippingAddress == null) {
            session.setShippingAddressId(null);
            session.setReceiverName(null);
            session.setReceiverPhone(null);
            session.setProvince(null);
            session.setDistrict(null);
            session.setWard(null);
            session.setAddressLine(null);
            return;
        }
        session.setShippingAddressId(shippingAddress.getId());
        session.setReceiverName(shippingAddress.getReceiverName());
        session.setReceiverPhone(shippingAddress.getReceiverPhone());
        session.setProvince(shippingAddress.getProvince());
        session.setDistrict(shippingAddress.getDistrict());
        session.setWard(shippingAddress.getWard());
        session.setAddressLine(shippingAddress.getAddressLine());
    }

    private boolean sameShippingAddress(CheckoutSession session, CustomerAddress shippingAddress) {
        if (shippingAddress == null) {
            return session.getShippingAddressId() == null
                    && session.getReceiverName() == null
                    && session.getReceiverPhone() == null
                    && session.getProvince() == null
                    && session.getDistrict() == null
                    && session.getWard() == null
                    && session.getAddressLine() == null;
        }
        return Objects.equals(session.getShippingAddressId(), shippingAddress.getId())
                && Objects.equals(session.getReceiverName(), shippingAddress.getReceiverName())
                && Objects.equals(session.getReceiverPhone(), shippingAddress.getReceiverPhone())
                && Objects.equals(session.getProvince(), shippingAddress.getProvince())
                && Objects.equals(session.getDistrict(), shippingAddress.getDistrict())
                && Objects.equals(session.getWard(), shippingAddress.getWard())
                && Objects.equals(session.getAddressLine(), shippingAddress.getAddressLine());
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

    private String generateSessionCode() {
        String sessionCode;
        do {
            sessionCode = "CHK-" + UUID.randomUUID();
        } while (repository.existsBySessionCode(sessionCode));
        return sessionCode;
    }

    private void transitionStatus(CheckoutSession session, CheckoutSessionStatus target) {
        session.getStatus().ensureCanTransitionTo(target, "checkout session " + session.getId());
        session.setStatus(target);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private record ResolvedCheckoutContext(
            Customer customer,
            CustomerAddress shippingAddress
    ) {
    }
}
