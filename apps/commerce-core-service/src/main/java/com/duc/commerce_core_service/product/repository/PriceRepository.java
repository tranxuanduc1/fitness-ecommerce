package com.duc.commerce_core_service.product.repository;

import com.duc.commerce_core_service.product.entity.Price;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PriceRepository extends JpaRepository<Price, UUID> {

    boolean existsBySkuIdAndCurrencyAndBasePriceAndSalePriceAndEffectiveFromAndEffectiveToAndSource(
            UUID skuId,
            CurrencyCode currency,
            BigDecimal basePrice,
            BigDecimal salePrice,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo,
            PriceSource source
    );

    Optional<Price> findTopBySkuIdOrderByEffectiveFromDescUpdatedAtDescCreatedAtDesc(UUID skuId);

    List<Price> findBySkuIdOrderByEffectiveFromDescCreatedAtDesc(UUID skuId);
}
