package com.duc.commerce_core_service.pricing.controller;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.pricing.dto.request.CreatePriceRequest;
import com.duc.commerce_core_service.pricing.dto.request.PriceSearchRequest;
import com.duc.commerce_core_service.pricing.dto.request.UpdatePriceRequest;
import com.duc.commerce_core_service.pricing.dto.request.UpdatePriceStatusRequest;
import com.duc.commerce_core_service.pricing.dto.response.PriceResponse;
import com.duc.commerce_core_service.pricing.enums.CurrencyCode;
import com.duc.commerce_core_service.pricing.enums.PriceSource;
import com.duc.commerce_core_service.pricing.enums.PriceStatus;
import com.duc.commerce_core_service.pricing.service.PriceService;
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
@RequestMapping("/api/v1/commerce/prices")
public class PriceController {

    private final PriceService service;

    public PriceController(PriceService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PriceResponse> create(@Valid @RequestBody CreatePriceRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<PriceResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/sku/{skuId}")
    public ApiResponse<List<PriceResponse>> listBySku(@PathVariable UUID skuId) {
        return ApiResponse.success(service.listResponseBySku(skuId));
    }

    @GetMapping
    public ApiResponse<PageResponse<PriceResponse>> search(
            @RequestParam(required = false) PriceStatus status,
            @RequestParam(required = false) CurrencyCode currency,
            @RequestParam(required = false) PriceSource source,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) Integer pageSize
    ) {
        Page<PriceResponse> result = service.search(new PriceSearchRequest(status, currency, source, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<PriceResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdatePriceRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<PriceResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePriceStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }
}
