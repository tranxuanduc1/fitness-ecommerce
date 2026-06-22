package com.duc.commerce_core_service.promotion.mapper;

import com.duc.commerce_core_service.promotion.dto.request.CreatePromotionRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdatePromotionRequest;
import com.duc.commerce_core_service.promotion.dto.response.PromotionResponse;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class PromotionMapper {

    public Promotion toEntity(CreatePromotionRequest request) {
        Promotion promotion = new Promotion();
        promotion.setPromotionCode(request.promotionCode());
        promotion.setStatus(PromotionStatus.ACTIVE);
        apply(promotion, request.name(), request.description(), request.discountType(), request.discountValue(),
                request.maxDiscountAmount(), request.minOrderAmount(), request.startsAt(), request.endsAt());
        return promotion;
    }

    public void updateEntity(Promotion promotion, UpdatePromotionRequest request) {
        apply(promotion, request.name(), request.description(), request.discountType(), request.discountValue(),
                request.maxDiscountAmount(), request.minOrderAmount(), request.startsAt(), request.endsAt());
    }

    public PromotionResponse toResponse(Promotion promotion) {
        return new PromotionResponse(
                promotion.getId(),
                promotion.getPromotionCode(),
                promotion.getName(),
                promotion.getDescription(),
                promotion.getDiscountType(),
                promotion.getDiscountValue(),
                promotion.getMaxDiscountAmount(),
                promotion.getMinOrderAmount(),
                promotion.getStartsAt(),
                promotion.getEndsAt(),
                promotion.getStatus(),
                promotion.getCreatedAt(),
                promotion.getUpdatedAt()
        );
    }

    private void apply(Promotion promotion, String name, String description,
                       com.duc.commerce_core_service.promotion.enums.DiscountType discountType,
                       java.math.BigDecimal discountValue, java.math.BigDecimal maxDiscountAmount,
                       java.math.BigDecimal minOrderAmount, OffsetDateTime startsAt, OffsetDateTime endsAt) {
        promotion.setName(name);
        promotion.setDescription(description);
        promotion.setDiscountType(discountType);
        promotion.setDiscountValue(discountValue);
        promotion.setMaxDiscountAmount(maxDiscountAmount);
        promotion.setMinOrderAmount(minOrderAmount);
        promotion.setStartsAt(startsAt == null ? OffsetDateTime.now() : startsAt);
        promotion.setEndsAt(endsAt);
    }
}
