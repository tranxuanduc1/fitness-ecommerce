package com.duc.commerce_core_service.product.mapper;

import com.duc.commerce_core_service.product.dto.request.CreateSkuRequest;
import com.duc.commerce_core_service.product.dto.request.UpdateSkuRequest;
import com.duc.commerce_core_service.product.dto.response.PriceSummaryResponse;
import com.duc.commerce_core_service.product.dto.response.SkuResponse;
import com.duc.commerce_core_service.product.dto.response.SkuWithPriceResponse;
import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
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
        applyPrice(
                sku,
                request.currency(),
                request.basePrice(),
                request.salePrice(),
                request.effectiveFrom(),
                request.effectiveTo(),
                request.source()
        );
        return sku;
    }

    public void updateEntity(Sku sku, UpdateSkuRequest request) {
        apply(sku, request.barcode(), request.name(), request.color(), request.size());
        if (request.sellable() != null) {
            sku.setSellable(request.sellable());
        }
        applyPrice(
                sku,
                request.currency(),
                request.basePrice(),
                request.salePrice(),
                request.effectiveFrom(),
                request.effectiveTo(),
                request.source()
        );
    }

    public SkuResponse toResponse(Sku sku, BigDecimal currentPrice) {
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
                sku.getCurrency(),
                sku.getBasePrice(),
                sku.getSalePrice(),
                currentPrice,
                sku.getEffectiveFrom(),
                sku.getEffectiveTo(),
                sku.getPriceSource(),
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
            Sku sku,
            BigDecimal currentSalePrice,
            BigDecimal currentPrice
    ) {
        if (sku == null || sku.getBasePrice() == null) {
            return null;
        }

        return new PriceSummaryResponse(
                sku.getCurrency(),
                sku.getBasePrice(),
                currentSalePrice,
                currentPrice,
                sku.getEffectiveFrom(),
                sku.getEffectiveTo(),
                sku.getPriceSource()
        );
    }

    private void apply(Sku sku, String barcode, String name, String color, String size) {
        sku.setBarcode(barcode);
        sku.setName(name);
        sku.setColor(color);
        sku.setSize(size);
    }

    private void applyPrice(
            Sku sku,
            CurrencyCode currency,
            java.math.BigDecimal basePrice,
            java.math.BigDecimal salePrice,
            java.time.OffsetDateTime effectiveFrom,
            java.time.OffsetDateTime effectiveTo,
            PriceSource source
    ) {
        if (currency != null) {
            sku.setCurrency(currency);
        } else if (sku.getCurrency() == null) {
            sku.setCurrency(CurrencyCode.VND);
        }
        if (basePrice != null) {
            sku.setBasePrice(basePrice);
        }
        sku.setSalePrice(salePrice);
        sku.setEffectiveFrom(effectiveFrom);
        sku.setEffectiveTo(effectiveTo);
        if (source != null) {
            sku.setPriceSource(source);
        } else if (sku.getPriceSource() == null) {
            sku.setPriceSource(PriceSource.MANUAL);
        }
    }
}
