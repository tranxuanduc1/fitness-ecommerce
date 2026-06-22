package com.duc.commerce_core_service.inventory.dto.request;

import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;

import java.util.UUID;

public record VirtualStockRuleSearchRequest(
        UUID skuId,
        String ruleName,
        VirtualStockRuleStatus status,
        Integer page,
        Integer pageSize
) {
}
