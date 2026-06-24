package com.duc.commerce_core_service.product.repository;

import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SkuRepository extends JpaRepository<Sku, UUID> {

    Optional<Sku> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Sku> findBySkuCodeAndDeletedAtIsNull(String skuCode);

    Optional<Sku> findBySkuCode(String skuCode);

    Optional<Sku> findByBarcodeAndDeletedAtIsNull(String barcode);

    boolean existsBySkuCodeAndDeletedAtIsNull(String skuCode);

    Page<Sku> findByDeletedAtIsNull(Pageable pageable);

    List<Sku> findByProductIdAndDeletedAtIsNull(UUID productId);

    @Query("""
            SELECT s
            FROM Sku s
            WHERE s.product.id = :productId
              AND s.deletedAt IS NULL
              AND s.status = com.duc.commerce_core_service.product.enums.SkuStatus.ACTIVE
              AND s.sellable = true
              AND EXISTS (
                    SELECT 1
                    FROM Price p
                    WHERE p.sku = s
              )
            """)
    List<Sku> findPricedActiveSellableByProductId(@Param("productId") UUID productId);

    Page<Sku> findByProductIdAndDeletedAtIsNull(UUID productId, Pageable pageable);

    Page<Sku> findByStatusAndDeletedAtIsNull(SkuStatus status, Pageable pageable);

    Page<Sku> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name, Pageable pageable);

    @Query("""
            SELECT s
            FROM Sku s
            WHERE s.deletedAt IS NULL
              AND (:productId IS NULL OR s.product.id = :productId)
              AND (:status IS NULL OR s.status = :status)
              AND (
                    :keyword IS NULL OR :keyword = ''
                    OR LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    Page<Sku> search(
            @Param("productId") UUID productId,
            @Param("keyword") String keyword,
            @Param("status") SkuStatus status,
            Pageable pageable
    );
}
