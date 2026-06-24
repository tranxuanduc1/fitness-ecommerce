package com.duc.commerce_core_service.integration.dto;

import com.duc.commerce_core_service.product.enums.ProductType;

import java.util.List;
import java.util.UUID;

public record SyncProductFromD365Request(
        String productCode,
        String name,
        String brand,
        UUID categoryId,
        String externalProductId,
        Boolean sellable,
        ProductType productType,
        List<D365SyncSkuRequest> skus
) {
}
