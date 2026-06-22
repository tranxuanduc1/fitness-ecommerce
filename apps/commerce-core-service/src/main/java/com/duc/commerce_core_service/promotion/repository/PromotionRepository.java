package com.duc.commerce_core_service.promotion.repository;

import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PromotionRepository extends JpaRepository<Promotion, UUID> {

    Optional<Promotion> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Promotion> findByPromotionCodeAndDeletedAtIsNull(String promotionCode);

    boolean existsByPromotionCodeAndDeletedAtIsNull(String promotionCode);

    Page<Promotion> findByDeletedAtIsNull(Pageable pageable);

    Page<Promotion> findByStatusAndDeletedAtIsNull(PromotionStatus status, Pageable pageable);

    Page<Promotion> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name, Pageable pageable);
}
