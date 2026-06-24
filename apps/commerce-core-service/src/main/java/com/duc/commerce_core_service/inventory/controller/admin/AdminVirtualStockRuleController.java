package com.duc.commerce_core_service.inventory.controller.admin;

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
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/virtual-stock-rules")
public class AdminVirtualStockRuleController {

    private final VirtualStockRuleService service;

    public AdminVirtualStockRuleController(VirtualStockRuleService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('VIRTUAL_STOCK_RULE_CREATE')")
    public ApiResponse<VirtualStockRuleResponse> createVirtualStockRuleForAdmin(@Valid @RequestBody CreateVirtualStockRuleRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('VIRTUAL_STOCK_RULE_READ')")
    public ApiResponse<VirtualStockRuleResponse> getVirtualStockRuleForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/sku/{skuId}")
    @PreAuthorize("hasAuthority('VIRTUAL_STOCK_RULE_READ')")
    public ApiResponse<List<VirtualStockRuleResponse>> listVirtualStockRulesBySkuForAdmin(@PathVariable UUID skuId) {
        return ApiResponse.success(service.listResponseBySku(skuId));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('VIRTUAL_STOCK_RULE_READ')")
    public ApiResponse<PageResponse<VirtualStockRuleResponse>> searchVirtualStockRulesForAdmin(
            @RequestParam(required = false) UUID skuId,
            @RequestParam(required = false) String ruleName,
            @RequestParam(required = false) VirtualStockRuleStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<VirtualStockRuleResponse> result = service.search(new VirtualStockRuleSearchRequest(
                skuId, ruleName, status, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('VIRTUAL_STOCK_RULE_UPDATE')")
    public ApiResponse<VirtualStockRuleResponse> updateVirtualStockRuleForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateVirtualStockRuleRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('VIRTUAL_STOCK_RULE_UPDATE')")
    public ApiResponse<VirtualStockRuleResponse> updateVirtualStockRuleStatusForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateVirtualStockRuleStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('VIRTUAL_STOCK_RULE_DELETE')")
    public void deleteVirtualStockRuleForAdmin(@PathVariable UUID id) {
        service.delete(id);
    }
}
