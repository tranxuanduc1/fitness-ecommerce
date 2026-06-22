package com.duc.commerce_core_service.inventory.repository;

import com.duc.commerce_core_service.inventory.entity.VirtualStockRule;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VirtualStockRuleRepository extends JpaRepository<VirtualStockRule, UUID> {

    Optional<VirtualStockRule> findByIdAndDeletedAtIsNull(UUID id);

    Page<VirtualStockRule> findByDeletedAtIsNull(Pageable pageable);

    List<VirtualStockRule> findBySkuIdAndDeletedAtIsNull(UUID skuId);

    Page<VirtualStockRule> findBySkuIdAndDeletedAtIsNull(UUID skuId, Pageable pageable);

    Page<VirtualStockRule> findByStatusAndDeletedAtIsNull(VirtualStockRuleStatus status, Pageable pageable);

    Page<VirtualStockRule> findByRuleNameContainingIgnoreCaseAndDeletedAtIsNull(String ruleName, Pageable pageable);

    @Query("""
            SELECT r
            FROM VirtualStockRule r
            WHERE r.deletedAt IS NULL
              AND (:skuId IS NULL OR r.sku.id = :skuId)
              AND (:status IS NULL OR r.status = :status)
              AND (
                    :ruleName IS NULL OR :ruleName = ''
                    OR LOWER(r.ruleName) LIKE LOWER(CONCAT('%', :ruleName, '%'))
              )
            """)
    Page<VirtualStockRule> search(
            @Param("skuId") UUID skuId,
            @Param("ruleName") String ruleName,
            @Param("status") VirtualStockRuleStatus status,
            Pageable pageable
    );
}
