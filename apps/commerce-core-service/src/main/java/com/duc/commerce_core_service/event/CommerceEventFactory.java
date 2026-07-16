package com.duc.commerce_core_service.event;

import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionAddressResponse;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import com.duc.commerce_core_service.lead.entity.Lead;
import com.duc.commerce_core_service.product.entity.Price;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Component
public class CommerceEventFactory {

    private static final String SOURCE = "commerce-core-service";
    private final Clock clock;

    public CommerceEventFactory(Clock clock) {
        this.clock = clock;
    }

    public DomainEvent productCreated(ProductCommercial product, Sku sku) {
        return event("product.created", aggregateKey(product, sku),
                "product_created_" + aggregateKey(product, sku), productData(product, sku, null));
    }

    public DomainEvent productUpdated(ProductCommercial product) {
        return productUpdated(product, null, List.of());
    }

    public DomainEvent productUpdated(ProductCommercial product, Sku sku, List<String> changedFields) {
        return event("product.updated", aggregateKey(product, sku),
                "product_updated_" + aggregateKey(product, sku) + "_" + now(),
                productData(product, sku, changedFields));
    }

    public DomainEvent productDeleted(ProductCommercial product, Sku sku, OffsetDateTime deletedAt) {
        return event("product.deleted", aggregateKey(product, sku),
                "product_deleted_" + aggregateKey(product, sku),
                new ProductDeletedData(product.getId(), sku == null ? null : sku.getId(),
                        sku == null ? null : sku.getSkuCode(), deletedAt));
    }

    public DomainEvent priceUpdated(Price price) {
        Sku sku = price.getSku();
        return event("price.updated", sku.getSkuCode(),
                "price_updated_" + sku.getSkuCode() + "_" + price.getEffectiveFrom(),
                new PriceUpdatedData(sku.getId(), sku.getSkuCode(), price.getBasePrice(), price.getBasePrice(),
                        price.getSalePrice(), price.getCurrency().name(), price.getEffectiveFrom(),
                        price.getEffectiveTo(), sku.getStatus().name()));
    }

    public DomainEvent inventoryUpdated(InventorySnapshot snapshot) {
        Sku sku = snapshot.getSku();
        boolean inStock = snapshot.getAvailableStock() > 0;
        return event("inventory.updated", sku.getSkuCode(),
                "inventory_updated_" + sku.getSkuCode() + "_" + snapshot.getWarehouseCode() + "_" + snapshot.getSyncedAt(),
                new InventoryUpdatedData(sku.getId(), sku.getSkuCode(), snapshot.getWarehouseCode(),
                        snapshot.getTotalStock(), snapshot.getSafetyStock(), snapshot.getReservedStock(),
                        snapshot.getAvailableStock(), inStock, inStock ? "IN_STOCK" : "OUT_OF_STOCK",
                        snapshot.getSyncedAt()));
    }

    public DomainEvent promotionUpdated(
            Promotion promotion, List<String> affectedSkus, List<String> changedFields) {
        if (affectedSkus == null) {
            return event("promotion.updated", promotion.getId().toString(),
                    "promotion_updated_" + promotion.getId() + "_" + now(),
                    new PromotionSummaryData(promotion.getId(), promotion.getStatus().name(), changedFields));
        }
        return event("promotion.updated", promotion.getId().toString(),
                "promotion_updated_" + promotion.getId() + "_" + now(),
                new PromotionUpdatedData(promotion.getId(), promotion.getName(), promotion.getDiscountType().name(),
                        promotion.getStatus().name(), promotion.getStartsAt(), promotion.getEndsAt(),
                        affectedSkus, changedFields));
    }

    public DomainEvent checkoutPrepared(CheckoutSession session, int itemCount) {
        return event("checkout.prepared", session.getId().toString(),
                "checkout_prepared_" + session.getId(),
                new CheckoutPreparedData(session.getId(), session.getCart().getId(),
                        session.getCustomer() == null ? null : session.getCustomer().getId(), itemCount,
                        session.getSubtotalAmount(), session.getDiscountAmount(), session.getShippingFee(),
                        session.getInstallFee(), session.getTotalAmount(), "VND", shippingAddress(session), session.getExpiresAt()));
    }

