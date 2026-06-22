package com.duc.commerce_core_service.promotion.controller;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.promotion.dto.request.CreatePromotionRequest;
import com.duc.commerce_core_service.promotion.dto.request.PromotionSearchRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdatePromotionRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdatePromotionStatusRequest;
import com.duc.commerce_core_service.promotion.dto.response.PromotionResponse;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import com.duc.commerce_core_service.promotion.service.PromotionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/commerce/promotions")
public class PromotionController {

    private final PromotionService service;

    public PromotionController(PromotionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PromotionResponse> create(@Valid @RequestBody CreatePromotionRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<PromotionResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/code/{promotionCode}")
    public ApiResponse<PromotionResponse> getByCode(@PathVariable String promotionCode) {
        return ApiResponse.success(service.getResponseByCode(promotionCode));
    }

    @GetMapping
    public ApiResponse<PageResponse<PromotionResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) PromotionStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) Integer pageSize
    ) {
        Page<PromotionResponse> result = service.search(new PromotionSearchRequest(keyword, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<PromotionResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePromotionRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<PromotionResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePromotionStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
