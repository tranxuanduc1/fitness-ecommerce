package com.duc.commerce_core_service.pricing.repository;

import com.duc.commerce_core_service.pricing.entity.Price;
import com.duc.commerce_core_service.pricing.enums.CurrencyCode;
import com.duc.commerce_core_service.pricing.enums.PriceSource;
import com.duc.commerce_core_service.pricing.enums.PriceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PriceRepository extends JpaRepository<Price, UUID> {

    List<Price> findBySkuId(UUID skuId);

    List<Price> findBySkuIdAndStatus(UUID skuId, PriceStatus status);

    Page<Price> findByStatus(PriceStatus status, Pageable pageable);

    Page<Price> findByCurrency(CurrencyCode currency, Pageable pageable);

    Page<Price> findBySource(PriceSource source, Pageable pageable);
}