    public DomainEvent leadCreated(Lead lead) {
        return event("lead.created", lead.getId().toString(), "lead_created_" + lead.getId(),
                new LeadCreatedData(lead.getId(), lead.getFullName(), lead.getPhone(), lead.getEmail(),
                        lead.getProductCode(), "website",
                        new UtmData(lead.getUtmSource(), lead.getUtmMedium(), lead.getUtmCampaign())));
    }

    public DomainEvent bookingCreated(Booking booking) {
        OffsetDateTime preferredTime = booking.getPreferredTime();
        return event("booking.created", booking.getId().toString(), "booking_created_" + booking.getId(),
                new BookingCreatedData(booking.getId(), booking.getFullName(), booking.getPhone(), booking.getEmail(),
                        booking.getShowroomCode(), preferredTime == null ? null : preferredTime.toLocalDate(),
                        preferredTime == null ? null : preferredTime.toLocalTime(), booking.getStatus().name()));
    }

    private ProductData productData(ProductCommercial product, Sku sku, List<String> changedFields) {
        return new ProductData(product.getId(), product.getProductCode(), sku == null ? null : sku.getId(),
                sku == null ? null : sku.getSkuCode(), product.getBrand(), product.getCategoryId(),
                sku == null ? product.getStatus().name() : sku.getStatus().name(),
                Boolean.TRUE.equals(product.getSellable()) && (sku == null || Boolean.TRUE.equals(sku.getSellable())),
                changedFields);
    }

    private String aggregateKey(ProductCommercial product, Sku sku) {
        return sku == null ? product.getProductCode() : sku.getSkuCode();
    }

    private DomainEvent event(String type, String correlationId, String idempotencyKey, Object data) {
        return new DomainEvent("evt_" + UUID.randomUUID(), type, 1, SOURCE, now(), null,
                correlationId, idempotencyKey, data);
    }

    private CheckoutSessionAddressResponse shippingAddress(CheckoutSession session) {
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

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    public record ProductData(UUID productId, String productCode, UUID skuId, String sku, String brand,
                              UUID categoryId, String status, boolean sellable, List<String> changedFields) {}
    public record ProductDeletedData(UUID productId, UUID skuId, String sku, OffsetDateTime deletedAt) {}
    public record PriceUpdatedData(UUID skuId, String sku, BigDecimal basePrice, BigDecimal webPrice,
                                   BigDecimal salePrice, String currency, OffsetDateTime validFrom,
                                   OffsetDateTime validTo, String status) {}
    public record InventoryUpdatedData(UUID skuId, String sku, String warehouseCode, Integer totalStock,
                                       Integer safetyStock, Integer reservedStock, Integer availableStock,
                                       boolean isInStock, String stockStatus, OffsetDateTime syncedAt) {}
    public record PromotionUpdatedData(UUID promotionId, String name, String promotionType, String status,
                                       OffsetDateTime startAt, OffsetDateTime endAt, List<String> affectedSkus,
                                       List<String> changedFields) {}
    public record PromotionSummaryData(UUID promotionId, String status, List<String> changedFields) {}
    public record CheckoutPreparedData(UUID checkoutSessionId, UUID cartId, UUID customerId, int itemCount,
                                       BigDecimal subtotal, BigDecimal discountTotal, BigDecimal shippingFee,
                                       BigDecimal installFee, BigDecimal grandTotal, String currency,
                                       CheckoutSessionAddressResponse shippingAddress,
                                       OffsetDateTime expiresAt) {}
    public record LeadCreatedData(UUID leadId, String fullName, String phone, String email, String productSku,
                                  String source, UtmData utm) {}
    public record BookingCreatedData(UUID bookingId, String fullName, String phone, String email,
                                     String showroomId, LocalDate bookingDate, LocalTime bookingTime, String status) {}
    public record UtmData(String source, String medium, String campaign) {}
}
