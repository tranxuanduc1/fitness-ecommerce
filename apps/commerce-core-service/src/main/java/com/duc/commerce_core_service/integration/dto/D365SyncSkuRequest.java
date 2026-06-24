package com.duc.commerce_core_service.integration.dto;

public record D365SyncSkuRequest(
        String skuCode,
        String barcode,
        String name,
        String color,
        String size,
        Boolean sellable
) {
}
