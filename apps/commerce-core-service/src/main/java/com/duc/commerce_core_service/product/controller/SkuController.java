package com.duc.commerce_core_service.product.controller;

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
@RequestMapping("/api/v1/commerce/skus")
public class SkuController {

    private final SkuService service;

    public SkuController(SkuService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SkuResponse> create(@Valid @RequestBody CreateSkuRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<SkuResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/code/{skuCode}")
    public ApiResponse<SkuResponse> getBySkuCode(@PathVariable String skuCode) {
        return ApiResponse.success(service.getResponseBySkuCode(skuCode));
    }

    @GetMapping("/product/{productId}")
    public ApiResponse<List<SkuResponse>> listByProduct(@PathVariable UUID productId) {
        return ApiResponse.success(service.listResponseByProduct(productId));
    }

    @GetMapping
    public ApiResponse<PageResponse<SkuResponse>> search(
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) SkuStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) Integer pageSize
    ) {
        Page<SkuResponse> result = service.search(new SkuSearchRequest(productId, keyword, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<SkuResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateSkuRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<SkuResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSkuStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
