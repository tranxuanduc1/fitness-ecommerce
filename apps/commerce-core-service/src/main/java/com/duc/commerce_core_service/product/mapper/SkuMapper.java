package com.duc.commerce_core_service.product.mapper;

import com.duc.commerce_core_service.product.dto.request.CreateSkuRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateSkuRequest;
import com.duc.commerce_core_service.product.dto.response.PriceSummaryResponse;
import com.duc.commerce_core_service.product.dto.response.SkuResponse;
import com.duc.commerce_core_service.product.dto.response.SkuWithPriceResponse;
import com.duc.commerce_core_service.product.entity.Price;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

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

    public SkuResponse toResponse(Sku sku, PriceSummaryResponse price) {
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
                price == null ? null : price.currency(),
                price == null ? null : price.basePrice(),
                price == null ? null : price.salePrice(),
                price == null ? null : price.currentPrice(),
                price == null ? null : price.effectiveFrom(),
                price == null ? null : price.effectiveTo(),
                price == null ? null : price.source(),
                sku.getCreatedAt(),
                sku.getUpdatedAt()
        );
    }

    public SkuResponse toResponse(Sku sku) {
        return toResponse(sku, null);
    }

    public SkuWithPriceResponse toWithPriceResponse(Sku sku, PriceSummaryResponse price) {
        return new SkuWithPriceResponse(
                sku.getId(),
                sku.getProduct().getId(),
                sku.getSkuCode(),
                sku.getBarcode(),
                sku.getName(),
                sku.getColor(),
                sku.getSize(),
                sku.getStatus(),
                sku.getSellable(),
                price,
                sku.getCreatedAt(),
                sku.getUpdatedAt()
        );
    }

    public PriceSummaryResponse toPriceSummaryResponse(
            Price price,
            BigDecimal currentSalePrice,
            BigDecimal currentPrice
    ) {
        if (price == null || price.getBasePrice() == null) {
            return null;
        }

        return new PriceSummaryResponse(
                price.getCurrency(),
                price.getBasePrice(),
                currentSalePrice,
                currentPrice,
                price.getEffectiveFrom(),
                price.getEffectiveTo(),
                price.getSource()
        );
    }

    private void apply(Sku sku, String barcode, String name, String color, String size) {
        sku.setBarcode(barcode);
        sku.setName(name);
        sku.setColor(color);
        sku.setSize(size);
    }
}
