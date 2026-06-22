package com.duc.commerce_core_service.inventory.repository;

import com.duc.commerce_core_service.inventory.entity.VirtualStockRule;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
