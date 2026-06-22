package com.duc.commerce_core_service.inventory.dto.response;

import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record VirtualStockRuleResponse(
        UUID id,
        UUID skuId,
        String ruleName,
        Integer safetyStock,
        Integer campaignReservedStock,
        Integer maxSellableStock,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        VirtualStockRuleStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
