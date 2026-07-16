package com.duc.commerce_core_service.product.controller.admin;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.product.dto.request.CreateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.request.ProductCommercialSearchRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateProductCommercialRequest;
import com.duc.commerce_core_service.product.dto.response.ProductCommercialResponse;
import com.duc.commerce_core_service.product.dto.response.ProductDetailResponse;
import com.duc.commerce_core_service.product.dto.response.ProductListResponse;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.service.ProductCommercialService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/products-commercial")
public class AdminProductCommercialController {
    private static final Logger log = LoggerFactory.getLogger(AdminProductCommercialController.class);
    private final ProductCommercialService service;

    public AdminProductCommercialController(ProductCommercialService service) {
        this.service = service;
    }

    /**
     * Create product commercial master.
     *
     * Example:
     * POST /api/v1/admin/commerce/products-commercial
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PRODUCT_COMMERCIAL_CREATE')")
    public ApiResponse<ProductCommercialResponse> createProductForAdmin(
            @Valid @RequestBody CreateProductCommercialRequest request
    ) {
        log.info("Creating product commercial: {}", request);
        ProductCommercialResponse response = service.create(request);
        return ApiResponse.success(response);
    }

    /**
     * Search/list products commercial.
     *
     * Example:
     * GET /api/v1/admin/commerce/products-commercial?page=1&page_size=20
     * GET /api/v1/admin/commerce/products-commercial?keyword=KS-GM
     * GET /api/v1/admin/commerce/products-commercial?brand=Fitness
     * GET /api/v1/admin/commerce/products-commercial?status=ACTIVE
     */
    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCT_COMMERCIAL_READ')")
    public ApiResponse<PageResponse<ProductListResponse>> searchProductsForAdmin(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) ProductCommercialStatus status,

            @RequestParam(defaultValue = "1")
            @Min(value = 1, message = "page must be greater than or equal to 1")
            Integer page,

            @RequestParam(name = "page_size", required = false)
            @Min(value = 1, message = "page_size must be greater than or equal to 1")
            Integer pageSize
    ) {
        ProductCommercialSearchRequest request = new ProductCommercialSearchRequest(
                keyword,
                brand,
                categoryId,
                status,
                page,
                pageSize
        );

        Page<ProductListResponse> result = service.search(request);

        return ApiResponse.success(PageResponse.from(result));
    }

    /**
     * Get product commercial by id.
     *
     * Example:
     * GET /api/v1/admin/commerce/products-commercial/018fdc2a-...
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCT_COMMERCIAL_READ')")
    public ApiResponse<ProductDetailResponse> getProductDetailForAdmin(
            @PathVariable UUID id
    ) {
        ProductDetailResponse response = service.getDetailById(id);
        return ApiResponse.success(response);
    }

    /**
     * Get product commercial by product code.
     *
     * Example:
     * GET /api/v1/admin/commerce/products-commercial/code/KS-GM-G99
     */
    @GetMapping("/code/{productCode}")
    @PreAuthorize("hasAuthority('PRODUCT_COMMERCIAL_READ')")
    public ApiResponse<ProductCommercialResponse> getProductByCodeForAdmin(
            @PathVariable String productCode
    ) {
        ProductCommercialResponse response = service.getByProductCode(productCode);
        return ApiResponse.success(response);
    }

    /**
     * Update product commercial basic info.
     *
     * Không cho update productCode ở API này.
     * Vì productCode là business identifier, sau này còn dùng mapping với SKU/CMS và hệ thống khác.
     *
     * Example:
     * PATCH /api/v1/admin/commerce/products-commercial/{id}
     */
    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCT_COMMERCIAL_UPDATE')")
    public ApiResponse<ProductCommercialResponse> updateProductForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductCommercialRequest request
    ) {
        ProductCommercialResponse response = service.update(id, request);
        return ApiResponse.success(response);
    }

    /**
     * Activate product commercial.
     *
     * Example:
     * PATCH /api/v1/admin/commerce/products-commercial/{id}/activate
     */
    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('PRODUCT_COMMERCIAL_UPDATE')")
    public ApiResponse<ProductCommercialResponse> activateProductForAdmin(
            @PathVariable UUID id
    ) {
        ProductCommercialResponse response = service.activate(id);
        return ApiResponse.success(response);
    }

    /**
     * Deactivate product commercial.
     *
     * Example:
     * PATCH /api/v1/admin/commerce/products-commercial/{id}/deactivate
     */
    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('PRODUCT_COMMERCIAL_UPDATE')")
    public ApiResponse<ProductCommercialResponse> deactivateProductForAdmin(
            @PathVariable UUID id
    ) {
        ProductCommercialResponse response = service.deactivate(id);
        return ApiResponse.success(response);
    }

    /**
     * Soft delete product commercial.
     *
     * Example:
     * DELETE /api/v1/admin/commerce/products-commercial/{id}
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PRODUCT_COMMERCIAL_DELETE')")
    public void deleteProductForAdmin(
            @PathVariable UUID id
    ) {
        service.delete(id);
    }
}
