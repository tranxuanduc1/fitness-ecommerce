package com.duc.commerce_core_service.inventory.repository;

import com.duc.commerce_core_service.inventory.entity.StockReservation;
import com.duc.commerce_core_service.inventory.enums.StockReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface StockReservationRepository extends JpaRepository<StockReservation, UUID> {

    List<StockReservation> findByCheckoutSessionId(UUID checkoutSessionId);

    @Query("""
            SELECT COALESCE(SUM(r.quantity), 0)
            FROM StockReservation r
            WHERE r.sku.id = :skuId
              AND r.status = com.duc.commerce_core_service.inventory.enums.StockReservationStatus.ACTIVE
              AND r.reservedUntil > :now
            """)
    int sumActiveQuantityBySkuId(@Param("skuId") UUID skuId, @Param("now") OffsetDateTime now);

    @Query("""
            SELECT r
            FROM StockReservation r
            WHERE r.status = :status
              AND r.reservedUntil <= :now
            """)
    List<StockReservation> findExpiredActiveReservations(
            @Param("status") StockReservationStatus status,
            @Param("now") OffsetDateTime now
    );
}
