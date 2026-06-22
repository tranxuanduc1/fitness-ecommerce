package com.duc.commerce_core_service.product.repository;

import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProductCommercialRepository extends JpaRepository<ProductCommercial, UUID> {

    boolean existsByProductCodeAndDeletedAtIsNull(String productCode);

    Optional<ProductCommercial> findByIdAndDeletedAtIsNull(UUID id);

    Optional<ProductCommercial> findByProductCodeAndDeletedAtIsNull(String productCode);

    Page<ProductCommercial> findByDeletedAtIsNull(Pageable pageable);

    Page<ProductCommercial> findByStatusAndDeletedAtIsNull(
            ProductCommercialStatus status,
            Pageable pageable
    );

    Page<ProductCommercial> findByBrandContainingIgnoreCaseAndDeletedAtIsNull(
            String brand,
            Pageable pageable
    );

    Page<ProductCommercial> findByProductCodeContainingIgnoreCaseAndDeletedAtIsNull(
            String productCode,
            Pageable pageable
    );
    @Query("""
            SELECT p
            FROM ProductCommercial p
            WHERE p.deletedAt IS NULL
              AND (:status IS NULL OR p.status = :status)
              AND (:brand IS NULL OR :brand = '' OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :brand, '%')))
              AND (:categoryId IS NULL OR p.categoryId = :categoryId)
              AND (
                    :keyword IS NULL OR :keyword = ''
                    OR LOWER(p.productCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                    OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    Page<ProductCommercial> search(
            @Param("keyword") String keyword,
            @Param("brand") String brand,
            @Param("categoryId") UUID categoryId,
            @Param("status") ProductCommercialStatus status,
            Pageable pageable
    );
}
