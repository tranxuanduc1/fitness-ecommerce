package com.duc.commerce_core_service.integration.service;

import com.duc.commerce_core_service.event.CommerceEventFactory;
import com.duc.commerce_core_service.event.DomainEventPublisher;
import com.duc.commerce_core_service.integration.dto.D365SyncSkuRequest;
import com.duc.commerce_core_service.integration.dto.SyncPriceFromD365Request;
import com.duc.commerce_core_service.integration.dto.SyncProductFromD365Request;
import com.duc.commerce_core_service.inventory.service.InventorySnapshotService;
import com.duc.commerce_core_service.product.entity.Price;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductType;
import com.duc.commerce_core_service.product.repository.PriceRepository;
import com.duc.commerce_core_service.product.repository.ProductCommercialRepository;
import com.duc.commerce_core_service.product.repository.SkuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class D365SyncServiceTest {

    @Mock private ProductCommercialRepository productRepository;
    @Mock private SkuRepository skuRepository;
    @Mock private PriceRepository priceRepository;
    @Mock private InventorySnapshotService inventorySnapshotService;
    @Mock private DomainEventPublisher domainEventPublisher;

    private D365SyncService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-24T10:15:30Z"), ZoneOffset.UTC);
        service = new D365SyncService(
                productRepository,
                skuRepository,
                priceRepository,
                inventorySnapshotService,
                domainEventPublisher,
                new CommerceEventFactory(clock),
                clock
        );
    }

    @Test
    void syncProductCreatesProductAndSkuWhenAbsent() {
        when(productRepository.findByProductCodeAndDeletedAtIsNull("P-001")).thenReturn(Optional.empty());
        when(productRepository.save(any(ProductCommercial.class))).thenAnswer(invocation -> {
            ProductCommercial product = invocation.getArgument(0);
            product.setCreatedAt(OffsetDateTime.now());
            return product;
        });
        when(skuRepository.findBySkuCodeAndDeletedAtIsNull("SKU-001")).thenReturn(Optional.empty());
        when(skuRepository.save(any(Sku.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.syncProductFromD365(new SyncProductFromD365Request(
                "P-001",
                "Massage Chair",
                "Brand A",
                UUID.randomUUID(),
                "EXT-001",
                true,
                ProductType.SIMPLE,
                List.of(new D365SyncSkuRequest("SKU-001", "BAR-1", "SKU 1", "Black", "L", true))
        ));

        ArgumentCaptor<ProductCommercial> productCaptor = ArgumentCaptor.forClass(ProductCommercial.class);
        verify(productRepository).save(productCaptor.capture());
        assertThat(productCaptor.getValue().getSource()).isEqualTo(ProductCommercialSource.D365);
        assertThat(productCaptor.getValue().getName()).isEqualTo("Massage Chair");

        ArgumentCaptor<Sku> skuCaptor = ArgumentCaptor.forClass(Sku.class);
        verify(skuRepository).save(skuCaptor.capture());
        assertThat(skuCaptor.getValue().getSkuCode()).isEqualTo("SKU-001");
        verify(domainEventPublisher).publish(any());
    }

    @Test
    void syncPriceDoesNotInsertDuplicateHistoryWhenVersionAlreadyExists() {
        Sku sku = new Sku();
        sku.setId(UUID.randomUUID());
        sku.setSkuCode("SKU-001");
        when(skuRepository.findBySkuCodeAndDeletedAtIsNull("SKU-001")).thenReturn(Optional.of(sku));
        when(priceRepository.existsBySkuIdAndCurrencyAndBasePriceAndSalePriceAndEffectiveFromAndEffectiveToAndSource(
                sku.getId(),
                CurrencyCode.VND,
                new BigDecimal("1000"),
                new BigDecimal("900"),
                OffsetDateTime.parse("2026-06-24T00:00:00Z"),
                null,
                PriceSource.D365
        )).thenReturn(true);

        Price latest = new Price();
        latest.setSku(sku);
        latest.setCurrency(CurrencyCode.VND);
        latest.setBasePrice(new BigDecimal("1000"));
        latest.setSalePrice(new BigDecimal("900"));
        latest.setEffectiveFrom(OffsetDateTime.parse("2026-06-24T00:00:00Z"));
        when(priceRepository.findTopBySkuIdOrderByEffectiveFromDescUpdatedAtDescCreatedAtDesc(sku.getId())).thenReturn(Optional.of(latest));

        service.syncPriceFromD365(new SyncPriceFromD365Request(
                "SKU-001",
                CurrencyCode.VND,
                new BigDecimal("1000"),
                new BigDecimal("900"),
                OffsetDateTime.parse("2026-06-24T00:00:00Z"),
                null,
                null
        ));

        verify(priceRepository, never()).save(any(Price.class));
        verify(skuRepository, never()).save(sku);
        verify(domainEventPublisher).publish(any());
    }
}
