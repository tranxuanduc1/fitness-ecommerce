package com.duc.commerce_core_service.event;

import com.duc.commerce_core_service.booking.entity.Booking;
import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import com.duc.commerce_core_service.lead.entity.Lead;
import com.duc.commerce_core_service.product.entity.Price;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

@Component
public class CommerceEventFactory {

    private static final String SOURCE = "commerce-core-service";

    private final Clock clock;

    public CommerceEventFactory(Clock clock) {
        this.clock = clock;
    }

    public DomainEvent<ProductUpdatedData> productUpdated(ProductCommercial product) {
        return new DomainEvent<>(
                eventId(),
                "product.updated",
                1,
                SOURCE,
                now(),
                null,
                product.getProductCode(),
                "product_updated_" + product.getProductCode(),
                new ProductUpdatedData(
                        product.getId(),
                        product.getProductCode(),
                        product.getName(),
                        product.getBrand(),
                        product.getCategoryId(),
                        product.getStatus().name(),
                        product.getSource().name(),
                        product.getExternalProductId(),
                        Boolean.TRUE.equals(product.getSellable())
                )
        );
    }

    public DomainEvent<PriceUpdatedData> priceUpdated(Price price) {
        Sku sku = price.getSku();
        return new DomainEvent<>(
                eventId(),
                "price.updated",
                1,
                SOURCE,
                now(),
                null,
                sku.getSkuCode(),
                "price_updated_" + sku.getSkuCode() + "_" + price.getEffectiveFrom(),
                new PriceUpdatedData(
                        sku.getSkuCode(),
                        price.getBasePrice(),
                        price.getBasePrice(),
                        price.getSalePrice(),
                        price.getCurrency().name(),
                        price.getEffectiveFrom(),
                        price.getEffectiveTo()
                )
        );
    }

    public DomainEvent<InventoryUpdatedData> inventoryUpdated(InventorySnapshot snapshot) {
        Sku sku = snapshot.getSku();
        return new DomainEvent<>(
                eventId(),
                "inventory.updated",
                1,
                SOURCE,
                now(),
                null,
                sku.getSkuCode(),
                "inventory_updated_" + sku.getSkuCode() + "_" + snapshot.getSyncedAt(),
                new InventoryUpdatedData(
                        sku.getSkuCode(),
                        snapshot.getAvailableStock(),
                        snapshot.getAvailableStock() > 0,
                        snapshot.getAvailableStock() > 0 ? "IN_STOCK" : "OUT_OF_STOCK",
                        snapshot.getSyncedAt()
                )
        );
    }

    public DomainEvent<LeadCreatedData> leadCreated(Lead lead) {
        return new DomainEvent<>(
                eventId(),
                "lead.created",
                1,
                SOURCE,
                now(),
                null,
                lead.getId().toString(),
                "lead_created_" + lead.getId(),
                new LeadCreatedData(
                        lead.getId(),
                        lead.getFullName(),
                        lead.getPhone(),
                        lead.getEmail(),
                        lead.getProductCode(),
                        "website",
                        new UtmData(lead.getUtmSource(), lead.getUtmMedium(), lead.getUtmCampaign())
                )
        );
    }

    public DomainEvent<BookingCreatedData> bookingCreated(Booking booking) {
        return new DomainEvent<>(
                eventId(),
                "booking.created",
                1,
                SOURCE,
                now(),
                null,
                booking.getId().toString(),
                "booking_created_" + booking.getId(),
                new BookingCreatedData(
                        booking.getId(),
                        booking.getFullName(),
                        booking.getPhone(),
                        booking.getShowroomCode(),
                        booking.getPreferredTime()
                )
        );
    }

    private String eventId() {
        return "evt_" + UUID.randomUUID();
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    public record ProductUpdatedData(
            UUID productId,
            String productCode,
            String name,
            String brand,
            UUID categoryId,
            String status,
            String source,
            String externalProductId,
            boolean sellable
    ) {
    }

    public record PriceUpdatedData(
            String sku,
            java.math.BigDecimal basePrice,
            java.math.BigDecimal webPrice,
            java.math.BigDecimal salePrice,
            String currency,
            OffsetDateTime validFrom,
            OffsetDateTime validTo
    ) {
    }

    public record InventoryUpdatedData(
            String sku,
            Integer availableStock,
            boolean inStock,
            String stockStatus,
            OffsetDateTime syncedAt
    ) {
    }

    public record LeadCreatedData(
            UUID leadId,
            String fullName,
            String phone,
            String email,
            String productSku,
            String source,
            UtmData utm
    ) {
    }

    public record BookingCreatedData(
            UUID bookingId,
            String fullName,
            String phone,
            String showroomId,
            OffsetDateTime preferredTime
    ) {
    }

    public record UtmData(
            String source,
            String medium,
            String campaign
    ) {
    }
}
