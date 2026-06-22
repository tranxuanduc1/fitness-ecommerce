package com.duc.commerce_core_service.inventory.mapper;

import com.duc.commerce_core_service.inventory.dto.request.CreateVirtualStockRuleRequest;
import com.duc.commerce_core_service.inventory.dto.request.UpdateVirtualStockRuleRequest;
import com.duc.commerce_core_service.inventory.dto.response.VirtualStockRuleResponse;
import com.duc.commerce_core_service.inventory.entity.VirtualStockRule;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import com.duc.commerce_core_service.product.entity.Sku;
import org.springframework.stereotype.Component;

@Component
public class VirtualStockRuleMapper {

    public VirtualStockRule toEntity(CreateVirtualStockRuleRequest request, Sku sku) {
        VirtualStockRule rule = new VirtualStockRule();
        rule.setSku(sku);
        rule.setStatus(VirtualStockRuleStatus.ACTIVE);
        updateFields(rule, request.ruleName(), request.safetyStock(), request.campaignReservedStock(),
                request.maxSellableStock(), request.startsAt(), request.endsAt());
        return rule;
    }

    public void updateEntity(VirtualStockRule rule, UpdateVirtualStockRuleRequest request, Sku sku) {
        rule.setSku(sku);
        updateFields(rule, request.ruleName(), request.safetyStock(), request.campaignReservedStock(),
                request.maxSellableStock(), request.startsAt(), request.endsAt());
    }

    public VirtualStockRuleResponse toResponse(VirtualStockRule rule) {
        return new VirtualStockRuleResponse(
                rule.getId(),
                rule.getSku().getId(),
                rule.getRuleName(),
                rule.getSafetyStock(),
                rule.getCampaignReservedStock(),
                rule.getMaxSellableStock(),
                rule.getStartsAt(),
                rule.getEndsAt(),
                rule.getStatus(),
                rule.getCreatedAt(),
                rule.getUpdatedAt()
        );
    }

    private void updateFields(VirtualStockRule rule, String ruleName, Integer safetyStock,
                              Integer campaignReservedStock, Integer maxSellableStock,
                              java.time.OffsetDateTime startsAt, java.time.OffsetDateTime endsAt) {
        rule.setRuleName(ruleName);
        rule.setSafetyStock(safetyStock == null ? 0 : safetyStock);
        rule.setCampaignReservedStock(campaignReservedStock == null ? 0 : campaignReservedStock);
        rule.setMaxSellableStock(maxSellableStock);
        rule.setStartsAt(startsAt);
        rule.setEndsAt(endsAt);
    }
}
