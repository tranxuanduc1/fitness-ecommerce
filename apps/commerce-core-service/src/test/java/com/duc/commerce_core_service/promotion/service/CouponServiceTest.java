package com.duc.commerce_core_service.promotion.service;

import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.common.pagination.PaginationProperties;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.promotion.dto.CouponEvaluationResult;
import com.duc.commerce_core_service.promotion.entity.Coupon;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.entity.PromotionTarget;
import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import com.duc.commerce_core_service.promotion.enums.DiscountType;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import com.duc.commerce_core_service.promotion.mapper.CouponMapper;
import com.duc.commerce_core_service.promotion.repository.CouponRepository;
import com.duc.commerce_core_service.promotion.repository.CouponUsageRepository;
import com.duc.commerce_core_service.promotion.repository.PromotionTargetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

    private static final String COUPON_CODE = "SAVE20";

    @Mock
    private CouponRepository repository;

    @Mock
    private CouponUsageRepository usageRepository;

    @Mock
    private PromotionTargetRepository targetRepository;

    @Mock
    private PromotionService promotionService;

    private CouponService service;

    @BeforeEach
    void setUp() {
        service = new CouponService(
                repository,
                usageRepository,
                targetRepository,
                promotionService,
                new CouponMapper(),
                new PaginationHelper(new PaginationProperties(20, 100))
        );
    }

    @Test
    void evaluateForCartCalculatesPercentageDiscountForMatchingSkuAndCapsMaxDiscount() {
        Promotion promotion = promotion(DiscountType.PERCENTAGE, BigDecimal.valueOf(20));
        promotion.setMaxDiscountAmount(BigDecimal.valueOf(30));
        Coupon coupon = coupon(promotion);
        CartItem matchingItem = item(BigDecimal.valueOf(100), 2);
        CartItem nonMatchingItem = item(BigDecimal.valueOf(50), 2);

        when(repository.findByCouponCodeAndDeletedAtIsNull(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(targetRepository.findByPromotionId(promotion.getId()))
                .thenReturn(List.of(target(promotion, PromotionTargetScope.SKU, matchingItem.getSku().getId())));

        CouponEvaluationResult result = service.evaluateForCart(COUPON_CODE, UUID.randomUUID(), List.of(matchingItem, nonMatchingItem));

        assertThat(result.eligibleSubtotal()).isEqualByComparingTo(BigDecimal.valueOf(200));
        assertThat(result.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(30));
    }

    @Test
    void evaluateForCartUsesWholeCartWhenPromotionHasNoTargetsAndCapsDiscountBySubtotal() {
        Promotion promotion = promotion(DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(150));
        Coupon coupon = coupon(promotion);
        CartItem item = item(BigDecimal.valueOf(100), 1);

        when(repository.findByCouponCodeAndDeletedAtIsNull(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(targetRepository.findByPromotionId(promotion.getId())).thenReturn(List.of());

        CouponEvaluationResult result = service.evaluateForCart(COUPON_CODE, null, List.of(item));

        assertThat(result.eligibleSubtotal()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(result.discountAmount()).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void evaluateForCartThrowsWhenSubtotalDoesNotMeetMinOrderAmount() {
        Promotion promotion = promotion(DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(10));
        promotion.setMinOrderAmount(BigDecimal.valueOf(200));
        Coupon coupon = coupon(promotion);

        when(repository.findByCouponCodeAndDeletedAtIsNull(COUPON_CODE)).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> service.evaluateForCart(COUPON_CODE, null, List.of(item(BigDecimal.valueOf(100), 1))))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_COUPON));
    }

    @Test
    void evaluateForCartThrowsWhenCouponQuotaIsExhausted() {
        Promotion promotion = promotion(DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(10));
        Coupon coupon = coupon(promotion);
        coupon.setTotalQuota(5);
        coupon.setUsedCount(5);

        when(repository.findByCouponCodeAndDeletedAtIsNull(COUPON_CODE)).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> service.evaluateForCart(COUPON_CODE, null, List.of(item(BigDecimal.valueOf(100), 1))))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_COUPON));
    }

    @Test
    void evaluateForCartThrowsWhenCustomerReachedLimit() {
        Promotion promotion = promotion(DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(10));
        Coupon coupon = coupon(promotion);
        UUID customerId = UUID.randomUUID();
        coupon.setPerCustomerLimit(1);

        when(repository.findByCouponCodeAndDeletedAtIsNull(COUPON_CODE)).thenReturn(Optional.of(coupon));
        when(usageRepository.countByCouponIdAndCustomerId(coupon.getId(), customerId)).thenReturn(1L);

        assertThatThrownBy(() -> service.evaluateForCart(COUPON_CODE, customerId, List.of(item(BigDecimal.valueOf(100), 1))))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_COUPON));
    }

    @Test
    void updateStatusRejectsExpiredCouponTransition() {
        Promotion promotion = promotion(DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(10));
        Coupon coupon = coupon(promotion);
        coupon.setStatus(CouponStatus.EXPIRED);
        when(repository.findByIdAndDeletedAtIsNull(coupon.getId())).thenReturn(Optional.of(coupon));

        assertThatThrownBy(() -> service.updateStatus(coupon.getId(), CouponStatus.ACTIVE))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    private Coupon coupon(Promotion promotion) {
        Coupon coupon = new Coupon();
        coupon.setId(UUID.randomUUID());
        coupon.setPromotion(promotion);
        coupon.setCouponCode(COUPON_CODE);
        coupon.setStatus(CouponStatus.ACTIVE);
        coupon.setUsedCount(0);
        coupon.setStartsAt(OffsetDateTime.now().minusHours(1));
        coupon.setEndsAt(OffsetDateTime.now().plusHours(1));
        return coupon;
    }

    private Promotion promotion(DiscountType discountType, BigDecimal discountValue) {
        Promotion promotion = new Promotion();
        promotion.setId(UUID.randomUUID());
        promotion.setPromotionCode("PROMO-1");
        promotion.setName("Promo 1");
        promotion.setDiscountType(discountType);
        promotion.setDiscountValue(discountValue);
        promotion.setStartsAt(OffsetDateTime.now().minusHours(1));
        promotion.setEndsAt(OffsetDateTime.now().plusHours(1));
        promotion.setStatus(PromotionStatus.ACTIVE);
        return promotion;
    }

    private PromotionTarget target(Promotion promotion, PromotionTargetScope scope, UUID targetId) {
        PromotionTarget target = new PromotionTarget();
        target.setPromotion(promotion);
        target.setTargetScope(scope);
        target.setTargetId(targetId);
        return target;
    }

    private CartItem item(BigDecimal unitPrice, int quantity) {
        ProductCommercial product = new ProductCommercial();
        product.setId(UUID.randomUUID());
        product.setCategoryId(UUID.randomUUID());

        Sku sku = new Sku();
        sku.setId(UUID.randomUUID());
        sku.setProduct(product);

        CartItem item = new CartItem();
        item.setSku(sku);
        item.setUnitPrice(unitPrice);
        item.setQuantity(quantity);
        item.setLineTotal(unitPrice.multiply(BigDecimal.valueOf(quantity)));
        return item;
    }
}
