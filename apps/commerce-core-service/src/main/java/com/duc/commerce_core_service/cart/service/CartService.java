package com.duc.commerce_core_service.cart.service;

import com.duc.commerce_core_service.cart.dto.request.AddCartItemRequest;
import com.duc.commerce_core_service.cart.dto.request.ApplyCouponRequest;
import com.duc.commerce_core_service.cart.dto.request.CartSearchRequest;
import com.duc.commerce_core_service.cart.dto.request.CreateCustomerCartRequest;
import com.duc.commerce_core_service.cart.dto.request.CreateGuestCartRequest;
import com.duc.commerce_core_service.cart.dto.request.GetOrCreateCartRequest;
import com.duc.commerce_core_service.cart.dto.request.MergeGuestCartRequest;
import com.duc.commerce_core_service.cart.dto.request.UpdateCartItemByIdRequest;
import com.duc.commerce_core_service.cart.dto.request.UpdateCartItemQuantityRequest;
import com.duc.commerce_core_service.cart.dto.response.CartItemResponse;
import com.duc.commerce_core_service.cart.dto.response.CartResponse;
import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import com.duc.commerce_core_service.cart.event.CartUpdatedEvent;
import com.duc.commerce_core_service.cart.mapper.CartMapper;
import com.duc.commerce_core_service.cart.repository.CartItemRepository;
import com.duc.commerce_core_service.cart.repository.CartRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.inventory.service.AvailabilityService;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.promotion.dto.CouponEvaluationResult;
import com.duc.commerce_core_service.product.service.SkuService;
import com.duc.commerce_core_service.promotion.service.CouponService;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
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
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CustomerService customerService;
    private final SkuService skuService;
    private final CouponService couponService;
    private final AvailabilityService availabilityService;
    private final CartMapper mapper;
    private final PaginationHelper paginationHelper;
    private final ApplicationEventPublisher eventPublisher;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            CustomerService customerService,
            SkuService skuService,
            CouponService couponService,
            AvailabilityService availabilityService,
            CartMapper mapper,
            PaginationHelper paginationHelper,
            ApplicationEventPublisher eventPublisher
    ) {
        this.paginationHelper = paginationHelper;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.customerService = customerService;
        this.skuService = skuService;
        this.couponService = couponService;
        this.availabilityService = availabilityService;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CartResponse getOrCreateCustomerCart(CreateCustomerCartRequest request) {
        Cart cart = getOrCreateCustomerCart(request.customerId());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse getOrCreateCustomerCartResponse(CreateCustomerCartRequest request) {
        return getOrCreateCustomerCart(request);
    }

    @Transactional
    public CartResponse getOrCreateGuestCart(CreateGuestCartRequest request) {
        Cart cart = getOrCreateGuestCart(request.guestToken());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse getOrCreateGuestCartResponse(CreateGuestCartRequest request) {
        return getOrCreateGuestCart(request);
    }

    @Transactional
    public CartResponse getOrCreateCart(GetOrCreateCartRequest request) {
        Cart cart = resolveOrCreateCart(request.customerId(), request.guestToken(), null);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse getOrCreateCartResponse(GetOrCreateCartRequest request) {
        return getOrCreateCart(request);
    }

    @Transactional
    public Cart getOrCreateCustomerCart(UUID customerId) {
        Customer customer = customerService.getById(customerId);
        Cart cart = cartRepository.findByCustomerIdAndStatus(customerId, CartStatus.ACTIVE).orElseGet(Cart::new);
        cart.setCustomer(customer);
        cart.setGuestToken(null);
        cart.setStatus(CartStatus.ACTIVE);
        return cartRepository.save(cart);
    }

    @Transactional
    public Cart getOrCreateGuestCart(String guestToken) {
        Cart cart = cartRepository.findByGuestTokenAndStatus(guestToken, CartStatus.ACTIVE).orElseGet(Cart::new);
        cart.setGuestToken(guestToken);
        cart.setStatus(CartStatus.ACTIVE);
        return cartRepository.save(cart);
    }

    @Transactional(readOnly = true)
    public Cart getById(UUID id) {
        return findById(id);
    }

    @Transactional(readOnly = true)
    public CartResponse getResponseById(UUID id) {
        Cart cart = getById(id);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(id));
    }

    @Transactional(readOnly = true)
    public CartResponse getCartResponseById(UUID id) {
        return getResponseById(id);
    }

    @Transactional(readOnly = true)
    public List<CartItem> listItems(UUID cartId) {
        findById(cartId);
        return cartItemRepository.findByCartId(cartId);
    }

    @Transactional(readOnly = true)
    public List<CartItemResponse> listItemResponses(UUID cartId) {
        return listItems(cartId).stream().map(mapper::toItemResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CartItemResponse> listCartItemResponses(UUID cartId) {
        return listItemResponses(cartId);
    }

    @Transactional(readOnly = true)
    public Page<Cart> search(CartStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);
        return status == null ? cartRepository.findAll(pageable) : cartRepository.findByStatus(status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<CartResponse> search(CartSearchRequest request) {
        return search(request.status(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CartResponse> searchCartResponsesForAdmin(CartSearchRequest request) {
        return search(request);
    }

    @Transactional
    public CartResponse addItem(UUID cartId, AddCartItemRequest request) {
        Cart cart = addItem(cartId, request.skuId(), request.quantity());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse addItemToCart(UUID cartId, AddCartItemRequest request) {
        return addItem(cartId, request);
    }

    @Transactional
    public CartResponse addItem(AddCartItemRequest request) {
        Cart cart = resolveOrCreateCart(request.customerId(), request.guestToken(), request.cartId());
        Cart updated = addItem(cart.getId(), request.skuId(), request.quantity());
        return mapper.toResponse(updated, cartItemRepository.findByCartId(updated.getId()));
    }

    @Transactional
    public CartResponse addItemToResolvedCart(AddCartItemRequest request) {
        return addItem(request);
    }

    @Transactional
    public CartResponse updateItemQuantity(UUID cartId, UpdateCartItemQuantityRequest request) {
        Cart cart = updateItemQuantity(cartId, request.skuId(), request.quantity());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse updateCartItemQuantity(UUID cartId, UpdateCartItemQuantityRequest request) {
        return updateItemQuantity(cartId, request);
    }

    @Transactional
    public CartResponse updateQuantity(UUID itemId, UpdateCartItemByIdRequest request) {
        Cart cart = updateQuantity(itemId, request.quantity());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse updateCartItemQuantityById(UUID itemId, UpdateCartItemByIdRequest request) {
        return updateQuantity(itemId, request);
    }

    @Transactional
    public CartResponse removeItemResponse(UUID cartId, UUID skuId) {
        Cart cart = removeItem(cartId, skuId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse removeCartItemBySku(UUID cartId, UUID skuId) {
        return removeItemResponse(cartId, skuId);
    }

    @Transactional
    public CartResponse removeItem(UUID itemId) {
        Cart cart = removeItemById(itemId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse removeCartItemById(UUID itemId) {
        return removeItem(itemId);
    }

    @Transactional
    public CartResponse mergeGuestCart(MergeGuestCartRequest request) {
        Cart cart = mergeGuestCart(request.customerId(), request.guestToken());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse mergeGuestCartResponse(MergeGuestCartRequest request) {
        return mergeGuestCart(request);
    }

    @Transactional
    public CartResponse applyCoupon(UUID cartId, ApplyCouponRequest request) {
        Cart cart = applyCoupon(cartId, request.couponCode());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse applyCouponToCart(UUID cartId, ApplyCouponRequest request) {
        return applyCoupon(cartId, request);
    }

    @Transactional
    public CartResponse clearCouponResponse(UUID cartId) {
        Cart cart = clearCoupon(cartId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse clearCartCoupon(UUID cartId) {
        return clearCouponResponse(cartId);
    }

    @Transactional
    public CartResponse expireResponse(UUID cartId) {
        Cart cart = expire(cartId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse expireCartAndReturnResponse(UUID cartId) {
        return expireResponse(cartId);
    }

    @Transactional
    public CartResponse markCheckedOutResponse(UUID cartId) {
        Cart cart = markCheckedOut(cartId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse markCartCheckedOutAndReturnResponse(UUID cartId) {
        return markCheckedOutResponse(cartId);
    }

    @Transactional
    public Cart addItem(UUID cartId, UUID skuId, int quantity) {
        if (quantity < 1) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Quantity must be greater than zero");
        }

        Cart cart = findActiveCart(cartId);
        Sku sku = skuService.findActiveById(skuId);
        availabilityService.ensureSellable(sku);
        int currentQuantity = cartItemRepository.findByCartIdAndSkuId(cartId, skuId)
                .map(CartItem::getQuantity)
                .orElse(0);
        availabilityService.ensureAvailable(skuId, currentQuantity + quantity);
        BigDecimal unitPrice = skuService.getCurrentSellPrice(skuId);

        CartItem item = cartItemRepository.findByCartIdAndSkuId(cartId, skuId).orElseGet(CartItem::new);
        item.setCart(cart);
        item.setSku(sku);
        item.setQuantity((item.getQuantity() == null ? 0 : item.getQuantity()) + quantity);
        item.setUnitPrice(unitPrice);
        item.setLineTotal(calculateLineTotal(item));
        cartItemRepository.save(item);

        Cart updated = recalculateTotals(cartId);
        publishCartUpdated(updated.getId());
        return updated;
    }

    @Transactional
    public Cart updateItemQuantity(UUID cartId, UUID skuId, int quantity) {
        if (quantity < 1) {
            return removeItem(cartId, skuId);
        }

        findActiveCart(cartId);
        availabilityService.ensureSellable(skuId);
        availabilityService.ensureAvailable(skuId, quantity);
        CartItem item = findItem(cartId, skuId);
        item.setQuantity(quantity);
        item.setUnitPrice(skuService.getCurrentSellPrice(skuId));
        item.setLineTotal(calculateLineTotal(item));
        cartItemRepository.save(item);

        Cart updated = recalculateTotals(cartId);
        publishCartUpdated(updated.getId());
        return updated;
    }

    @Transactional
    public Cart updateQuantity(UUID itemId, int quantity) {
        CartItem item = findItemById(itemId);
        UUID cartId = item.getCart().getId();
        if (quantity < 1) {
            return removeItemById(itemId);
        }

        findActiveCart(cartId);
        UUID skuId = item.getSku().getId();
        availabilityService.ensureSellable(skuId);
        availabilityService.ensureAvailable(skuId, quantity);
        item.setQuantity(quantity);
        item.setUnitPrice(skuService.getCurrentSellPrice(skuId));
        item.setLineTotal(calculateLineTotal(item));
        cartItemRepository.save(item);
        Cart updated = recalculateTotals(cartId);
        publishCartUpdated(updated.getId());
        return updated;
    }

    @Transactional
    public Cart removeItem(UUID cartId, UUID skuId) {
        findActiveCart(cartId);
        CartItem item = findItem(cartId, skuId);
        cartItemRepository.delete(item);
        Cart updated = recalculateTotals(cartId);
        publishCartUpdated(updated.getId());
        return updated;
    }

    @Transactional
    public Cart removeItemById(UUID itemId) {
        CartItem item = findItemById(itemId);
        UUID cartId = item.getCart().getId();
        findActiveCart(cartId);
        cartItemRepository.delete(item);
        Cart updated = recalculateTotals(cartId);
        publishCartUpdated(updated.getId());
        return updated;
    }

    @Transactional
    public Cart applyCoupon(UUID cartId, String couponCode) {
        Cart cart = findActiveCart(cartId);
        UUID customerId = cart.getCustomer() == null ? null : cart.getCustomer().getId();
        List<CartItem> items = cartItemRepository.findByCartId(cartId);
        CouponEvaluationResult result = couponService.evaluateForCart(couponCode, customerId, items);
        cart.setCouponCode(couponCode);
        cart.setCartDiscountAmount(result.discountAmount());
        cart = cartRepository.save(cart);
        Cart updated = recalculateTotals(cartId);
        publishCartUpdated(updated.getId());
        return updated;
    }

    private Cart clearCoupon(Cart cart) {
        cart.setCouponCode(null);
        cart.setCartDiscountAmount(BigDecimal.ZERO);
        return cartRepository.save(cart);
    }

    @Transactional
    public Cart clearCoupon(UUID cartId) {
        Cart cart = findActiveCart(cartId);
        clearCoupon(cart);
        Cart updated = recalculateTotals(cartId);
        publishCartUpdated(updated.getId());
        return updated;
    }

    @Transactional
    public Cart expire(UUID cartId) {
        Cart cart = findActiveCart(cartId);
        transitionStatus(cart, CartStatus.EXPIRED);
        cart.setExpiresAt(OffsetDateTime.now());
        return cartRepository.save(cart);
    }

    @Transactional
    public Cart markCheckedOut(UUID cartId) {
        Cart cart = findActiveCart(cartId);
        transitionStatus(cart, CartStatus.CHECKED_OUT);
        return cartRepository.save(cart);
    }

    @Transactional
    public Cart mergeGuestCart(UUID customerId, String guestToken) {
        Cart customerCart = getOrCreateCustomerCart(customerId);
        Cart guestCart = cartRepository.findByGuestTokenAndStatus(guestToken, CartStatus.ACTIVE).orElse(null);
        if (guestCart == null || guestCart.getId().equals(customerCart.getId())) {
            return validateAndRefreshCart(customerCart.getId());
        }

        List<CartItem> guestItems = cartItemRepository.findByCartId(guestCart.getId());
        for (CartItem guestItem : guestItems) {
            addItem(customerCart.getId(), guestItem.getSku().getId(), guestItem.getQuantity());
        }

        transitionStatus(guestCart, CartStatus.EXPIRED);
        guestCart.setExpiresAt(OffsetDateTime.now());
        cartRepository.save(guestCart);
        Cart updated = validateAndRefreshCart(customerCart.getId());
        publishCartUpdated(updated.getId());
        return updated;
    }

    @Transactional
    public Cart validateAndRefreshCart(UUID cartId) {
        Cart cart = findActiveCart(cartId);
        List<CartItem> items = cartItemRepository.findByCartId(cartId);
        for (CartItem item : items) {
            UUID skuId = item.getSku().getId();
            availabilityService.ensureSellable(skuId);
            availabilityService.ensureAvailable(skuId, item.getQuantity());
            item.setUnitPrice(skuService.getCurrentSellPrice(skuId));
            item.setLineTotal(calculateLineTotal(item));
        }
        cartItemRepository.saveAll(items);
        return recalculateTotals(cart.getId());
    }

    public Cart findById(UUID id) {
        return cartRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CART_NOT_FOUND,
                        "Cart not found with id: " + id
                ));
    }

    public Cart findActiveCart(UUID id) {
        Cart cart = findById(id);
        if (cart.getStatus() != CartStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_CART, "Cart is not active: " + id);
        }
        return cart;
    }

    @Transactional
    public Cart findActiveCartForUpdate(UUID id) {
        Cart cart = cartRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CART_NOT_FOUND,
                        "Cart not found with id: " + id
                ));
        if (cart.getStatus() != CartStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_CART, "Cart is not active: " + id);
        }
        return cart;
    }

    private Cart recalculateTotals(UUID cartId) {
        Cart cart = findById(cartId);
        List<CartItem> items = cartItemRepository.findByCartId(cartId);
        for (CartItem item : items) {
            item.setUnitPrice(skuService.getCurrentSellPrice(item.getSku().getId()));
            item.setLineTotal(calculateLineTotal(item));
        }
        cartItemRepository.saveAll(items);

        BigDecimal subtotal = items.stream()
                .map(CartItem::getLineTotal)
                .map(lineTotal -> lineTotal == null ? BigDecimal.ZERO : lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal itemDiscount = BigDecimal.ZERO;
        BigDecimal cartDiscount = recalculateCouponDiscount(cart, items);
        BigDecimal totalDiscount = itemDiscount.add(cartDiscount);

        cart.setSubtotalAmount(subtotal);
        cart.setItemDiscountAmount(itemDiscount);
        cart.setTotalDiscountAmount(totalDiscount);
        cart.setTotalAmount(subtotal.subtract(totalDiscount).max(BigDecimal.ZERO));
        return cartRepository.save(cart);
    }

    private CartItem findItem(UUID cartId, UUID skuId) {
        return cartItemRepository.findByCartIdAndSkuId(cartId, skuId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CART_ITEM_NOT_FOUND,
                        "Cart item not found for cart id " + cartId + " and sku id " + skuId
                ));
    }

    private CartItem findItemById(UUID itemId) {
        return cartItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CART_ITEM_NOT_FOUND,
                        "Cart item not found with id: " + itemId
                ));
    }

    private Cart resolveOrCreateCart(UUID customerId, String guestToken, UUID cartId) {
        if (cartId != null) {
            return findActiveCart(cartId);
        }
        if (customerId != null) {
            return getOrCreateCustomerCart(customerId);
        }
        if (guestToken != null && !guestToken.isBlank()) {
            return getOrCreateGuestCart(guestToken);
        }
        throw new BusinessException(ErrorCode.INVALID_CART, "Cart id, customer id, or guest token is required");
    }

    private BigDecimal calculateLineTotal(CartItem item) {
        BigDecimal unitPrice = item.getUnitPrice() == null ? BigDecimal.ZERO : item.getUnitPrice();
        Integer quantity = item.getQuantity() == null ? 0 : item.getQuantity();
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    private BigDecimal recalculateCouponDiscount(Cart cart, List<CartItem> items) {
        if (cart.getCouponCode() == null || cart.getCouponCode().isBlank()) {
            cart.setCouponCode(null);
            cart.setCartDiscountAmount(BigDecimal.ZERO);
            return BigDecimal.ZERO;
        }

        UUID customerId = cart.getCustomer() == null ? null : cart.getCustomer().getId();
        try {
            BigDecimal discountAmount = couponService.evaluateForCart(cart.getCouponCode(), customerId, items).discountAmount();
            cart.setCartDiscountAmount(discountAmount);
            return discountAmount;
        } catch (BusinessException ex) {
            if (ex.getErrorCode() != ErrorCode.INVALID_COUPON
                    && ex.getErrorCode() != ErrorCode.COUPON_NOT_FOUND
                    && ex.getErrorCode() != ErrorCode.PROMOTION_NOT_FOUND) {
                throw ex;
            }
            cart.setCouponCode(null);
            cart.setCartDiscountAmount(BigDecimal.ZERO);
            return BigDecimal.ZERO;
        }
    }

    private void transitionStatus(Cart cart, CartStatus target) {
        cart.getStatus().ensureCanTransitionTo(target, "cart " + cart.getId());
        cart.setStatus(target);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private void publishCartUpdated(UUID cartId) {
        eventPublisher.publishEvent(new CartUpdatedEvent(cartId));
    }
}
