package com.duc.commerce_core_service.inventory.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.inventory.dto.response.AvailabilityResult;
import com.duc.commerce_core_service.inventory.entity.VirtualStockRule;
import com.duc.commerce_core_service.inventory.enums.AvailabilityStatus;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import com.duc.commerce_core_service.inventory.repository.InventorySnapshotRepository;
import com.duc.commerce_core_service.inventory.repository.StockReservationRepository;
import com.duc.commerce_core_service.inventory.repository.VirtualStockRuleRepository;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import com.duc.commerce_core_service.product.service.SkuService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class AvailabilityService {

    private final InventorySnapshotRepository inventorySnapshotRepository;
    private final VirtualStockRuleRepository virtualStockRuleRepository;
    private final StockReservationRepository stockReservationRepository;
    private final SkuService skuService;

    public AvailabilityService(
            InventorySnapshotRepository inventorySnapshotRepository,
            VirtualStockRuleRepository virtualStockRuleRepository,
            StockReservationRepository stockReservationRepository,
            SkuService skuService
    ) {
        this.inventorySnapshotRepository = inventorySnapshotRepository;
        this.virtualStockRuleRepository = virtualStockRuleRepository;
        this.stockReservationRepository = stockReservationRepository;
        this.skuService = skuService;
    }

    @Transactional(readOnly = true)
    public AvailabilityResult getAvailability(UUID skuId) {
        Sku sku = skuService.findActiveById(skuId);
        ensureSellable(sku);

        OffsetDateTime now = OffsetDateTime.now();
        int d365Stock = inventorySnapshotRepository.sumD365StockBySkuId(skuId);
        List<VirtualStockRule> activeRules = virtualStockRuleRepository.findBySkuIdAndDeletedAtIsNull(skuId)
                .stream()
                .filter(rule -> rule.getStatus() == VirtualStockRuleStatus.ACTIVE)
                .filter(rule -> rule.getStartsAt() == null || !rule.getStartsAt().isAfter(now))
                .filter(rule -> rule.getEndsAt() == null || rule.getEndsAt().isAfter(now))
                .toList();

        int safetyStock = activeRules.stream().mapToInt(rule -> defaultZero(rule.getSafetyStock())).sum();
        int campaignReservedStock = activeRules.stream().mapToInt(rule -> defaultZero(rule.getCampaignReservedStock())).sum();
        int pendingReservedStock = stockReservationRepository.sumActiveQuantityBySkuId(skuId, now);
        int availableStock = d365Stock - safetyStock - campaignReservedStock - pendingReservedStock;
        AvailabilityStatus status = availableStock > 0 ? AvailabilityStatus.AVAILABLE : AvailabilityStatus.OUT_OF_STOCK;

        return new AvailabilityResult(
                skuId,
                d365Stock,
                safetyStock,
                campaignReservedStock,
                pendingReservedStock,
                availableStock,
                status
        );
    }

    @Transactional(readOnly = true)
    public void ensureAvailable(UUID skuId, int quantity) {
        if (quantity < 1) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Quantity must be greater than zero");
        }

        AvailabilityResult result = getAvailability(skuId);
        if (result.availableStock() <= 0 || quantity > result.availableStock()) {
            throw new BusinessException(
                    ErrorCode.INSUFFICIENT_STOCK,
                    "Insufficient stock for sku id " + skuId + ". Requested " + quantity + ", available " + result.availableStock()
            );
        }
    }

    @Transactional(readOnly = true)
    public void ensureSellable(UUID skuId) {
        ensureSellable(skuService.findActiveById(skuId));
    }

    public void ensureSellable(Sku sku) {
        ProductCommercial product = sku.getProduct();
        if (sku.getStatus() != SkuStatus.ACTIVE || !Boolean.TRUE.equals(sku.getSellable())) {
            throw new BusinessException(ErrorCode.INVALID_CART, "SKU is not sellable: " + sku.getId());
        }

        if (product == null
                || product.getDeletedAt() != null
                || product.getStatus() != ProductCommercialStatus.ACTIVE
                || !Boolean.TRUE.equals(product.getSellable())) {
            throw new BusinessException(ErrorCode.INVALID_CART, "Product is not sellable for sku id: " + sku.getId());
        }
    }

    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }
}
