package com.duc.commerce_core_service.bootstrap;

import com.duc.commerce_core_service.booking.repository.BookingRepository;
import com.duc.commerce_core_service.cart.repository.CartItemRepository;
import com.duc.commerce_core_service.cart.repository.CartRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionItemRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionRepository;
import com.duc.commerce_core_service.customer.repository.CustomerAddressRepository;
import com.duc.commerce_core_service.customer.repository.CustomerRepository;
import com.duc.commerce_core_service.inventory.repository.InventorySnapshotRepository;
import com.duc.commerce_core_service.inventory.repository.StockReservationRepository;
import com.duc.commerce_core_service.inventory.repository.VirtualStockRuleRepository;
import com.duc.commerce_core_service.lead.repository.LeadRepository;
import com.duc.commerce_core_service.product.repository.PriceRepository;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import com.duc.commerce_core_service.promotion.repository.CouponRepository;
import com.duc.commerce_core_service.promotion.repository.CouponUsageRepository;
import com.duc.commerce_core_service.promotion.repository.PromotionRepository;
import com.duc.commerce_core_service.promotion.repository.PromotionTargetRepository;
import com.duc.commerce_core_service.support.PostgresContainerTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.bootstrap.sample-data.enabled=true")
class SampleDataBootstrapIT extends PostgresContainerTest {

    @Autowired private SampleDataBootstrapService bootstrapService;
    @Autowired private ProductCommercialRepository productRepository;
    @Autowired private SkuRepository skuRepository;
    @Autowired private PriceRepository priceRepository;
    @Autowired private InventorySnapshotRepository inventorySnapshotRepository;
    @Autowired private VirtualStockRuleRepository virtualStockRuleRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private CustomerAddressRepository customerAddressRepository;
    @Autowired private PromotionRepository promotionRepository;
    @Autowired private CouponRepository couponRepository;
    @Autowired private PromotionTargetRepository promotionTargetRepository;
    @Autowired private CartRepository cartRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private CheckoutSessionRepository checkoutSessionRepository;
    @Autowired private CheckoutSessionItemRepository checkoutSessionItemRepository;
    @Autowired private StockReservationRepository stockReservationRepository;
    @Autowired private CouponUsageRepository couponUsageRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private LeadRepository leadRepository;

    @Test
    void bootstrapsSampleDataOnce() {
        Counts before = snapshot();

        assertThat(before.products()).isEqualTo(20);
        assertThat(before.customers()).isEqualTo(10);
        assertThat(before.skus()).isEqualTo(40);
        assertThat(before.prices()).isEqualTo(40);
        assertThat(before.inventorySnapshots()).isEqualTo(40);
        assertThat(before.virtualStockRules()).isEqualTo(40);
        assertThat(before.addresses()).isEqualTo(13);
        assertThat(before.promotions()).isEqualTo(3);
        assertThat(before.coupons()).isEqualTo(3);
        assertThat(before.promotionTargets()).isEqualTo(3);
        assertThat(before.carts()).isEqualTo(5);
        assertThat(before.cartItems()).isEqualTo(10);
        assertThat(before.checkoutSessions()).isEqualTo(3);
        assertThat(before.checkoutSessionItems()).isEqualTo(6);
        assertThat(before.stockReservations()).isEqualTo(3);
        assertThat(before.couponUsages()).isEqualTo(2);
        assertThat(before.bookings()).isEqualTo(6);
        assertThat(before.leads()).isEqualTo(8);

        bootstrapService.bootstrap();

        Counts after = snapshot();
        assertThat(after).isEqualTo(before);
    }

    private Counts snapshot() {
        return new Counts(
                productRepository.count(),
                skuRepository.count(),
                priceRepository.count(),
                inventorySnapshotRepository.count(),
                virtualStockRuleRepository.count(),
                customerRepository.count(),
                customerAddressRepository.count(),
                promotionRepository.count(),
                couponRepository.count(),
                promotionTargetRepository.count(),
                cartRepository.count(),
                cartItemRepository.count(),
                checkoutSessionRepository.count(),
                checkoutSessionItemRepository.count(),
                stockReservationRepository.count(),
                couponUsageRepository.count(),
                bookingRepository.count(),
                leadRepository.count()
        );
    }

    private record Counts(
            long products,
            long skus,
            long prices,
            long inventorySnapshots,
            long virtualStockRules,
            long customers,
            long addresses,
            long promotions,
            long coupons,
            long promotionTargets,
            long carts,
            long cartItems,
            long checkoutSessions,
            long checkoutSessionItems,
            long stockReservations,
            long couponUsages,
            long bookings,
            long leads
    ) {
    }
}
