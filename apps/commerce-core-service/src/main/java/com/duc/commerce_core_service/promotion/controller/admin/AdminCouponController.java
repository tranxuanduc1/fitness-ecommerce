package com.duc.commerce_core_service.promotion.controller.admin;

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
@RequestMapping("/api/v1/admin/commerce/coupons")
public class AdminCouponController {

    private final CouponService service;

    public AdminCouponController(CouponService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('COUPON_CREATE')")
    public ApiResponse<CouponResponse> createCouponForAdmin(@Valid @RequestBody CreateCouponRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('COUPON_READ')")
    public ApiResponse<CouponResponse> getCouponForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/code/{couponCode}")
    @PreAuthorize("hasAuthority('COUPON_READ')")
    public ApiResponse<CouponResponse> getCouponByCodeForAdmin(@PathVariable String couponCode) {
        return ApiResponse.success(service.getResponseByCode(couponCode));
    }

    @GetMapping("/promotion/{promotionId}")
    @PreAuthorize("hasAuthority('COUPON_READ')")
    public ApiResponse<List<CouponResponse>> listCouponsByPromotionForAdmin(@PathVariable UUID promotionId) {
        return ApiResponse.success(service.listResponseByPromotion(promotionId));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('COUPON_READ')")
    public ApiResponse<PageResponse<CouponResponse>> searchCouponsForAdmin(
            @RequestParam(required = false) UUID promotionId,
            @RequestParam(required = false) CouponStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CouponResponse> result = service.search(new CouponSearchRequest(promotionId, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('COUPON_UPDATE')")
    public ApiResponse<CouponResponse> updateCouponForAdmin(@PathVariable UUID id, @Valid @RequestBody UpdateCouponRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('COUPON_UPDATE')")
    public ApiResponse<CouponResponse> updateCouponStatusForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCouponStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @PatchMapping("/{id}/used-count")
    @PreAuthorize("hasAuthority('COUPON_UPDATE')")
    public ApiResponse<CouponResponse> increaseCouponUsedCountForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.increaseUsedCountResponse(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('COUPON_DELETE')")
    public void deleteCouponForAdmin(@PathVariable UUID id) {
        service.delete(id);
    }
}
