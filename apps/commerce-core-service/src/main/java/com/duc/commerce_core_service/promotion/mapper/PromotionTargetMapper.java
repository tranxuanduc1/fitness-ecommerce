package com.duc.commerce_core_service.promotion.mapper;

import com.duc.commerce_core_service.promotion.dto.request.CreatePromotionTargetRequest;
import com.duc.commerce_core_service.promotion.dto.response.PromotionTargetResponse;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.entity.PromotionTarget;
import org.springframework.stereotype.Component;

@Component
public class PromotionTargetMapper {

    public PromotionTarget toEntity(CreatePromotionTargetRequest request, Promotion promotion) {
        PromotionTarget target = new PromotionTarget();
        target.setPromotion(promotion);
        target.setTargetScope(request.targetScope());
        target.setTargetId(request.targetId());
        return target;
    }

    public PromotionTargetResponse toResponse(PromotionTarget target) {
        return new PromotionTargetResponse(
                target.getId(),
                target.getPromotion().getId(),
                target.getTargetScope(),
                target.getTargetId(),
                target.getCreatedAt(),
                target.getUpdatedAt()
        );
    }
}
