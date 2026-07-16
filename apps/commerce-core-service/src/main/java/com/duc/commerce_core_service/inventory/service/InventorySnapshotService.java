package com.duc.commerce_core_service.inventory.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.inventory.dto.request.InventorySnapshotSearchRequest;
import com.duc.commerce_core_service.inventory.dto.request.UpsertInventorySnapshotRequest;
import com.duc.commerce_core_service.inventory.dto.response.InventorySnapshotResponse;
import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import com.duc.commerce_core_service.inventory.enums.InventorySource;
import com.duc.commerce_core_service.inventory.mapper.InventorySnapshotMapper;
import com.duc.commerce_core_service.inventory.repository.InventorySnapshotRepository;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.service.SkuService;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.duc.commerce_core_service.event.CommerceEventFactory;
import com.duc.commerce_core_service.event.DomainEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class InventorySnapshotService {

    private final InventorySnapshotRepository repository;
    private final SkuService skuService;
    private final InventorySnapshotMapper mapper;
    private final PaginationHelper paginationHelper;
    private final DomainEventPublisher domainEventPublisher;
    private final CommerceEventFactory eventFactory;

    @Autowired
    public InventorySnapshotService(InventorySnapshotRepository repository, SkuService skuService, InventorySnapshotMapper mapper,
                                    PaginationHelper paginationHelper, DomainEventPublisher domainEventPublisher,
                                    CommerceEventFactory eventFactory) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.skuService = skuService;
        this.mapper = mapper;
        this.domainEventPublisher = domainEventPublisher;
        this.eventFactory = eventFactory;
    }

    public InventorySnapshotService(InventorySnapshotRepository repository, SkuService skuService,
                                    InventorySnapshotMapper mapper, PaginationHelper paginationHelper) {
        this(repository, skuService, mapper, paginationHelper, null, null);
    }

    @Transactional
    public InventorySnapshotResponse upsert(UpsertInventorySnapshotRequest request) {
        return mapper.toResponse(upsert(request.skuId(), request.warehouseCode(), request.totalStock(),
                request.reservedStock(), request.safetyStock(), request.source()));
    }

    @Transactional
    public InventorySnapshot upsert(
            UUID skuId,
            String warehouseCode,
            Integer totalStock,
            Integer reservedStock,
            Integer safetyStock,
            InventorySource source
    ) {
        Sku sku = skuService.findActiveById(skuId);
        InventorySnapshot snapshot = repository.findTopBySkuIdAndWarehouseCodeOrderBySyncedAtDescCreatedAtDesc(skuId, warehouseCode)
                .orElseGet(InventorySnapshot::new);

        snapshot.setSku(sku);
        snapshot.setWarehouseCode(warehouseCode);
        snapshot.setTotalStock(defaultZero(totalStock));
        snapshot.setReservedStock(defaultZero(reservedStock));
        snapshot.setSafetyStock(defaultZero(safetyStock));
        snapshot.setAvailableStock(calculateAvailableStock(snapshot.getTotalStock(), snapshot.getReservedStock(), snapshot.getSafetyStock()));
        snapshot.setSource(source == null ? InventorySource.MANUAL : source);
        snapshot.setSyncedAt(OffsetDateTime.now());
        InventorySnapshot saved = repository.save(snapshot);
        publish(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public InventorySnapshot getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.INVENTORY_NOT_FOUND,
                        "Inventory snapshot not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public InventorySnapshotResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public List<InventorySnapshot> listBySku(UUID skuId) {
        return repository.findBySkuIdOrderBySyncedAtDescCreatedAtDesc(skuId);
    }

    @Transactional(readOnly = true)
    public List<InventorySnapshotResponse> listResponseBySku(UUID skuId) {
        return listBySku(skuId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<InventorySnapshot> search(String warehouseCode, InventorySource source, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(normalize(warehouseCode), source, pageable);
    }

    @Transactional(readOnly = true)
    public Page<InventorySnapshotResponse> search(InventorySnapshotSearchRequest request) {
        return search(request.warehouseCode(), request.source(), request.page(), request.pageSize())
                .map(mapper::toResponse);
    }

    public int calculateAvailableStock(int totalStock, int reservedStock, int safetyStock) {
        return Math.max(0, totalStock - reservedStock - safetyStock);
    }

    @Transactional
    public InventorySnapshot createSnapshot(
            UUID skuId,
            String warehouseCode,
            Integer totalStock,
            Integer reservedStock,
            Integer safetyStock,
            InventorySource source,
            OffsetDateTime syncedAt
    ) {
        Sku sku = skuService.findActiveById(skuId);
        InventorySnapshot snapshot = new InventorySnapshot();
        snapshot.setSku(sku);
        snapshot.setWarehouseCode(warehouseCode);
        snapshot.setTotalStock(defaultZero(totalStock));
        snapshot.setReservedStock(defaultZero(reservedStock));
        snapshot.setSafetyStock(defaultZero(safetyStock));
        snapshot.setAvailableStock(calculateAvailableStock(snapshot.getTotalStock(), snapshot.getReservedStock(), snapshot.getSafetyStock()));
        snapshot.setSource(source == null ? InventorySource.MANUAL : source);
        snapshot.setSyncedAt(syncedAt == null ? OffsetDateTime.now() : syncedAt);
        InventorySnapshot saved = repository.save(snapshot);
        publish(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public boolean existsSnapshot(UUID skuId, String warehouseCode, InventorySource source, OffsetDateTime syncedAt) {
        return repository.existsBySkuIdAndWarehouseCodeAndSourceAndSyncedAt(skuId, warehouseCode, source, syncedAt);
    }

    @Transactional(readOnly = true)
    public List<InventorySnapshot> listLatestSnapshotsBySku(UUID skuId) {
        Map<String, InventorySnapshot> latestByWarehouse = new LinkedHashMap<>();
        for (InventorySnapshot snapshot : repository.findBySkuIdOrderBySyncedAtDescCreatedAtDesc(skuId)) {
            latestByWarehouse.putIfAbsent(normalizeWarehouse(snapshot.getWarehouseCode()), snapshot);
        }
        return latestByWarehouse.values().stream().toList();
    }

    private String normalizeWarehouse(String warehouseCode) {
        return warehouseCode == null ? "__NULL__" : warehouseCode;
    }

    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private void publish(InventorySnapshot snapshot) {
        if (domainEventPublisher != null && eventFactory != null) {
            domainEventPublisher.publish(eventFactory.inventoryUpdated(snapshot));
        }
    }

}
