package com.duc.commerce_core_service.pricing.dto.request;

import com.duc.commerce_core_service.pricing.enums.CurrencyCode;
import com.duc.commerce_core_service.pricing.enums.PriceSource;
import com.duc.commerce_core_service.pricing.enums.PriceStatus;

public record PriceSearchRequest(
        PriceStatus status,
        CurrencyCode currency,
        PriceSource source,
        Integer page,
        Integer pageSize
) {
}
