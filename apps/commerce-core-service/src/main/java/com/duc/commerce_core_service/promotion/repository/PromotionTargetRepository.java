package com.duc.commerce_core_service.promotion.repository;

import com.duc.commerce_core_service.promotion.entity.PromotionTarget;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PromotionTargetRepository extends JpaRepository<PromotionTarget, UUID> {

    List<PromotionTarget> findByPromotionId(UUID promotionId);

    Page<PromotionTarget> findByPromotionId(UUID promotionId, Pageable pageable);

    List<PromotionTarget> findByTargetScopeAndTargetId(PromotionTargetScope targetScope, UUID targetId);

    Optional<PromotionTarget> findByPromotionIdAndTargetScopeAndTargetId(
            UUID promotionId,
            PromotionTargetScope targetScope,
            UUID targetId
    );

    boolean existsByPromotionIdAndTargetScopeAndTargetId(
            UUID promotionId,
            PromotionTargetScope targetScope,
            UUID targetId
    );
}
