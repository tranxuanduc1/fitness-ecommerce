package com.duc.commerce_core_service.inventory.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateVirtualStockRuleRequest(
        @NotNull(message = "SKU id is required")
        UUID skuId,

        @NotBlank(message = "Rule name is required")
        String ruleName,

        @Min(value = 0, message = "Safety stock must be zero or greater")
        Integer safetyStock,

        @Min(value = 0, message = "Campaign reserved stock must be zero or greater")
        Integer campaignReservedStock,

        @Min(value = 0, message = "Max sellable stock must be zero or greater")
        Integer maxSellableStock,

        OffsetDateTime startsAt,
        OffsetDateTime endsAt
) {
}
