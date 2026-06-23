package com.duc.commerce_core_service.product.controller.customer;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.product.dto.request.ProductCommercialSearchRequest;
import com.duc.commerce_core_service.product.dto.response.ProductCommercialResponse;
import com.duc.commerce_core_service.product.dto.response.ProductDetailResponse;
import com.duc.commerce_core_service.product.dto.response.ProductListResponse;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import com.duc.commerce_core_service.product.service.ProductCommercialService;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/customer/commerce/products")
public class ProductCatalogController {

    private final ProductCommercialService service;

    public ProductCatalogController(ProductCommercialService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResponse<ProductListResponse>> searchCatalogProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<ProductListResponse> result = service.searchCatalogProducts(new ProductCommercialSearchRequest(
                keyword,
                brand,
                categoryId,
                ProductCommercialStatus.ACTIVE,
                page,
                pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductDetailResponse> getCatalogProductDetail(@PathVariable UUID id) {
        return ApiResponse.success(service.getCatalogProductDetail(id));
    }

    @GetMapping("/code/{productCode}")
    public ApiResponse<ProductCommercialResponse> getCatalogProductByCode(@PathVariable String productCode) {
        return ApiResponse.success(service.getCatalogProductByCode(productCode));
    }
}
