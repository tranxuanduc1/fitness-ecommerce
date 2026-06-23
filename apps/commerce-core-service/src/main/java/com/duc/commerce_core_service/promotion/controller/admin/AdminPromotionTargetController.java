package com.duc.commerce_core_service.promotion.controller.admin;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.promotion.dto.request.CreatePromotionTargetRequest;
import com.duc.commerce_core_service.promotion.dto.request.PromotionTargetSearchRequest;
import com.duc.commerce_core_service.promotion.dto.response.PromotionTargetResponse;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import com.duc.commerce_core_service.promotion.service.PromotionTargetService;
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
@RequestMapping("/api/v1/admin/commerce/promotion-targets")
public class AdminPromotionTargetController {

    private final PromotionTargetService service;

    public AdminPromotionTargetController(PromotionTargetService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PromotionTargetResponse> createPromotionTargetForAdmin(@Valid @RequestBody CreatePromotionTargetRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<PromotionTargetResponse> getPromotionTargetForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/promotion/{promotionId}")
    public ApiResponse<List<PromotionTargetResponse>> listPromotionTargetsByPromotionForAdmin(@PathVariable UUID promotionId) {
        return ApiResponse.success(service.listResponseByPromotion(promotionId));
    }

    @GetMapping("/target")
    public ApiResponse<List<PromotionTargetResponse>> listPromotionTargetsByTargetForAdmin(
            @RequestParam PromotionTargetScope targetScope,
            @RequestParam(required = false) UUID targetId
    ) {
        return ApiResponse.success(service.listResponseByTarget(targetScope, targetId));
    }

    @GetMapping
    public ApiResponse<PageResponse<PromotionTargetResponse>> searchPromotionTargetsForAdmin(
            @RequestParam(required = false) UUID promotionId,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<PromotionTargetResponse> result = service.search(new PromotionTargetSearchRequest(
                promotionId, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }
}
