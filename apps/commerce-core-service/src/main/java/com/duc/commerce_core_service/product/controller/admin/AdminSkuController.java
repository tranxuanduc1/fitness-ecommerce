package com.duc.commerce_core_service.product.controller.admin;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.product.dto.request.CreateSkuRequest;
import com.duc.commerce_core_service.product.dto.request.SkuSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateSkuRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateSkuStatusRequest;
import com.duc.commerce_core_service.product.dto.response.SkuResponse;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import com.duc.commerce_core_service.product.service.SkuService;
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
@RequestMapping("/api/v1/admin/commerce/skus")
public class AdminSkuController {

    private final SkuService service;

    public AdminSkuController(SkuService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('SKU_CREATE')")
    public ApiResponse<SkuResponse> createSkuForAdmin(@Valid @RequestBody CreateSkuRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SKU_READ')")
    public ApiResponse<SkuResponse> getSkuForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/code/{skuCode}")
    @PreAuthorize("hasAuthority('SKU_READ')")
    public ApiResponse<SkuResponse> getSkuByCodeForAdmin(@PathVariable String skuCode) {
        return ApiResponse.success(service.getResponseBySkuCode(skuCode));
    }

    @GetMapping("/product/{productId}")
    @PreAuthorize("hasAuthority('SKU_READ')")
    public ApiResponse<List<SkuResponse>> listSkusByProductForAdmin(@PathVariable UUID productId) {
        return ApiResponse.success(service.listResponseByProduct(productId));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SKU_READ')")
    public ApiResponse<PageResponse<SkuResponse>> searchSkusForAdmin(
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) SkuStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<SkuResponse> result = service.search(new SkuSearchRequest(productId, keyword, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('SKU_UPDATE','PRICE_UPDATE')")
    public ApiResponse<SkuResponse> updateSkuForAdmin(@PathVariable UUID id, @Valid @RequestBody UpdateSkuRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('SKU_UPDATE')")
    public ApiResponse<SkuResponse> updateSkuStatusForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSkuStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('SKU_DELETE')")
    public void deleteSkuForAdmin(@PathVariable UUID id) {
        service.delete(id);
    }
}
