package com.duc.commerce_core_service.promotion.controller.admin;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.promotion.dto.request.CouponUsageSearchRequest;
import com.duc.commerce_core_service.promotion.dto.request.RecordCouponUsageRequest;
import com.duc.commerce_core_service.promotion.dto.response.CouponUsageResponse;
import com.duc.commerce_core_service.promotion.service.CouponUsageService;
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
@RequestMapping("/api/v1/admin/commerce/coupon-usages")
public class AdminCouponUsageController {

    private final CouponUsageService service;

    public AdminCouponUsageController(CouponUsageService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CouponUsageResponse> recordCouponUsageForAdmin(@Valid @RequestBody RecordCouponUsageRequest request) {
        return ApiResponse.success(service.recordUsage(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CouponUsageResponse> getCouponUsageForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/coupon/{couponId}")
    public ApiResponse<List<CouponUsageResponse>> listCouponUsagesByCouponForAdmin(@PathVariable UUID couponId) {
        return ApiResponse.success(service.listResponseByCoupon(couponId));
    }

    @GetMapping
    public ApiResponse<PageResponse<CouponUsageResponse>> searchCouponUsagesForAdmin(
            @RequestParam(required = false) UUID couponId,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) UUID cartId,
            @RequestParam(required = false) UUID checkoutSessionId,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CouponUsageResponse> result = service.search(new CouponUsageSearchRequest(
                couponId, customerId, cartId, checkoutSessionId, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }
}
