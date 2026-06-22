package com.duc.commerce_core_service.inventory.controller;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.inventory.dto.request.CreateVirtualStockRuleRequest;
import com.duc.commerce_core_service.inventory.dto.request.UpdateVirtualStockRuleRequest;
import com.duc.commerce_core_service.inventory.dto.request.UpdateVirtualStockRuleStatusRequest;
import com.duc.commerce_core_service.inventory.dto.request.VirtualStockRuleSearchRequest;
import com.duc.commerce_core_service.inventory.dto.response.VirtualStockRuleResponse;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import com.duc.commerce_core_service.inventory.service.VirtualStockRuleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/commerce/virtual-stock-rules")
public class VirtualStockRuleController {

    private final VirtualStockRuleService service;

    public VirtualStockRuleController(VirtualStockRuleService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<VirtualStockRuleResponse> create(@Valid @RequestBody CreateVirtualStockRuleRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<VirtualStockRuleResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/sku/{skuId}")
    public ApiResponse<List<VirtualStockRuleResponse>> listBySku(@PathVariable UUID skuId) {
        return ApiResponse.success(service.listResponseBySku(skuId));
    }

    @GetMapping
    public ApiResponse<PageResponse<VirtualStockRuleResponse>> search(
            @RequestParam(required = false) UUID skuId,
            @RequestParam(required = false) String ruleName,
            @RequestParam(required = false) VirtualStockRuleStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) Integer pageSize
    ) {
        Page<VirtualStockRuleResponse> result = service.search(new VirtualStockRuleSearchRequest(
                skuId, ruleName, status, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<VirtualStockRuleResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateVirtualStockRuleRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<VirtualStockRuleResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateVirtualStockRuleStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
