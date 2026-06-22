package com.duc.commerce_core_service.product.mapper;

import com.duc.commerce_core_service.product.dto.request.CreateSkuRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateSkuRequest;
import com.duc.commerce_core_service.product.dto.response.SkuResponse;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import org.springframework.stereotype.Component;

@Component
public class SkuMapper {

    public Sku toEntity(CreateSkuRequest request, ProductCommercial product) {
        Sku sku = new Sku();
        sku.setProduct(product);
        sku.setSkuCode(request.skuCode());
        sku.setStatus(SkuStatus.ACTIVE);
        sku.setSellable(request.sellable() == null || request.sellable());
        apply(sku, request.barcode(), request.name(), request.color(), request.size());
        return sku;
    }

    public void updateEntity(Sku sku, UpdateSkuRequest request) {
        apply(sku, request.barcode(), request.name(), request.color(), request.size());
        if (request.sellable() != null) {
            sku.setSellable(request.sellable());
        }
    }

    public SkuResponse toResponse(Sku sku) {
        return new SkuResponse(
                sku.getId(),
                sku.getProduct().getId(),
                sku.getSkuCode(),
                sku.getBarcode(),
                sku.getName(),
                sku.getColor(),
                sku.getSize(),
                sku.getStatus(),
                sku.getSellable(),
                sku.getCreatedAt(),
                sku.getUpdatedAt()
        );
    }

    private void apply(Sku sku, String barcode, String name, String color, String size) {
        sku.setBarcode(barcode);
        sku.setName(name);
        sku.setColor(color);
        sku.setSize(size);
    }
}
