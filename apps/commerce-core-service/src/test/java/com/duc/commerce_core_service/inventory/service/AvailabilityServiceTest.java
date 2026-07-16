package com.duc.commerce_core_service.inventory.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.inventory.dto.response.AvailabilityResult;
import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    @Mock
    private InventorySnapshotRepository inventorySnapshotRepository;

    @Mock
    private VirtualStockRuleRepository virtualStockRuleRepository;

    @Mock
    private StockReservationRepository stockReservationRepository;

    @Mock
    private SkuService skuService;

    private AvailabilityService service;

    @BeforeEach
    void setUp() {
        service = new AvailabilityService(
                inventorySnapshotRepository,
                virtualStockRuleRepository,
                stockReservationRepository,
                skuService
        );
    }

    @Test
    void getAvailabilityCalculatesAvailabilityFromSnapshotsRulesAndPendingReservations() {
        UUID skuId = UUID.randomUUID();
        when(skuService.findActiveById(skuId)).thenReturn(sku(skuId, true));
        when(inventorySnapshotRepository.findBySkuIdOrderBySyncedAtDescCreatedAtDesc(skuId)).thenReturn(List.of(snapshot(20, 5, 2)));
        when(virtualStockRuleRepository.findBySkuIdAndDeletedAtIsNull(skuId)).thenReturn(List.of(rule(2, 3)));
        when(stockReservationRepository.sumActiveQuantityBySkuId(eq(skuId), any(OffsetDateTime.class))).thenReturn(4);

        AvailabilityResult result = service.getAvailability(skuId);

        assertThat(result.totalStock()).isEqualTo(20);
        assertThat(result.safetyStock()).isEqualTo(4);
        assertThat(result.campaignReservedStock()).isEqualTo(3);
        assertThat(result.pendingReservedStock()).isEqualTo(4);
        assertThat(result.availableStock()).isEqualTo(4);
        assertThat(result.status()).isEqualTo(AvailabilityStatus.AVAILABLE);
    }

    @Test
    void ensureAvailableThrowsWhenRequestedQuantityExceedsAvailableStock() {
        UUID skuId = UUID.randomUUID();
        when(skuService.findActiveById(skuId)).thenReturn(sku(skuId, true));
        when(inventorySnapshotRepository.findBySkuIdOrderBySyncedAtDescCreatedAtDesc(skuId)).thenReturn(List.of(snapshot(5, 0, 0)));
        when(virtualStockRuleRepository.findBySkuIdAndDeletedAtIsNull(skuId)).thenReturn(List.of(rule(1, 1)));
        when(stockReservationRepository.sumActiveQuantityBySkuId(eq(skuId), any(OffsetDateTime.class))).thenReturn(1);

        assertThatThrownBy(() -> service.ensureAvailable(skuId, 4))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_STOCK));
    }

    @Test
    void getAvailabilityAppliesLowestActiveMaxSellableStockCap() {
        UUID skuId = UUID.randomUUID();
        when(skuService.findActiveById(skuId)).thenReturn(sku(skuId, true));
        when(inventorySnapshotRepository.findBySkuIdOrderBySyncedAtDescCreatedAtDesc(skuId)).thenReturn(List.of(snapshot(20, 1, 1)));
        when(virtualStockRuleRepository.findBySkuIdAndDeletedAtIsNull(skuId))
                .thenReturn(List.of(rule(1, 2, 7), rule(0, 0, 9)));
        when(stockReservationRepository.sumActiveQuantityBySkuId(eq(skuId), any(OffsetDateTime.class))).thenReturn(0);

        AvailabilityResult result = service.getAvailability(skuId);

        assertThat(result.availableStock()).isEqualTo(7);
        assertThat(result.status()).isEqualTo(AvailabilityStatus.AVAILABLE);
    }

    @Test
    void ensureSellableThrowsWhenSkuIsNotSellable() {
        UUID skuId = UUID.randomUUID();

        assertThatThrownBy(() -> service.ensureSellable(sku(skuId, false)))
                .isInstanceOfSatisfying(BusinessException.class, ex ->
                        assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_CART));
    }

    private Sku sku(UUID skuId, boolean sellable) {
        ProductCommercial product = new ProductCommercial();
        product.setId(UUID.randomUUID());
        product.setStatus(ProductCommercialStatus.ACTIVE);
        product.setSellable(true);

        Sku sku = new Sku();
        sku.setId(skuId);
        sku.setProduct(product);
        sku.setSkuCode("SKU-1");
        sku.setName("SKU 1");
        sku.setStatus(SkuStatus.ACTIVE);
        sku.setSellable(sellable);
        return sku;
    }

    private VirtualStockRule rule(int safetyStock, int campaignReservedStock) {
        return rule(safetyStock, campaignReservedStock, null);
    }

    private VirtualStockRule rule(int safetyStock, int campaignReservedStock, Integer maxSellableStock) {
        VirtualStockRule rule = new VirtualStockRule();
        rule.setSafetyStock(safetyStock);
        rule.setCampaignReservedStock(campaignReservedStock);
        rule.setMaxSellableStock(maxSellableStock);
        rule.setStatus(VirtualStockRuleStatus.ACTIVE);
        rule.setStartsAt(OffsetDateTime.now().minusHours(1));
        rule.setEndsAt(OffsetDateTime.now().plusHours(1));
        return rule;
    }

    private InventorySnapshot snapshot(int totalStock, int reservedStock, int safetyStock) {
        InventorySnapshot snapshot = new InventorySnapshot();
        snapshot.setTotalStock(totalStock);
        snapshot.setReservedStock(reservedStock);
        snapshot.setSafetyStock(safetyStock);
        return snapshot;
    }
}
