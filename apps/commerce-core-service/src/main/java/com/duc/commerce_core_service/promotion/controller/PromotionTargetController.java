package com.duc.commerce_core_service.promotion.controller;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.promotion.dto.request.CreatePromotionTargetRequest;
import com.duc.commerce_core_service.promotion.dto.request.PromotionTargetSearchRequest;
import com.duc.commerce_core_service.promotion.dto.response.PromotionTargetResponse;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import com.duc.commerce_core_service.promotion.service.PromotionTargetService;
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
@RequestMapping("/api/v1/commerce/promotion-targets")
public class PromotionTargetController {

    private final PromotionTargetService service;

    public PromotionTargetController(PromotionTargetService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PromotionTargetResponse> create(@Valid @RequestBody CreatePromotionTargetRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<PromotionTargetResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/promotion/{promotionId}")
    public ApiResponse<List<PromotionTargetResponse>> listByPromotion(@PathVariable UUID promotionId) {
        return ApiResponse.success(service.listResponseByPromotion(promotionId));
    }

    @GetMapping("/target")
    public ApiResponse<List<PromotionTargetResponse>> listByTarget(
            @RequestParam PromotionTargetScope targetScope,
            @RequestParam(required = false) UUID targetId
    ) {
        return ApiResponse.success(service.listResponseByTarget(targetScope, targetId));
    }

    @GetMapping
    public ApiResponse<PageResponse<PromotionTargetResponse>> search(
            @RequestParam(required = false) UUID promotionId,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) Integer pageSize
    ) {
        Page<PromotionTargetResponse> result = service.search(new PromotionTargetSearchRequest(
                promotionId, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }
}
