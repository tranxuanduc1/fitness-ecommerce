package com.duc.commerce_core_service.pricing.mapper;

import com.duc.commerce_core_service.pricing.dto.request.CreatePriceRequest;
import com.duc.commerce_core_service.pricing.dto.request.UpdatePriceRequest;
import com.duc.commerce_core_service.pricing.dto.response.PriceResponse;
import com.duc.commerce_core_service.pricing.entity.Price;
import com.duc.commerce_core_service.pricing.enums.CurrencyCode;
import com.duc.commerce_core_service.pricing.enums.PriceSource;
import com.duc.commerce_core_service.pricing.enums.PriceStatus;
import com.duc.commerce_core_service.product.entity.Sku;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class PriceMapper {

    public Price toEntity(CreatePriceRequest request, Sku sku) {
        Price price = new Price();
        price.setSku(sku);
        apply(price, request.currency(), request.basePrice(), request.salePrice(), request.effectiveFrom(),
                request.effectiveTo(), request.source(), request.status());
        return price;
    }

    public void updateEntity(Price price, UpdatePriceRequest request, Sku sku) {
        price.setSku(sku);
        apply(price, request.currency(), request.basePrice(), request.salePrice(), request.effectiveFrom(),
                request.effectiveTo(), request.source(), request.status());
    }

    public PriceResponse toResponse(Price price) {
        return new PriceResponse(
                price.getId(),
                price.getSku().getId(),
                price.getCurrency(),
                price.getBasePrice(),
                price.getSalePrice(),
                price.getEffectiveFrom(),
                price.getEffectiveTo(),
                price.getSource(),
                price.getStatus(),
                price.getCreatedAt(),
                price.getUpdatedAt()
        );
    }

    private void apply(Price price, CurrencyCode currency, java.math.BigDecimal basePrice,
                       java.math.BigDecimal salePrice, OffsetDateTime effectiveFrom,
                       OffsetDateTime effectiveTo, PriceSource source, PriceStatus status) {
        price.setCurrency(currency == null ? CurrencyCode.VND : currency);
        price.setBasePrice(basePrice);
        price.setSalePrice(salePrice);
        price.setEffectiveFrom(effectiveFrom == null ? OffsetDateTime.now() : effectiveFrom);
        price.setEffectiveTo(effectiveTo);
        price.setSource(source == null ? PriceSource.MANUAL : source);
        price.setStatus(status == null ? PriceStatus.ACTIVE : status);
    }
}
