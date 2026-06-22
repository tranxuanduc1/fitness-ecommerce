package com.duc.commerce_core_service.product.repository;

import com.duc.commerce_core_service.product.entity.Sku;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SkuRepository extends JpaRepository<Sku, UUID> {

    Optional<Sku> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Sku> findBySkuCodeAndDeletedAtIsNull(String skuCode);

    Optional<Sku> findByBarcodeAndDeletedAtIsNull(String barcode);

    boolean existsBySkuCodeAndDeletedAtIsNull(String skuCode);

    Page<Sku> findByDeletedAtIsNull(Pageable pageable);

    List<Sku> findByProductIdAndDeletedAtIsNull(UUID productId);

    Page<Sku> findByProductIdAndDeletedAtIsNull(UUID productId, Pageable pageable);

    Page<Sku> findByStatusAndDeletedAtIsNull(SkuStatus status, Pageable pageable);

    Page<Sku> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name, Pageable pageable);
}
