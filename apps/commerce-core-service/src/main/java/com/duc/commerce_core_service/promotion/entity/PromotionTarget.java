package com.duc.commerce_core_service.promotion.entity;

import com.duc.commerce_core_service.common.entity.BaseEntity;
import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(
    name = "promotion_targets",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_promotion_targets_promotion_scope_target", columnNames = {"promotion_id", "target_scope", "target_id"})
    }
)
public class PromotionTarget extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "promotion_id", nullable = false)
    private Promotion promotion;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_scope", nullable = false, length = 50)
    private PromotionTargetScope targetScope;

    @Column(name = "target_id")
    private UUID targetId;

}
