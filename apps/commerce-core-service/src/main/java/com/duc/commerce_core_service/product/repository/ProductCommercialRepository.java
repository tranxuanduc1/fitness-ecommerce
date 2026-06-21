package com.duc.commerce_core_service.product.repository;

import com.duc.commerce_core_service.product.entity.ProductCommercial;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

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
}