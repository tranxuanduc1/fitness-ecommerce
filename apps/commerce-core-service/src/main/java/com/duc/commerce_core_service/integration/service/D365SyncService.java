package com.duc.commerce_core_service.integration.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.event.CommerceEventFactory;
import com.duc.commerce_core_service.event.DomainEventPublisher;
import com.duc.commerce_core_service.integration.dto.D365SyncSkuRequest;
import com.duc.commerce_core_service.integration.dto.SyncInventoryFromD365Request;
import com.duc.commerce_core_service.integration.dto.SyncPriceFromD365Request;
import com.duc.commerce_core_service.integration.dto.SyncProductFromD365Request;
import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import com.duc.commerce_core_service.inventory.enums.InventorySource;
import com.duc.commerce_core_service.inventory.service.InventorySnapshotService;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class D365SyncService {

    private final ProductCommercialRepository productRepository;
    private final SkuRepository skuRepository;
    private final PriceRepository priceRepository;
    private final InventorySnapshotService inventorySnapshotService;
    private final DomainEventPublisher domainEventPublisher;
    private final CommerceEventFactory eventFactory;
    private final Clock clock;

    public D365SyncService(
            ProductCommercialRepository productRepository,
            SkuRepository skuRepository,
            PriceRepository priceRepository,
            InventorySnapshotService inventorySnapshotService,
            DomainEventPublisher domainEventPublisher,
            CommerceEventFactory eventFactory,
            Clock clock
    ) {
        this.productRepository = productRepository;
        this.skuRepository = skuRepository;
        this.priceRepository = priceRepository;
        this.inventorySnapshotService = inventorySnapshotService;
        this.domainEventPublisher = domainEventPublisher;
        this.eventFactory = eventFactory;
        this.clock = clock;
    }

    @Transactional
    public ProductCommercial syncProductFromD365(SyncProductFromD365Request request) {
        if (request.productCode() == null || request.productCode().isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Product code is required");
        }

        ProductCommercial product = productRepository.findByProductCodeAndDeletedAtIsNull(request.productCode())
                .orElseGet(ProductCommercial::new);

        boolean isNew = product.getCreatedAt() == null;
        if (isNew) {
            product.setProductCode(request.productCode());
        }

        product.setName(request.name() == null || request.name().isBlank() ? request.productCode() : request.name().trim());
        product.setBrand(blankToNull(request.brand()));
        product.setCategoryId(request.categoryId());
        product.setExternalProductId(blankToNull(request.externalProductId()));
        product.setSellable(request.sellable() == null || request.sellable());
        product.setProductType(request.productType() == null ? ProductType.SIMPLE : request.productType());
        product.setStatus(product.getStatus() == null ? ProductCommercialStatus.ACTIVE : product.getStatus());
        product.setSource(ProductCommercialSource.D365);

        ProductCommercial savedProduct = productRepository.save(product);
        int syncedSkuCount = syncSkus(savedProduct, request.skus());
        if (syncedSkuCount == 0) {
            domainEventPublisher.publish(isNew
                    ? eventFactory.productCreated(savedProduct, null)
                    : eventFactory.productUpdated(savedProduct, null, List.of("name", "brand", "category_id", "sellable")));
        }
        return savedProduct;
    }

    @Transactional
    public Price syncPriceFromD365(SyncPriceFromD365Request request) {
        Sku sku = skuRepository.findBySkuCodeAndDeletedAtIsNull(request.skuCode())
                .orElseThrow(() -> new BusinessException(ErrorCode.SKU_NOT_FOUND, "SKU not found: " + request.skuCode()));

        OffsetDateTime effectiveFrom = request.effectiveFrom() == null ? OffsetDateTime.now(clock) : request.effectiveFrom();
        CurrencyCode currency = request.currency() == null ? CurrencyCode.VND : request.currency();
        boolean exists = priceRepository.existsBySkuIdAndCurrencyAndBasePriceAndSalePriceAndEffectiveFromAndEffectiveToAndSource(
                sku.getId(),
                currency,
                request.basePrice(),
                request.salePrice(),
                effectiveFrom,
                request.effectiveTo(),
                PriceSource.D365
        );

        Price price;
        if (exists) {
            price = priceRepository.findTopBySkuIdOrderByEffectiveFromDescUpdatedAtDescCreatedAtDesc(sku.getId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.PRICE_NOT_FOUND, "Price history not found for sku: " + request.skuCode()));
        } else {
            price = new Price();
            price.setSku(sku);
            price.setCurrency(currency);
            price.setBasePrice(request.basePrice());
            price.setSalePrice(request.salePrice());
            price.setEffectiveFrom(effectiveFrom);
            price.setEffectiveTo(request.effectiveTo());
            price.setSource(PriceSource.D365);
            price.setSyncedAt(request.syncedAt() == null ? OffsetDateTime.now(clock) : request.syncedAt());
            price = priceRepository.save(price);
        }

        domainEventPublisher.publish(eventFactory.priceUpdated(price));
        return price;
    }

    @Transactional
    public InventorySnapshot syncInventoryFromD365(SyncInventoryFromD365Request request) {
        Sku sku = skuRepository.findBySkuCodeAndDeletedAtIsNull(request.skuCode())
                .orElseThrow(() -> new BusinessException(ErrorCode.SKU_NOT_FOUND, "SKU not found: " + request.skuCode()));

        OffsetDateTime syncedAt = request.syncedAt() == null ? OffsetDateTime.now(clock) : request.syncedAt();
        boolean exists = inventorySnapshotService.existsSnapshot(
                sku.getId(),
                request.warehouseCode(),
                InventorySource.D365,
                syncedAt
        );

        InventorySnapshot snapshot = exists
                ? inventorySnapshotService.listLatestSnapshotsBySku(sku.getId()).stream()
                        .filter(item -> java.util.Objects.equals(item.getWarehouseCode(), request.warehouseCode()))
                        .findFirst()
                        .orElseThrow(() -> new BusinessException(ErrorCode.INVENTORY_NOT_FOUND, "Inventory snapshot not found for sku: " + request.skuCode()))
                : inventorySnapshotService.createSnapshot(
                        sku.getId(),
                        request.warehouseCode(),
                        request.d365Stock(),
                        request.reservedStock(),
                        request.safetyStock(),
                        InventorySource.D365,
                        syncedAt
                );

        return snapshot;
    }

    private int syncSkus(ProductCommercial product, List<D365SyncSkuRequest> requests) {
        if (requests == null) {
            return 0;
        }

        int syncedCount = 0;
        for (D365SyncSkuRequest request : requests) {
            if (request == null || request.skuCode() == null || request.skuCode().isBlank()) {
                continue;
            }

            Sku sku = skuRepository.findBySkuCodeAndDeletedAtIsNull(request.skuCode()).orElseGet(Sku::new);
            boolean isNew = sku.getCreatedAt() == null;
            if (isNew) {
                sku.setSkuCode(request.skuCode());
                sku.setStatus(SkuStatus.ACTIVE);
            }

            sku.setProduct(product);
            sku.setBarcode(blankToNull(request.barcode()));
            sku.setName(request.name() == null || request.name().isBlank() ? request.skuCode() : request.name().trim());
            sku.setColor(blankToNull(request.color()));
            sku.setSize(blankToNull(request.size()));
            sku.setSellable(request.sellable() == null || request.sellable());
            Sku saved = skuRepository.save(sku);
            domainEventPublisher.publish(isNew
                    ? eventFactory.productCreated(product, saved)
                    : eventFactory.productUpdated(product, saved,
                            List.of("name", "brand", "category_id", "sellable")));
            syncedCount++;
        }
        return syncedCount;
    }
    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
