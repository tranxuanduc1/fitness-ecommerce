package com.duc.commerce_core_service.inventory.controller.admin;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.inventory.dto.request.InventorySnapshotSearchRequest;
import com.duc.commerce_core_service.inventory.dto.request.UpsertInventorySnapshotRequest;
import com.duc.commerce_core_service.inventory.dto.response.InventorySnapshotResponse;
import com.duc.commerce_core_service.inventory.enums.InventorySource;
import com.duc.commerce_core_service.inventory.service.InventorySnapshotService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/inventory-snapshots")
public class AdminInventorySnapshotController {

    private final InventorySnapshotService service;

    public AdminInventorySnapshotController(InventorySnapshotService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InventorySnapshotResponse> upsertInventorySnapshotForAdmin(@Valid @RequestBody UpsertInventorySnapshotRequest request) {
        return ApiResponse.success(service.upsert(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<InventorySnapshotResponse> getInventorySnapshotForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/sku/{skuId}")
    public ApiResponse<List<InventorySnapshotResponse>> listInventorySnapshotsBySkuForAdmin(@PathVariable UUID skuId) {
        return ApiResponse.success(service.listResponseBySku(skuId));
    }

    @GetMapping
    public ApiResponse<PageResponse<InventorySnapshotResponse>> searchInventorySnapshotsForAdmin(
            @RequestParam(required = false) String warehouseCode,
            @RequestParam(required = false) InventorySource source,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<InventorySnapshotResponse> result = service.search(new InventorySnapshotSearchRequest(
                warehouseCode, source, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }
}
