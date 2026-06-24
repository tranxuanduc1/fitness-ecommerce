package com.duc.commerce_core_service.promotion.controller.admin;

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
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/promotions")
public class AdminPromotionController {

    private final PromotionService service;

    public AdminPromotionController(PromotionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PROMOTION_CREATE')")
    public ApiResponse<PromotionResponse> createPromotionForAdmin(@Valid @RequestBody CreatePromotionRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PROMOTION_READ')")
    public ApiResponse<PromotionResponse> getPromotionForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/code/{promotionCode}")
    @PreAuthorize("hasAuthority('PROMOTION_READ')")
    public ApiResponse<PromotionResponse> getPromotionByCodeForAdmin(@PathVariable String promotionCode) {
        return ApiResponse.success(service.getResponseByCode(promotionCode));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PROMOTION_READ')")
    public ApiResponse<PageResponse<PromotionResponse>> searchPromotionsForAdmin(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) PromotionStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<PromotionResponse> result = service.search(new PromotionSearchRequest(keyword, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('PROMOTION_UPDATE')")
    public ApiResponse<PromotionResponse> updatePromotionForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePromotionRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('PROMOTION_UPDATE')")
    public ApiResponse<PromotionResponse> updatePromotionStatusForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePromotionStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PROMOTION_DELETE')")
    public void deletePromotionForAdmin(@PathVariable UUID id) {
        service.delete(id);
    }
}
