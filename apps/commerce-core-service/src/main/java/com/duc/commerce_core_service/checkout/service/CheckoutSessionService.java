package com.duc.commerce_core_service.checkout.service;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.checkout.dto.request.CheckoutSessionSearchRequest;
import com.duc.commerce_core_service.checkout.dto.request.CreateCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.request.ReserveCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import com.duc.commerce_core_service.checkout.mapper.CheckoutSessionMapper;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class CheckoutSessionService {

    private final CheckoutSessionRepository repository;
    private final CartService cartService;
    private final CustomerService customerService;
    private final CheckoutSessionMapper mapper;

    public CheckoutSessionService(
            CheckoutSessionRepository repository,
            CartService cartService,
            CustomerService customerService,
            CheckoutSessionMapper mapper
    ) {
        this.repository = repository;
        this.cartService = cartService;
        this.customerService = customerService;
        this.mapper = mapper;
    }

    @Transactional
    public CheckoutSessionResponse create(CreateCheckoutSessionRequest request) {
        return mapper.toResponse(create(request.cartId(), request.customerId(), request.shippingFee(), request.expiresAt()));
    }

    @Transactional
    public CheckoutSession create(UUID cartId, UUID customerId, BigDecimal shippingFee, OffsetDateTime expiresAt) {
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
        session.setTotalAmount(cart.getTotalAmount().add(session.getShippingFee()));
        session.setCouponCode(cart.getCouponCode());
        session.setExpiresAt(expiresAt);
        return repository.save(session);
    }

    @Transactional(readOnly = true)
    public CheckoutSession getById(UUID id) {
        return findById(id);
    }

    @Transactional(readOnly = true)
    public CheckoutSessionResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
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
        return mapper.toResponse(getBySessionCode(sessionCode));
    }

    @Transactional(readOnly = true)
    public Page<CheckoutSession> search(UUID cartId, UUID customerId, CheckoutSessionStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (cartId != null) {
            return repository.findByCartId(cartId, pageable);
        }

        if (customerId != null) {
            return repository.findByCustomerId(customerId, pageable);
        }

        if (status != null) {
            return repository.findByStatus(status, pageable);
        }

        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<CheckoutSessionResponse> search(CheckoutSessionSearchRequest request) {
        return search(request.cartId(), request.customerId(), request.status(), request.page(), request.pageSize())
                .map(mapper::toResponse);
    }

    @Transactional
    public CheckoutSessionResponse reserve(UUID id, ReserveCheckoutSessionRequest request) {
        return mapper.toResponse(reserve(id, request.reservedUntil()));
    }

    @Transactional
    public CheckoutSessionResponse completeResponse(UUID id) {
        return mapper.toResponse(complete(id));
    }

    @Transactional
    public CheckoutSessionResponse cancelResponse(UUID id) {
        return mapper.toResponse(cancel(id));
    }

    @Transactional
    public CheckoutSessionResponse expireResponse(UUID id) {
        return mapper.toResponse(expire(id));
    }

    @Transactional
    public CheckoutSession reserve(UUID id, OffsetDateTime reservedUntil) {
        CheckoutSession session = findById(id);
        requireStatus(session, CheckoutSessionStatus.PREPARED);
        session.setStatus(CheckoutSessionStatus.RESERVED);
        session.setReservedUntil(reservedUntil);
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
        return repository.save(session);
    }

    @Transactional
    public CheckoutSession expire(UUID id) {
        CheckoutSession session = findById(id);
        if (session.getStatus() == CheckoutSessionStatus.COMPLETED) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION, "Completed checkout session cannot be expired");
        }

        session.setStatus(CheckoutSessionStatus.EXPIRED);
        return repository.save(session);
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
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
