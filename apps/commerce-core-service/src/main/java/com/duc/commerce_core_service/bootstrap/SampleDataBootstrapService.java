package com.duc.commerce_core_service.bootstrap;

import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.booking.enums.BookingStatus;
import com.duc.commerce_core_service.booking.repository.BookingRepository;
import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.entity.CartItem;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import com.duc.commerce_core_service.cart.repository.CartItemRepository;
import com.duc.commerce_core_service.cart.repository.CartRepository;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.entity.CheckoutSessionItem;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionItemRepository;
import com.duc.commerce_core_service.checkout.repository.CheckoutSessionRepository;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.entity.CustomerAddress;
import com.duc.commerce_core_service.customer.enums.CustomerStatus;
import com.duc.commerce_core_service.customer.repository.CustomerAddressRepository;
import com.duc.commerce_core_service.customer.repository.CustomerRepository;
import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import com.duc.commerce_core_service.inventory.entity.StockReservation;
import com.duc.commerce_core_service.inventory.entity.VirtualStockRule;
import com.duc.commerce_core_service.inventory.enums.InventorySource;
import com.duc.commerce_core_service.inventory.enums.StockReservationStatus;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import com.duc.commerce_core_service.inventory.repository.InventorySnapshotRepository;
import com.duc.commerce_core_service.inventory.repository.StockReservationRepository;
import com.duc.commerce_core_service.inventory.repository.VirtualStockRuleRepository;
import com.duc.commerce_core_service.lead.entity.Lead;
import com.duc.commerce_core_service.lead.enums.LeadStatus;
import com.duc.commerce_core_service.lead.repository.LeadRepository;
import com.duc.commerce_core_service.product.entity.Price;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.enums.ProductType;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import com.duc.commerce_core_service.product.repository.PriceRepository;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import com.duc.commerce_core_service.promotion.entity.Coupon;
import com.duc.commerce_core_service.promotion.entity.CouponUsage;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.entity.PromotionTarget;
import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import com.duc.commerce_core_service.promotion.enums.DiscountType;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import com.duc.commerce_core_service.promotion.repository.CouponRepository;
import com.duc.commerce_core_service.promotion.repository.CouponUsageRepository;
import com.duc.commerce_core_service.promotion.repository.PromotionRepository;
import com.duc.commerce_core_service.promotion.repository.PromotionTargetRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@Transactional
@ConditionalOnProperty(prefix = "app.bootstrap.sample-data", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SampleDataBootstrapService {

    private static final String CUSTOMER_PASSWORD = "Customer@123";
    private static final UUID CATEGORY_STRENGTH = categoryId("strength");
    private static final UUID CATEGORY_CARDIO = categoryId("cardio");
    private static final UUID CATEGORY_RECOVERY = categoryId("recovery");
    private static final UUID CATEGORY_ACCESSORIES = categoryId("accessories");

    private final ProductCommercialRepository productRepository;
    private final SkuRepository skuRepository;
    private final PriceRepository priceRepository;
    private final InventorySnapshotRepository inventorySnapshotRepository;
    private final VirtualStockRuleRepository virtualStockRuleRepository;
    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final PromotionRepository promotionRepository;
    private final CouponRepository couponRepository;
    private final PromotionTargetRepository promotionTargetRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CheckoutSessionRepository checkoutSessionRepository;
    private final CheckoutSessionItemRepository checkoutSessionItemRepository;
    private final StockReservationRepository stockReservationRepository;
    private final CouponUsageRepository couponUsageRepository;
    private final BookingRepository bookingRepository;
    private final LeadRepository leadRepository;
    private final PasswordEncoder passwordEncoder;

    public SampleDataBootstrapService(
            ProductCommercialRepository productRepository,
            SkuRepository skuRepository,
            PriceRepository priceRepository,
            InventorySnapshotRepository inventorySnapshotRepository,
            VirtualStockRuleRepository virtualStockRuleRepository,
            CustomerRepository customerRepository,
            CustomerAddressRepository customerAddressRepository,
            PromotionRepository promotionRepository,
            CouponRepository couponRepository,
            PromotionTargetRepository promotionTargetRepository,
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            CheckoutSessionRepository checkoutSessionRepository,
            CheckoutSessionItemRepository checkoutSessionItemRepository,
            StockReservationRepository stockReservationRepository,
            CouponUsageRepository couponUsageRepository,
            BookingRepository bookingRepository,
            LeadRepository leadRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.productRepository = productRepository;
        this.skuRepository = skuRepository;
        this.priceRepository = priceRepository;
        this.inventorySnapshotRepository = inventorySnapshotRepository;
        this.virtualStockRuleRepository = virtualStockRuleRepository;
        this.customerRepository = customerRepository;
        this.customerAddressRepository = customerAddressRepository;
        this.promotionRepository = promotionRepository;
        this.couponRepository = couponRepository;
        this.promotionTargetRepository = promotionTargetRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.checkoutSessionRepository = checkoutSessionRepository;
        this.checkoutSessionItemRepository = checkoutSessionItemRepository;
        this.stockReservationRepository = stockReservationRepository;
        this.couponUsageRepository = couponUsageRepository;
        this.bookingRepository = bookingRepository;
        this.leadRepository = leadRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public void bootstrap() {
        if (hasAnySampleData()) {
            log.info("Sample data bootstrap skipped because seed tables already contain data");
            return;
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        List<ProductCommercial> products = seedProducts();
        List<Sku> skus = seedSkusAndPrices(products, now);
        seedInventoryAndRules(skus, now);

        List<Customer> customers = seedCustomers();
        seedCustomerAddresses(customers);

        List<Promotion> promotions = seedPromotions(now);
        Map<String, Coupon> couponsByCode = seedCoupons(promotions, now);
        seedPromotionTargets(promotions, products, skus);

        List<Cart> carts = seedCarts(customers, skus);
        List<CheckoutSession> sessions = seedCheckoutSessions(carts, couponsByCode, now);
        seedCheckoutSessionItems(sessions, carts);
        seedStockReservations(sessions, carts, skus, now);
        seedCouponUsages(couponsByCode, customers, carts, sessions, now);

        seedBookings(customers, now);
        seedLeads(customers, products, now);

        log.info("Sample data bootstrap completed: {} products, {} customers", products.size(), customers.size());
    }

    private boolean hasAnySampleData() {
        return productRepository.count() > 0
                || skuRepository.count() > 0
                || priceRepository.count() > 0
                || inventorySnapshotRepository.count() > 0
                || virtualStockRuleRepository.count() > 0
                || customerRepository.count() > 0
                || customerAddressRepository.count() > 0
                || promotionRepository.count() > 0
                || couponRepository.count() > 0
                || promotionTargetRepository.count() > 0
                || cartRepository.count() > 0
                || cartItemRepository.count() > 0
                || checkoutSessionRepository.count() > 0
                || checkoutSessionItemRepository.count() > 0
                || stockReservationRepository.count() > 0
                || couponUsageRepository.count() > 0
                || bookingRepository.count() > 0
                || leadRepository.count() > 0;
    }

    private List<ProductCommercial> seedProducts() {
        List<ProductSeed> seeds = List.of(
                new ProductSeed("PRD-2026-001", "Adjustable Dumbbell Set", "CoreFit", CATEGORY_STRENGTH, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-002", "Cast Iron Kettlebell 12kg", "IronCore", CATEGORY_STRENGTH, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-003", "Resistance Band Set", "PulseLab", CATEGORY_ACCESSORIES, ProductType.BUNDLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-004", "Yoga Mat Pro Grip", "ZenMove", CATEGORY_RECOVERY, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-005", "Foldable Treadmill S1", "Apex", CATEGORY_CARDIO, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.D365, true),
                new ProductSeed("PRD-2026-006", "Indoor Bike AirFlow", "Apex", CATEGORY_CARDIO, ProductType.SIMPLE, ProductCommercialStatus.INACTIVE, ProductCommercialSource.D365, false),
                new ProductSeed("PRD-2026-007", "Compact Rowing Machine", "CoreFit", CATEGORY_CARDIO, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-008", "Foam Roller Recovery", "ZenMove", CATEGORY_RECOVERY, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-009", "Protein Shaker 750ml", "PulseLab", CATEGORY_ACCESSORIES, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-010", "Power Bench Adjustable", "IronCore", CATEGORY_STRENGTH, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.D365, true),
                new ProductSeed("PRD-2026-011", "Doorway Pull-up Bar", "CoreFit", CATEGORY_STRENGTH, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-012", "Speed Rope Pro", "PulseLab", CATEGORY_ACCESSORIES, ProductType.SIMPLE, ProductCommercialStatus.INACTIVE, ProductCommercialSource.MANUAL, false),
                new ProductSeed("PRD-2026-013", "Ankle Weights Pair", "ZenMove", CATEGORY_ACCESSORIES, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-014", "GripMax Gym Gloves", "Apex", CATEGORY_ACCESSORIES, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-015", "Pulse Massage Gun", "CoreFit", CATEGORY_RECOVERY, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.D365, true),
                new ProductSeed("PRD-2026-016", "Ab Wheel CoreRoll", "IronCore", CATEGORY_STRENGTH, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-017", "Balance Board Core", "ZenMove", CATEGORY_RECOVERY, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true),
                new ProductSeed("PRD-2026-018", "Battle Rope 9m", "CoreFit", CATEGORY_STRENGTH, ProductType.SIMPLE, ProductCommercialStatus.INACTIVE, ProductCommercialSource.MANUAL, false),
                new ProductSeed("PRD-2026-019", "Cycling Helmet Aero", "Apex", CATEGORY_CARDIO, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.D365, true),
                new ProductSeed("PRD-2026-020", "Smart Body Scale", "PulseLab", CATEGORY_ACCESSORIES, ProductType.SIMPLE, ProductCommercialStatus.ACTIVE, ProductCommercialSource.MANUAL, true)
        );

        List<ProductCommercial> products = new ArrayList<>();
        for (ProductSeed seed : seeds) {
            ProductCommercial product = new ProductCommercial();
            product.setProductCode(seed.productCode());
            product.setName(seed.name());
            product.setBrand(seed.brand());
            product.setCategoryId(seed.categoryId());
            product.setProductType(seed.productType());
            product.setStatus(seed.status());
            product.setSource(seed.source());
            product.setSellable(seed.sellable());
            product.setExternalProductId(seed.source() == ProductCommercialSource.D365 ? "D365-" + seed.productCode() : null);
            products.add(product);
        }

        return productRepository.saveAllAndFlush(products);
    }

    private List<Sku> seedSkusAndPrices(List<ProductCommercial> products, OffsetDateTime now) {
        List<Sku> skus = new ArrayList<>();

        for (int i = 0; i < products.size(); i++) {
            ProductCommercial product = products.get(i);
            int productIndex = i + 1;

            Sku standard = new Sku();
            standard.setProduct(product);
            standard.setSkuCode(String.format("SKU-%03d-A", productIndex));
            standard.setBarcode(String.format("893850%06d", productIndex * 2));
            standard.setName(product.getName() + " - Standard");
            standard.setColor(productIndex % 2 == 0 ? "Black" : "Grey");
            standard.setSize("One Size");
            standard.setStatus(SkuStatus.ACTIVE);
            standard.setSellable(true);
            skus.add(standard);

            Sku premium = new Sku();
            premium.setProduct(product);
            premium.setSkuCode(String.format("SKU-%03d-B", productIndex));
            premium.setBarcode(String.format("893851%06d", productIndex * 2 + 1));
            premium.setName(product.getName() + " - Premium");
            premium.setColor(productIndex % 3 == 0 ? "Red" : "Blue");
            premium.setSize(product.getProductType() == ProductType.SIMPLE ? "L" : "XL");
            premium.setStatus(product.getStatus() == ProductCommercialStatus.INACTIVE ? SkuStatus.INACTIVE : SkuStatus.ACTIVE);
            premium.setSellable(product.getStatus() != ProductCommercialStatus.INACTIVE);
            skus.add(premium);
        }

        List<Sku> savedSkus = skuRepository.saveAllAndFlush(skus);

        List<Price> prices = new ArrayList<>();
        for (int i = 0; i < savedSkus.size(); i++) {
            Sku sku = savedSkus.get(i);
            int skuIndex = i + 1;
            BigDecimal basePrice = BigDecimal.valueOf(250_000L + (skuIndex * 25_000L));
            BigDecimal salePrice = skuIndex % 3 == 0 ? basePrice.subtract(BigDecimal.valueOf(15_000L)) : null;

            Price price = new Price();
            price.setSku(sku);
            price.setCurrency(CurrencyCode.VND);
            price.setBasePrice(basePrice);
            price.setSalePrice(salePrice);
            price.setEffectiveFrom(now.minusDays(30));
            price.setEffectiveTo(null);
            price.setSource(skuIndex % 2 == 0 ? PriceSource.D365 : PriceSource.MANUAL);
            price.setSyncedAt(now.minusHours(skuIndex));
            prices.add(price);
        }

        priceRepository.saveAllAndFlush(prices);
        return savedSkus;
    }

    private void seedInventoryAndRules(List<Sku> skus, OffsetDateTime now) {
        List<InventorySnapshot> snapshots = new ArrayList<>();
        List<VirtualStockRule> rules = new ArrayList<>();

        for (int i = 0; i < skus.size(); i++) {
            Sku sku = skus.get(i);
            int stock = 60 + (i * 3);
            int reserved = i % 4;
            int safety = 5 + (i % 3);
            int available = stock - reserved - safety;

            InventorySnapshot snapshot = new InventorySnapshot();
            snapshot.setSku(sku);
            snapshot.setWarehouseCode(i % 2 == 0 ? "HN-WH" : "HCM-WH");
            snapshot.setD365Stock(stock);
            snapshot.setReservedStock(reserved);
            snapshot.setSafetyStock(safety);
            snapshot.setAvailableStock(available);
            snapshot.setSource(i % 2 == 0 ? InventorySource.D365 : InventorySource.SYSTEM);
            snapshot.setSyncedAt(now.minusDays(i % 5).minusHours(i));
            snapshots.add(snapshot);

            VirtualStockRule rule = new VirtualStockRule();
            rule.setSku(sku);
            rule.setRuleName("Default protection for " + sku.getSkuCode());
            rule.setSafetyStock(safety);
            rule.setCampaignReservedStock(i % 5);
            rule.setMaxSellableStock(available);
            rule.setStartsAt(now.minusDays(15));
            rule.setEndsAt(now.plusDays(90));
            rule.setStatus(i % 6 == 0 ? VirtualStockRuleStatus.INACTIVE : VirtualStockRuleStatus.ACTIVE);
            rules.add(rule);
        }

        inventorySnapshotRepository.saveAllAndFlush(snapshots);
        virtualStockRuleRepository.saveAllAndFlush(rules);
    }

    private List<Customer> seedCustomers() {
        List<CustomerSeed> seeds = List.of(
                new CustomerSeed("+84910000001", "tran.minh.anh@example.com", "Trần Minh Anh", CustomerStatus.ACTIVE),
                new CustomerSeed("+84910000002", "le.hoang.nam@example.com", "Lê Hoàng Nam", CustomerStatus.ACTIVE),
                new CustomerSeed("+84910000003", "pham.thu.hang@example.com", "Phạm Thu Hằng", CustomerStatus.ACTIVE),
                new CustomerSeed("+84910000004", "nguyen.quoc.dat@example.com", "Nguyễn Quốc Đạt", CustomerStatus.INACTIVE),
                new CustomerSeed("+84910000005", "vo.thanh.tam@example.com", "Võ Thanh Tâm", CustomerStatus.ACTIVE),
                new CustomerSeed("+84910000006", "doan.kim.ngan@example.com", "Đoàn Kim Ngân", CustomerStatus.ACTIVE),
                new CustomerSeed("+84910000007", "dao.duy.khanh@example.com", "Đào Duy Khánh", CustomerStatus.BLOCKED),
                new CustomerSeed("+84910000008", "hoang.thi.my@example.com", "Hoàng Thị My", CustomerStatus.ACTIVE),
                new CustomerSeed("+84910000009", "phan.tuan.kiet@example.com", "Phan Tuấn Kiệt", CustomerStatus.ACTIVE),
                new CustomerSeed("+84910000010", "bui.ngoc.lan@example.com", "Bùi Ngọc Lan", CustomerStatus.ACTIVE)
        );

        List<Customer> customers = new ArrayList<>();
        for (CustomerSeed seed : seeds) {
            Customer customer = new Customer();
            customer.setPhone(seed.phone());
            customer.setEmail(seed.email());
            customer.setFullName(seed.fullName());
            customer.setPasswordHash(passwordEncoder.encode(CUSTOMER_PASSWORD));
            customer.setStatus(seed.status());
            customers.add(customer);
        }

        return customerRepository.saveAllAndFlush(customers);
    }

    private void seedCustomerAddresses(List<Customer> customers) {
        List<CustomerAddress> addresses = new ArrayList<>();
        for (int i = 0; i < customers.size(); i++) {
            Customer customer = customers.get(i);

            CustomerAddress primary = new CustomerAddress();
            primary.setCustomer(customer);
            primary.setReceiverName(customer.getFullName());
            primary.setReceiverPhone(customer.getPhone());
            primary.setProvince(i % 2 == 0 ? "Ha Noi" : "Ho Chi Minh");
            primary.setDistrict(i % 2 == 0 ? "Cau Giay" : "Thu Duc");
            primary.setWard(i % 3 == 0 ? "Ward " + (i + 1) : "Ward " + (i + 2));
            primary.setAddressLine((i + 10) + " Nguyen Trai, Apartment " + (100 + i));
            primary.setDefaultAddress(true);
            addresses.add(primary);

            if (i < 3) {
                CustomerAddress secondary = new CustomerAddress();
                secondary.setCustomer(customer);
                secondary.setReceiverName(customer.getFullName());
                secondary.setReceiverPhone(customer.getPhone());
                secondary.setProvince("Da Nang");
                secondary.setDistrict("Hai Chau");
                secondary.setWard("Ward " + (20 + i));
                secondary.setAddressLine("Secondary address " + (i + 1));
                secondary.setDefaultAddress(false);
                addresses.add(secondary);
            }
        }

        customerAddressRepository.saveAllAndFlush(addresses);
    }

    private List<Promotion> seedPromotions(OffsetDateTime now) {
        List<PromotionSeed> seeds = List.of(
                new PromotionSeed("PROMO-SUMMER-2026", "Summer Strength Boost", "15% off strength training essentials", DiscountType.PERCENTAGE, BigDecimal.valueOf(15), BigDecimal.valueOf(1_500_000L), BigDecimal.valueOf(500_000L), now.minusDays(10), now.plusDays(20), PromotionStatus.ACTIVE),
                new PromotionSeed("PROMO-CARDIO-100K", "Cardio Starter Deal", "Fixed discount for cardio equipment", DiscountType.FIXED_AMOUNT, BigDecimal.valueOf(100_000L), BigDecimal.valueOf(300_000L), BigDecimal.valueOf(250_000L), now.minusDays(5), now.plusDays(15), PromotionStatus.ACTIVE),
                new PromotionSeed("PROMO-ARCHIVE-2025", "Archive Clearance", "Expired promo kept for history", DiscountType.PERCENTAGE, BigDecimal.valueOf(20), BigDecimal.valueOf(2_000_000L), BigDecimal.valueOf(750_000L), now.minusDays(90), now.minusDays(1), PromotionStatus.EXPIRED)
        );

        List<Promotion> promotions = new ArrayList<>();
        for (PromotionSeed seed : seeds) {
            Promotion promotion = new Promotion();
            promotion.setPromotionCode(seed.promotionCode());
            promotion.setName(seed.name());
            promotion.setDescription(seed.description());
            promotion.setDiscountType(seed.discountType());
            promotion.setDiscountValue(seed.discountValue());
            promotion.setMaxDiscountAmount(seed.maxDiscountAmount());
            promotion.setMinOrderAmount(seed.minOrderAmount());
            promotion.setStartsAt(seed.startsAt());
            promotion.setEndsAt(seed.endsAt());
            promotion.setStatus(seed.status());
            promotions.add(promotion);
        }

        return promotionRepository.saveAllAndFlush(promotions);
    }

    private Map<String, Coupon> seedCoupons(List<Promotion> promotions, OffsetDateTime now) {
        Map<String, Coupon> couponsByCode = new LinkedHashMap<>();
        List<Coupon> coupons = new ArrayList<>();

        coupons.add(createCoupon(promotions.get(0), "SUMMER15", 100, 1, now.minusDays(10), now.plusDays(20), CouponStatus.ACTIVE));
        coupons.add(createCoupon(promotions.get(1), "CARDIO100K", 50, 2, now.minusDays(5), now.plusDays(15), CouponStatus.ACTIVE));
        coupons.add(createCoupon(promotions.get(2), "ARCHIVE20", 10, 1, now.minusDays(90), now.minusDays(1), CouponStatus.EXPIRED));

        List<Coupon> savedCoupons = couponRepository.saveAllAndFlush(coupons);
        for (Coupon coupon : savedCoupons) {
            couponsByCode.put(coupon.getCouponCode(), coupon);
        }

        return couponsByCode;
    }

    private Coupon createCoupon(Promotion promotion, String code, Integer totalQuota, Integer perCustomerLimit, OffsetDateTime startsAt, OffsetDateTime endsAt, CouponStatus status) {
        Coupon coupon = new Coupon();
        coupon.setPromotion(promotion);
        coupon.setCouponCode(code);
        coupon.setTotalQuota(totalQuota);
        coupon.setUsedCount(0);
        coupon.setPerCustomerLimit(perCustomerLimit);
        coupon.setStartsAt(startsAt);
        coupon.setEndsAt(endsAt);
        coupon.setStatus(status);
        return coupon;
    }

    private void seedPromotionTargets(List<Promotion> promotions, List<ProductCommercial> products, List<Sku> skus) {
        List<PromotionTarget> targets = new ArrayList<>();

        PromotionTarget categoryTarget = new PromotionTarget();
        categoryTarget.setPromotion(promotions.get(0));
        categoryTarget.setTargetScope(PromotionTargetScope.CATEGORY);
        categoryTarget.setTargetId(CATEGORY_STRENGTH);
        targets.add(categoryTarget);

        PromotionTarget productTarget = new PromotionTarget();
        productTarget.setPromotion(promotions.get(1));
        productTarget.setTargetScope(PromotionTargetScope.PRODUCT);
        productTarget.setTargetId(products.get(4).getId());
        targets.add(productTarget);

        PromotionTarget skuTarget = new PromotionTarget();
        skuTarget.setPromotion(promotions.get(2));
        skuTarget.setTargetScope(PromotionTargetScope.SKU);
        skuTarget.setTargetId(skus.get(0).getId());
        targets.add(skuTarget);

        promotionTargetRepository.saveAllAndFlush(targets);
    }

    private List<Cart> seedCarts(List<Customer> customers, List<Sku> skus) {
        List<Cart> carts = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Customer customer = customers.get(i);
            Cart cart = new Cart();
            cart.setCustomer(customer);
            cart.setStatus(CartStatus.ACTIVE);
            cart.setCouponCode(i == 0 ? "SUMMER15" : i == 1 ? "CARDIO100K" : null);
            cart.setSubtotalAmount(BigDecimal.ZERO);
            cart.setItemDiscountAmount(BigDecimal.ZERO);
            cart.setCartDiscountAmount(BigDecimal.ZERO);
            cart.setTotalDiscountAmount(BigDecimal.ZERO);
            cart.setTotalAmount(BigDecimal.ZERO);
            carts.add(cart);
        }

        List<Cart> savedCarts = cartRepository.saveAllAndFlush(carts);
        List<CartItem> items = new ArrayList<>();

        for (int i = 0; i < savedCarts.size(); i++) {
            Cart cart = savedCarts.get(i);
            Sku firstSku = skus.get(i * 2);
            Sku secondSku = skus.get(i * 2 + 1);

            BigDecimal firstUnitPrice = effectivePriceForSkuIndex(i * 2 + 1);
            BigDecimal secondUnitPrice = effectivePriceForSkuIndex(i * 2 + 2);

            CartItem first = new CartItem();
            first.setCart(cart);
            first.setSku(firstSku);
            first.setQuantity(1 + (i % 2));
            first.setUnitPrice(firstUnitPrice);
            first.setLineTotal(firstUnitPrice.multiply(BigDecimal.valueOf(first.getQuantity())));
            items.add(first);

            CartItem second = new CartItem();
            second.setCart(cart);
            second.setSku(secondSku);
            second.setQuantity(2);
            second.setUnitPrice(secondUnitPrice);
            second.setLineTotal(secondUnitPrice.multiply(BigDecimal.valueOf(second.getQuantity())));
            items.add(second);

            BigDecimal subtotal = first.getLineTotal().add(second.getLineTotal());
            BigDecimal discount = i == 0 ? BigDecimal.valueOf(50_000L) : i == 1 ? BigDecimal.valueOf(100_000L) : BigDecimal.ZERO;
            cart.setSubtotalAmount(subtotal);
            cart.setItemDiscountAmount(BigDecimal.ZERO);
            cart.setCartDiscountAmount(discount);
            cart.setTotalDiscountAmount(discount);
            cart.setTotalAmount(subtotal.subtract(discount));
        }

        cartRepository.saveAllAndFlush(savedCarts);
        cartItemRepository.saveAllAndFlush(items);
        return savedCarts;
    }

    private List<CheckoutSession> seedCheckoutSessions(List<Cart> carts, Map<String, Coupon> couponsByCode, OffsetDateTime now) {
        List<CheckoutSession> sessions = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Cart cart = carts.get(i);
            CheckoutSession session = new CheckoutSession();
            session.setCart(cart);
            session.setCustomer(cart.getCustomer());
            session.setSessionCode(String.format("CHK-2026-%03d", i + 1));
            session.setStatus(i == 0 ? CheckoutSessionStatus.PREPARED : i == 1 ? CheckoutSessionStatus.RESERVED : CheckoutSessionStatus.COMPLETED);
            BigDecimal subtotal = cart.getSubtotalAmount();
            BigDecimal discount = cart.getCartDiscountAmount();
            BigDecimal shipping = BigDecimal.valueOf(i == 2 ? 0L : 30_000L);
            BigDecimal install = i == 1 ? BigDecimal.valueOf(20_000L) : BigDecimal.ZERO;
            session.setSubtotalAmount(subtotal);
            session.setDiscountAmount(discount);
            session.setShippingFee(shipping);
            session.setInstallFee(install);
            session.setTotalAmount(subtotal.subtract(discount).add(shipping).add(install));
            session.setCouponCode(cart.getCouponCode());
            session.setReservedUntil(now.plusDays(1 + i));
            session.setExpiresAt(now.plusDays(7 + i));
            sessions.add(session);
        }

        return checkoutSessionRepository.saveAllAndFlush(sessions);
    }

    private void seedCheckoutSessionItems(List<CheckoutSession> sessions, List<Cart> carts) {
        List<CheckoutSessionItem> items = new ArrayList<>();
        for (int i = 0; i < sessions.size(); i++) {
            CheckoutSession session = sessions.get(i);
            Cart cart = carts.get(i);
            List<CartItem> cartItems = cartItemRepository.findAll().stream()
                    .filter(item -> item.getCart().getId().equals(cart.getId()))
                    .toList();

            for (CartItem cartItem : cartItems) {
                CheckoutSessionItem checkoutItem = new CheckoutSessionItem();
                checkoutItem.setCheckoutSession(session);
                checkoutItem.setSku(cartItem.getSku());
                checkoutItem.setQuantity(cartItem.getQuantity());
                checkoutItem.setUnitPrice(cartItem.getUnitPrice());
                checkoutItem.setLineTotal(cartItem.getLineTotal());
                items.add(checkoutItem);
            }
        }

        checkoutSessionItemRepository.saveAllAndFlush(items);
    }

    private void seedStockReservations(List<CheckoutSession> sessions, List<Cart> carts, List<Sku> skus, OffsetDateTime now) {
        List<StockReservation> reservations = new ArrayList<>();
        for (int i = 0; i < sessions.size(); i++) {
            CheckoutSession session = sessions.get(i);
            Cart cart = carts.get(i);
            Sku sku = skus.get(i * 2);

            StockReservation reservation = new StockReservation();
            reservation.setCheckoutSession(session);
            reservation.setCart(cart);
            reservation.setSku(sku);
            reservation.setQuantity(1 + i);
            reservation.setStatus(StockReservationStatus.ACTIVE);
            reservation.setReservedUntil(now.plusHours(12 + (i * 3L)));
            reservations.add(reservation);
        }

        stockReservationRepository.saveAllAndFlush(reservations);
    }

    private void seedCouponUsages(Map<String, Coupon> couponsByCode, List<Customer> customers, List<Cart> carts, List<CheckoutSession> sessions, OffsetDateTime now) {
        List<CouponUsage> usages = new ArrayList<>();

        usages.add(createCouponUsage(couponsByCode.get("SUMMER15"), customers.get(0), carts.get(0), sessions.get(0), BigDecimal.valueOf(50_000L), now.minusDays(1)));
        usages.add(createCouponUsage(couponsByCode.get("CARDIO100K"), customers.get(1), carts.get(1), sessions.get(1), BigDecimal.valueOf(100_000L), now.minusHours(12)));

        couponUsageRepository.saveAllAndFlush(usages);
    }

    private CouponUsage createCouponUsage(Coupon coupon, Customer customer, Cart cart, CheckoutSession session, BigDecimal amount, OffsetDateTime usedAt) {
        CouponUsage usage = new CouponUsage();
        usage.setCoupon(coupon);
        usage.setCustomerId(customer.getId());
        usage.setCartId(cart.getId());
        usage.setCheckoutSessionId(session.getId());
        usage.setUsedAmount(amount);
        usage.setUsedAt(usedAt);
        return usage;
    }

    private void seedBookings(List<Customer> customers, OffsetDateTime now) {
        List<Booking> bookings = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Customer customer = customers.get(i);
            Booking booking = new Booking();
            booking.setCustomer(customer);
            booking.setFullName(customer.getFullName());
            booking.setPhone(customer.getPhone());
            booking.setEmail(customer.getEmail());
            booking.setShowroomCode(i % 2 == 0 ? "HN-01" : "HCM-01");
            booking.setPreferredTime(now.plusDays(2 + i).withHour(10 + (i % 3)).withMinute(30));
            booking.setNote("Sample booking " + (i + 1));
            booking.setStatus(i % 3 == 0 ? BookingStatus.PENDING_CONFIRMATION : i % 3 == 1 ? BookingStatus.CONFIRMED : BookingStatus.COMPLETED);
            booking.setUtmSource("facebook");
            booking.setUtmMedium("cpc");
            booking.setUtmCampaign("sample-booking-" + (i + 1));
            bookings.add(booking);
        }

        bookingRepository.saveAllAndFlush(bookings);
    }

    private void seedLeads(List<Customer> customers, List<ProductCommercial> products, OffsetDateTime now) {
        List<Lead> leads = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Customer customer = customers.get(i % customers.size());
            ProductCommercial product = products.get(i % products.size());
            Lead lead = new Lead();
            lead.setCustomer(customer);
            lead.setFullName(customer.getFullName());
            lead.setPhone(customer.getPhone());
            lead.setEmail(customer.getEmail());
            lead.setProductCode(product.getProductCode());
            lead.setMessage("Interested in " + product.getName() + " and would like a consultation.");
            lead.setStatus(i % 4 == 0 ? LeadStatus.NEW : i % 4 == 1 ? LeadStatus.ASSIGNED : i % 4 == 2 ? LeadStatus.CONTACTED : LeadStatus.QUALIFIED);
            lead.setAssignedSalesCode(i % 2 == 0 ? "SALES-01" : "SALES-02");
            lead.setUtmSource("google");
            lead.setUtmMedium("organic");
            lead.setUtmCampaign("sample-lead-" + (i + 1));
            leads.add(lead);
        }

        leadRepository.saveAllAndFlush(leads);
    }

    private BigDecimal effectivePriceForSkuIndex(int skuIndex) {
        BigDecimal basePrice = BigDecimal.valueOf(250_000L + (skuIndex * 25_000L));
        return skuIndex % 3 == 0 ? basePrice.subtract(BigDecimal.valueOf(15_000L)) : basePrice;
    }

    private static UUID categoryId(String key) {
        return UUID.nameUUIDFromBytes(("sample-category:" + key).getBytes(StandardCharsets.UTF_8));
    }

    private record ProductSeed(
            String productCode,
            String name,
            String brand,
            UUID categoryId,
            ProductType productType,
            ProductCommercialStatus status,
            ProductCommercialSource source,
            boolean sellable
    ) {
    }

    private record CustomerSeed(
            String phone,
            String email,
            String fullName,
            CustomerStatus status
    ) {
    }

    private record PromotionSeed(
            String promotionCode,
            String name,
            String description,
            DiscountType discountType,
            BigDecimal discountValue,
            BigDecimal maxDiscountAmount,
            BigDecimal minOrderAmount,
            OffsetDateTime startsAt,
            OffsetDateTime endsAt,
            PromotionStatus status
    ) {
    }
}
