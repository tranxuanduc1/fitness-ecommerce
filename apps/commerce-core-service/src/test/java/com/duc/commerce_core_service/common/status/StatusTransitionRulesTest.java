package com.duc.commerce_core_service.common.status;

import com.duc.commerce_core_service.booking.enums.BookingStatus;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.customer.enums.CustomerStatus;
import com.duc.commerce_core_service.inventory.enums.StockReservationStatus;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import com.duc.commerce_core_service.lead.enums.LeadStatus;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatusTransitionRulesTest {

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    <T extends Enum<T>> void allowsConfiguredTransitions(T current, T target) {
        TransitionableStatus<T> status = transitionable(current);

        assertThat(status.canTransitionTo(target)).isTrue();
        status.ensureCanTransitionTo(target, "test entity");
    }

    @ParameterizedTest
    @MethodSource("invalidTransitions")
    <T extends Enum<T>> void rejectsInvalidTransitions(T current, T target) {
        TransitionableStatus<T> status = transitionable(current);

        assertThat(status.canTransitionTo(target)).isFalse();
        assertThatThrownBy(() -> status.ensureCanTransitionTo(target, "test entity"))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    @ParameterizedTest
    @MethodSource("terminalStates")
    <T extends Enum<T>> void terminalStatesRejectAllOutgoingTransitions(T current) {
        TransitionableStatus<T> status = transitionable(current);

        for (T target : current.getDeclaringClass().getEnumConstants()) {
            if (target == current) {
                continue;
            }
            assertThat(status.canTransitionTo(target)).isFalse();
        }
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> allowedTransitions() {
        return Stream.of(
                allow(CartStatus.ACTIVE, CartStatus.CHECKED_OUT),
                allow(CartStatus.ACTIVE, CartStatus.EXPIRED),
                allow(CheckoutSessionStatus.PREPARED, CheckoutSessionStatus.RESERVED),
                allow(CheckoutSessionStatus.PREPARED, CheckoutSessionStatus.COMPLETED),
                allow(CheckoutSessionStatus.PREPARED, CheckoutSessionStatus.CANCELLED),
                allow(CheckoutSessionStatus.PREPARED, CheckoutSessionStatus.EXPIRED),
                allow(CheckoutSessionStatus.RESERVED, CheckoutSessionStatus.COMPLETED),
                allow(CheckoutSessionStatus.RESERVED, CheckoutSessionStatus.CANCELLED),
                allow(CheckoutSessionStatus.RESERVED, CheckoutSessionStatus.EXPIRED),
                allow(StockReservationStatus.ACTIVE, StockReservationStatus.RELEASED),
                allow(StockReservationStatus.ACTIVE, StockReservationStatus.EXPIRED),
                allow(StockReservationStatus.ACTIVE, StockReservationStatus.COMPLETED),
                allow(BookingStatus.PENDING_CONFIRMATION, BookingStatus.CONFIRMED),
                allow(BookingStatus.PENDING_CONFIRMATION, BookingStatus.CANCELLED),
                allow(BookingStatus.CONFIRMED, BookingStatus.COMPLETED),
                allow(BookingStatus.CONFIRMED, BookingStatus.CANCELLED),
                allow(BookingStatus.CONFIRMED, BookingStatus.NO_SHOW),
                allow(LeadStatus.NEW, LeadStatus.ASSIGNED),
                allow(LeadStatus.NEW, LeadStatus.CONTACTED),
                allow(LeadStatus.NEW, LeadStatus.CLOSED),
                allow(LeadStatus.NEW, LeadStatus.CANCELLED),
                allow(LeadStatus.ASSIGNED, LeadStatus.CONTACTED),
                allow(LeadStatus.ASSIGNED, LeadStatus.QUALIFIED),
                allow(LeadStatus.ASSIGNED, LeadStatus.CLOSED),
                allow(LeadStatus.ASSIGNED, LeadStatus.CANCELLED),
                allow(LeadStatus.CONTACTED, LeadStatus.QUALIFIED),
                allow(LeadStatus.CONTACTED, LeadStatus.CLOSED),
                allow(LeadStatus.CONTACTED, LeadStatus.CANCELLED),
                allow(LeadStatus.QUALIFIED, LeadStatus.CLOSED),
                allow(LeadStatus.QUALIFIED, LeadStatus.CANCELLED),
                allow(CustomerStatus.ACTIVE, CustomerStatus.INACTIVE),
                allow(CustomerStatus.ACTIVE, CustomerStatus.BLOCKED),
                allow(CustomerStatus.INACTIVE, CustomerStatus.ACTIVE),
                allow(CustomerStatus.INACTIVE, CustomerStatus.BLOCKED),
                allow(CustomerStatus.BLOCKED, CustomerStatus.ACTIVE),
                allow(CustomerStatus.BLOCKED, CustomerStatus.INACTIVE),
                allow(PromotionStatus.ACTIVE, PromotionStatus.INACTIVE),
                allow(PromotionStatus.ACTIVE, PromotionStatus.EXPIRED),
                allow(PromotionStatus.INACTIVE, PromotionStatus.ACTIVE),
                allow(PromotionStatus.INACTIVE, PromotionStatus.EXPIRED),
                allow(CouponStatus.ACTIVE, CouponStatus.INACTIVE),
                allow(CouponStatus.ACTIVE, CouponStatus.EXPIRED),
                allow(CouponStatus.ACTIVE, CouponStatus.EXHAUSTED),
                allow(CouponStatus.INACTIVE, CouponStatus.ACTIVE),
                allow(CouponStatus.INACTIVE, CouponStatus.EXPIRED),
                allow(CouponStatus.EXHAUSTED, CouponStatus.ACTIVE),
                allow(CouponStatus.EXHAUSTED, CouponStatus.INACTIVE),
                allow(VirtualStockRuleStatus.ACTIVE, VirtualStockRuleStatus.INACTIVE),
                allow(VirtualStockRuleStatus.ACTIVE, VirtualStockRuleStatus.EXPIRED),
                allow(VirtualStockRuleStatus.INACTIVE, VirtualStockRuleStatus.ACTIVE),
                allow(VirtualStockRuleStatus.INACTIVE, VirtualStockRuleStatus.EXPIRED),
                allow(SkuStatus.ACTIVE, SkuStatus.INACTIVE),
                allow(SkuStatus.ACTIVE, SkuStatus.DISCONTINUED),
                allow(SkuStatus.ACTIVE, SkuStatus.DELETED),
                allow(SkuStatus.INACTIVE, SkuStatus.ACTIVE),
                allow(SkuStatus.INACTIVE, SkuStatus.DISCONTINUED),
                allow(SkuStatus.INACTIVE, SkuStatus.DELETED),
                allow(SkuStatus.DISCONTINUED, SkuStatus.ACTIVE),
                allow(SkuStatus.DISCONTINUED, SkuStatus.INACTIVE),
                allow(SkuStatus.DISCONTINUED, SkuStatus.DELETED),
                allow(ProductCommercialStatus.ACTIVE, ProductCommercialStatus.INACTIVE),
                allow(ProductCommercialStatus.ACTIVE, ProductCommercialStatus.DELETED),
                allow(ProductCommercialStatus.INACTIVE, ProductCommercialStatus.ACTIVE),
                allow(ProductCommercialStatus.INACTIVE, ProductCommercialStatus.DELETED),
                allow(AdminUserStatus.ACTIVE, AdminUserStatus.INACTIVE),
                allow(AdminUserStatus.ACTIVE, AdminUserStatus.LOCKED),
                allow(AdminUserStatus.INACTIVE, AdminUserStatus.ACTIVE),
                allow(AdminUserStatus.INACTIVE, AdminUserStatus.LOCKED),
                allow(AdminUserStatus.LOCKED, AdminUserStatus.ACTIVE),
                allow(AdminUserStatus.LOCKED, AdminUserStatus.INACTIVE)
        );
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> invalidTransitions() {
        return Stream.of(
                allow(CartStatus.CHECKED_OUT, CartStatus.EXPIRED),
                allow(CheckoutSessionStatus.CANCELLED, CheckoutSessionStatus.EXPIRED),
                allow(CheckoutSessionStatus.EXPIRED, CheckoutSessionStatus.CANCELLED),
                allow(StockReservationStatus.RELEASED, StockReservationStatus.COMPLETED),
                allow(BookingStatus.CANCELLED, BookingStatus.CONFIRMED),
                allow(LeadStatus.CLOSED, LeadStatus.CONTACTED),
                allow(LeadStatus.CANCELLED, LeadStatus.CONTACTED),
                allow(CustomerStatus.ACTIVE, CustomerStatus.ACTIVE),
                allow(PromotionStatus.EXPIRED, PromotionStatus.ACTIVE),
                allow(CouponStatus.EXPIRED, CouponStatus.ACTIVE),
                allow(VirtualStockRuleStatus.EXPIRED, VirtualStockRuleStatus.ACTIVE),
                allow(SkuStatus.DELETED, SkuStatus.ACTIVE),
                allow(ProductCommercialStatus.DELETED, ProductCommercialStatus.ACTIVE),
                allow(AdminUserStatus.LOCKED, AdminUserStatus.LOCKED)
        );
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> terminalStates() {
        return Stream.of(
                org.junit.jupiter.params.provider.Arguments.of(CartStatus.CHECKED_OUT),
                org.junit.jupiter.params.provider.Arguments.of(CartStatus.EXPIRED),
                org.junit.jupiter.params.provider.Arguments.of(CheckoutSessionStatus.COMPLETED),
                org.junit.jupiter.params.provider.Arguments.of(CheckoutSessionStatus.CANCELLED),
                org.junit.jupiter.params.provider.Arguments.of(CheckoutSessionStatus.EXPIRED),
                org.junit.jupiter.params.provider.Arguments.of(StockReservationStatus.RELEASED),
                org.junit.jupiter.params.provider.Arguments.of(StockReservationStatus.COMPLETED),
                org.junit.jupiter.params.provider.Arguments.of(StockReservationStatus.EXPIRED),
                org.junit.jupiter.params.provider.Arguments.of(BookingStatus.COMPLETED),
                org.junit.jupiter.params.provider.Arguments.of(BookingStatus.CANCELLED),
                org.junit.jupiter.params.provider.Arguments.of(BookingStatus.NO_SHOW),
                org.junit.jupiter.params.provider.Arguments.of(LeadStatus.CLOSED),
                org.junit.jupiter.params.provider.Arguments.of(LeadStatus.CANCELLED),
                org.junit.jupiter.params.provider.Arguments.of(PromotionStatus.EXPIRED),
                org.junit.jupiter.params.provider.Arguments.of(CouponStatus.EXPIRED),
                org.junit.jupiter.params.provider.Arguments.of(VirtualStockRuleStatus.EXPIRED),
                org.junit.jupiter.params.provider.Arguments.of(SkuStatus.DELETED),
                org.junit.jupiter.params.provider.Arguments.of(ProductCommercialStatus.DELETED)
        );
    }

    private static org.junit.jupiter.params.provider.Arguments allow(Enum<?> current, Enum<?> target) {
        return org.junit.jupiter.params.provider.Arguments.of(current, target);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Enum<T>> TransitionableStatus<T> transitionable(T current) {
        return (TransitionableStatus<T>) current;
    }
}
