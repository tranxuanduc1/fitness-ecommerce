package com.duc.commerce_core_service.checkout.service;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.checkout.dto.request.CheckoutSessionSearchRequest;
import com.duc.commerce_core_service.checkout.dto.request.CreateCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.request.PrepareCheckoutRequest;
import com.duc.commerce_core_service.checkout.dto.request.ReserveCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.entity.CheckoutSessionItem;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import com.duc.commerce_core_service.checkout.event.CheckoutPreparedEvent;
import com.duc.commerce_core_service.checkout.mapper.CheckoutSessionMapper;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionItemRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.inventory.service.AvailabilityService;
import com.duc.commerce_core_service.inventory.service.StockReservationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CheckoutSessionService {

    private final CheckoutSessionRepository repository;
    private final CheckoutSessionItemRepository itemRepository;
    private final CartService cartService;
    private final CustomerService customerService;
    private final AvailabilityService availabilityService;
    private final StockReservationService stockReservationService;
    private final CheckoutSessionMapper mapper;
    private final PaginationHelper paginationHelper;
    private final ApplicationEventPublisher eventPublisher;

    public CheckoutSessionService(
            CheckoutSessionRepository repository,
            CheckoutSessionItemRepository itemRepository,
            CartService cartService,
            CustomerService customerService,
            AvailabilityService availabilityService,
            StockReservationService stockReservationService,
            CheckoutSessionMapper mapper,
            PaginationHelper paginationHelper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.itemRepository = itemRepository;
        this.cartService = cartService;
        this.customerService = customerService;
        this.availabilityService = availabilityService;
        this.stockReservationService = stockReservationService;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CheckoutSessionResponse create(CreateCheckoutSessionRequest request) {
        CheckoutSession session = create(request.cartId(), request.customerId(), request.shippingFee(), request.installFee(), request.expiresAt());
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
    }

    @Transactional
    public CheckoutSession create(UUID cartId, UUID customerId, BigDecimal shippingFee, BigDecimal installFee, OffsetDateTime expiresAt) {
        Cart cart = cartService.findActiveCart(cartId);
        Customer customer = customerId == null ? cart.getCustomer() : customerService.getById(customerId);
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
        return repository.save(session);
    }

    @Transactional
    public CheckoutSessionResponse prepareCheckout(PrepareCheckoutRequest request) {
        Cart cart = cartService.validateAndRefreshCart(request.cartId());
        List<CartItem> items = cartService.listItems(cart.getId());
        if (items.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_CART, "Cart is empty: " + cart.getId());
        }

        for (CartItem item : items) {
            availabilityService.ensureAvailable(item.getSku().getId(), item.getQuantity());
        }

        OffsetDateTime expiresAt = request.expiresAt() == null ? OffsetDateTime.now().plusMinutes(15) : request.expiresAt();
        CheckoutSession session = create(
                cart.getId(),
                request.customerId(),
                request.shippingFee(),
                request.installFee(),
                expiresAt
        );
        session.setReservedUntil(expiresAt);
        session = repository.save(session);

        List<CheckoutSessionItem> sessionItems = createSessionItems(session, items);
        itemRepository.saveAll(sessionItems);
        stockReservationService.reserveForCheckout(session, items, expiresAt);
        eventPublisher.publishEvent(new CheckoutPreparedEvent(session.getId(), cart.getId()));
        return mapper.toResponse(session, itemRepository.findByCheckoutSessionId(session.getId()));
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
        requireStatus(session, CheckoutSessionStatus.PREPARED);
        session.setStatus(CheckoutSessionStatus.RESERVED);
        session.setReservedUntil(reservedUntil);
        stockReservationService.reserveForCheckout(session, cartService.listItems(session.getCart().getId()), reservedUntil);
        return repository.save(session);
    }

    @Transactional
    public CheckoutSession complete(UUID id) {
        CheckoutSession session = findById(id);
        if (session.getStatus() != CheckoutSessionStatus.PREPARED && session.getStatus() != CheckoutSessionStatus.RESERVED) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION, "Checkout session cannot be completed from status: " + session.getStatus());
        }

        session.setStatus(CheckoutSessionStatus.COMPLETED);
        CheckoutSession saved = repository.save(session);
        stockReservationService.completeByCheckoutSession(session.getId());
        cartService.markCheckedOut(session.getCart().getId());
        return saved;
    }

    @Transactional
    public CheckoutSession cancel(UUID id) {
        CheckoutSession session = findById(id);
        if (session.getStatus() == CheckoutSessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION, "Completed checkout session cannot be cancelled");
        }

        session.setStatus(CheckoutSessionStatus.CANCELLED);
        CheckoutSession saved = repository.save(session);
        stockReservationService.releaseByCheckoutSession(session.getId());
        return saved;
    }

    @Transactional
    public CheckoutSession expire(UUID id) {
        CheckoutSession session = findById(id);
        if (session.getStatus() == CheckoutSessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION, "Completed checkout session cannot be expired");
        }

        session.setStatus(CheckoutSessionStatus.EXPIRED);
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

    private String generateSessionCode() {
        String sessionCode;
        do {
            sessionCode = "CHK-" + UUID.randomUUID();
        } while (repository.existsBySessionCode(sessionCode));
        return sessionCode;
    }

    private void requireStatus(CheckoutSession session, CheckoutSessionStatus expected) {
        if (session.getStatus() != expected) {
            throw new BusinessException(
                    ErrorCode.INVALID_STATUS_TRANSITION,
                    "Expected checkout session status " + expected + " but was " + session.getStatus()
            );
        }
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
