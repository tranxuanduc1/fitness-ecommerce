package com.duc.commerce_core_service.cart.service;

import com.duc.commerce_core_service.cart.dto.request.AddCartItemRequest;
import com.duc.commerce_core_service.cart.dto.request.ApplyCouponRequest;
import com.duc.commerce_core_service.cart.dto.request.CartSearchRequest;
import com.duc.commerce_core_service.cart.dto.request.CreateCustomerCartRequest;
import com.duc.commerce_core_service.cart.dto.request.CreateGuestCartRequest;
import com.duc.commerce_core_service.cart.dto.request.UpdateCartItemQuantityRequest;
import com.duc.commerce_core_service.cart.dto.response.CartItemResponse;
import com.duc.commerce_core_service.cart.dto.response.CartResponse;
import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import com.duc.commerce_core_service.cart.mapper.CartMapper;
import com.duc.commerce_core_service.cart.repository.CartItemRepository;
import com.duc.commerce_core_service.cart.repository.CartRepository;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.pricing.service.PriceService;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.service.SkuService;
import com.duc.commerce_core_service.promotion.service.CouponService;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
    private final PriceService priceService;
    private final CouponService couponService;
    private final CartMapper mapper;
    private final PaginationHelper paginationHelper;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            CustomerService customerService,
            SkuService skuService,
            PriceService priceService,
            CouponService couponService,
            CartMapper mapper,
            PaginationHelper paginationHelper
    ) {
        this.paginationHelper = paginationHelper;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.customerService = customerService;
        this.skuService = skuService;
        this.priceService = priceService;
        this.couponService = couponService;
        this.mapper = mapper;
    }

    @Transactional
    public CartResponse getOrCreateCustomerCart(CreateCustomerCartRequest request) {
        Cart cart = getOrCreateCustomerCart(request.customerId());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse getOrCreateGuestCart(CreateGuestCartRequest request) {
        Cart cart = getOrCreateGuestCart(request.guestToken());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public Cart getOrCreateCustomerCart(UUID customerId) {
        Customer customer = customerService.getById(customerId);
        Cart cart = cartRepository.findByCustomerId(customerId).orElseGet(Cart::new);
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
    public List<CartItem> listItems(UUID cartId) {
        findById(cartId);
        return cartItemRepository.findByCartId(cartId);
    }

    @Transactional(readOnly = true)
    public List<CartItemResponse> listItemResponses(UUID cartId) {
        return listItems(cartId).stream().map(mapper::toItemResponse).toList();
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

    @Transactional
    public CartResponse addItem(UUID cartId, AddCartItemRequest request) {
        Cart cart = addItem(cartId, request.skuId(), request.quantity());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse updateItemQuantity(UUID cartId, UpdateCartItemQuantityRequest request) {
        Cart cart = updateItemQuantity(cartId, request.skuId(), request.quantity());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse removeItemResponse(UUID cartId, UUID skuId) {
        Cart cart = removeItem(cartId, skuId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse applyCoupon(UUID cartId, ApplyCouponRequest request) {
        Cart cart = applyCoupon(cartId, request.couponCode());
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse clearCouponResponse(UUID cartId) {
        Cart cart = clearCoupon(cartId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse expireResponse(UUID cartId) {
        Cart cart = expire(cartId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public CartResponse markCheckedOutResponse(UUID cartId) {
        Cart cart = markCheckedOut(cartId);
        return mapper.toResponse(cart, cartItemRepository.findByCartId(cart.getId()));
    }

    @Transactional
    public Cart addItem(UUID cartId, UUID skuId, int quantity) {
        if (quantity < 1) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Quantity must be greater than zero");
        }

        Cart cart = findActiveCart(cartId);
        Sku sku = skuService.findActiveById(skuId);
        BigDecimal unitPrice = priceService.getCurrentSellPrice(skuId);

        CartItem item = cartItemRepository.findByCartIdAndSkuId(cartId, skuId).orElseGet(CartItem::new);
        item.setCart(cart);
        item.setSku(sku);
        item.setQuantity((item.getQuantity() == null ? 0 : item.getQuantity()) + quantity);
        item.setUnitPrice(unitPrice);
        item.setPromotionDiscountAmount(BigDecimal.ZERO);
        item.setLineTotal(calculateLineTotal(item));
        cartItemRepository.save(item);

        return recalculateTotals(cartId);
    }

    @Transactional
    public Cart updateItemQuantity(UUID cartId, UUID skuId, int quantity) {
        if (quantity < 1) {
            return removeItem(cartId, skuId);
        }

        findActiveCart(cartId);
        CartItem item = findItem(cartId, skuId);
        item.setQuantity(quantity);
        item.setUnitPrice(priceService.getCurrentSellPrice(skuId));
        item.setLineTotal(calculateLineTotal(item));
        cartItemRepository.save(item);

        return recalculateTotals(cartId);
    }

    @Transactional
    public Cart removeItem(UUID cartId, UUID skuId) {
        findActiveCart(cartId);
        CartItem item = findItem(cartId, skuId);
        cartItemRepository.delete(item);
        return recalculateTotals(cartId);
    }

    @Transactional
    public Cart applyCoupon(UUID cartId, String couponCode) {
        Cart cart = findActiveCart(cartId);
        UUID customerId = cart.getCustomer() == null ? null : cart.getCustomer().getId();
        couponService.validateUsable(couponCode, customerId);
        cart.setCouponCode(couponCode);
        return cartRepository.save(cart);
    }

    @Transactional
    public Cart clearCoupon(UUID cartId) {
        Cart cart = findActiveCart(cartId);
        cart.setCouponCode(null);
        cart.setCartDiscountAmount(BigDecimal.ZERO);
        cart.setTotalDiscountAmount(cart.getItemDiscountAmount());
        cart.setTotalAmount(cart.getSubtotalAmount().subtract(cart.getTotalDiscountAmount()).max(BigDecimal.ZERO));
        return cartRepository.save(cart);
    }

    @Transactional
    public Cart expire(UUID cartId) {
        Cart cart = findActiveCart(cartId);
        cart.setStatus(CartStatus.EXPIRED);
        cart.setExpiresAt(OffsetDateTime.now());
        return cartRepository.save(cart);
    }

    @Transactional
    public Cart markCheckedOut(UUID cartId) {
        Cart cart = findActiveCart(cartId);
        cart.setStatus(CartStatus.CHECKED_OUT);
        return cartRepository.save(cart);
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

    private Cart recalculateTotals(UUID cartId) {
        Cart cart = findById(cartId);
        List<CartItem> items = cartItemRepository.findByCartId(cartId);

        BigDecimal subtotal = items.stream()
                .map(CartItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal itemDiscount = items.stream()
                .map(CartItem::getPromotionDiscountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cartDiscount = cart.getCartDiscountAmount() == null ? BigDecimal.ZERO : cart.getCartDiscountAmount();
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

    private BigDecimal calculateLineTotal(CartItem item) {
        BigDecimal discount = item.getPromotionDiscountAmount() == null ? BigDecimal.ZERO : item.getPromotionDiscountAmount();
        return item.getUnitPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()))
                .subtract(discount)
                .max(BigDecimal.ZERO);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
