package com.duc.commerce_core_service.promotion.controller;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.promotion.dto.request.CouponSearchRequest;
import com.duc.commerce_core_service.promotion.dto.request.CreateCouponRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdateCouponRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdateCouponStatusRequest;
import com.duc.commerce_core_service.promotion.dto.response.CouponResponse;
import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import com.duc.commerce_core_service.promotion.service.CouponService;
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
@RequestMapping("/api/v1/commerce/coupons")
public class CouponController {

    private final CouponService service;

    public CouponController(CouponService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CouponResponse> create(@Valid @RequestBody CreateCouponRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CouponResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/code/{couponCode}")
    public ApiResponse<CouponResponse> getByCode(@PathVariable String couponCode) {
        return ApiResponse.success(service.getResponseByCode(couponCode));
    }

    @GetMapping("/promotion/{promotionId}")
    public ApiResponse<List<CouponResponse>> listByPromotion(@PathVariable UUID promotionId) {
        return ApiResponse.success(service.listResponseByPromotion(promotionId));
    }

    @GetMapping
    public ApiResponse<PageResponse<CouponResponse>> search(
            @RequestParam(required = false) UUID promotionId,
            @RequestParam(required = false) CouponStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) Integer pageSize
    ) {
        Page<CouponResponse> result = service.search(new CouponSearchRequest(promotionId, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<CouponResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateCouponRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<CouponResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCouponStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @PatchMapping("/{id}/used-count")
    public ApiResponse<CouponResponse> increaseUsedCount(@PathVariable UUID id) {
        return ApiResponse.success(service.increaseUsedCountResponse(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
