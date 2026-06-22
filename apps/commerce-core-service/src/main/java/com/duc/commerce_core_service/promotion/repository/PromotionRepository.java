package com.duc.commerce_core_service.promotion.repository;

import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PromotionRepository extends JpaRepository<Promotion, UUID> {

    Optional<Promotion> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Promotion> findByPromotionCodeAndDeletedAtIsNull(String promotionCode);

    boolean existsByPromotionCodeAndDeletedAtIsNull(String promotionCode);

    Page<Promotion> findByDeletedAtIsNull(Pageable pageable);

    Page<Promotion> findByStatusAndDeletedAtIsNull(PromotionStatus status, Pageable pageable);

    Page<Promotion> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name, Pageable pageable);

    @Query("""
            SELECT p
            FROM Promotion p
            WHERE p.deletedAt IS NULL
              AND (:status IS NULL OR p.status = :status)
              AND (
                    :keyword IS NULL OR :keyword = ''
                    OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    Page<Promotion> search(
            @Param("keyword") String keyword,
            @Param("status") PromotionStatus status,
            Pageable pageable
    );
}
