package com.duc.commerce_core_service.inventory.service;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class InventorySnapshotService {

    private final InventorySnapshotRepository repository;
    private final SkuService skuService;
    private final InventorySnapshotMapper mapper;

    public InventorySnapshotService(InventorySnapshotRepository repository, SkuService skuService, InventorySnapshotMapper mapper) {
        this.repository = repository;
        this.skuService = skuService;
        this.mapper = mapper;
    }

    @Transactional
    public InventorySnapshotResponse upsert(UpsertInventorySnapshotRequest request) {
        return mapper.toResponse(upsert(request.skuId(), request.warehouseCode(), request.d365Stock(),
                request.reservedStock(), request.safetyStock(), request.source()));
    }

    @Transactional
    public InventorySnapshot upsert(
            UUID skuId,
            String warehouseCode,
            Integer d365Stock,
            Integer reservedStock,
            Integer safetyStock,
            InventorySource source
    ) {
        Sku sku = skuService.findActiveById(skuId);
        InventorySnapshot snapshot = repository.findBySkuIdAndWarehouseCode(skuId, warehouseCode)
                .orElseGet(InventorySnapshot::new);

        snapshot.setSku(sku);
        snapshot.setWarehouseCode(warehouseCode);
        snapshot.setD365Stock(defaultZero(d365Stock));
        snapshot.setReservedStock(defaultZero(reservedStock));
        snapshot.setSafetyStock(defaultZero(safetyStock));
        snapshot.setAvailableStock(calculateAvailableStock(snapshot.getD365Stock(), snapshot.getReservedStock(), snapshot.getSafetyStock()));
        snapshot.setSource(source == null ? InventorySource.MANUAL : source);
        snapshot.setSyncedAt(OffsetDateTime.now());
        return repository.save(snapshot);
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
        return repository.findBySkuId(skuId);
    }

    @Transactional(readOnly = true)
    public List<InventorySnapshotResponse> listResponseBySku(UUID skuId) {
        return listBySku(skuId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<InventorySnapshot> search(String warehouseCode, InventorySource source, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (warehouseCode != null && !warehouseCode.isBlank()) {
            return repository.findByWarehouseCode(warehouseCode, pageable);
        }

        if (source != null) {
            return repository.findBySource(source, pageable);
        }

        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Page<InventorySnapshotResponse> search(InventorySnapshotSearchRequest request) {
        return search(request.warehouseCode(), request.source(), request.page(), request.pageSize())
                .map(mapper::toResponse);
    }

    public int calculateAvailableStock(int d365Stock, int reservedStock, int safetyStock) {
        return Math.max(0, d365Stock - reservedStock - safetyStock);
    }

    private int defaultZero(Integer value) {
        return value == null ? 0 : value;
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
