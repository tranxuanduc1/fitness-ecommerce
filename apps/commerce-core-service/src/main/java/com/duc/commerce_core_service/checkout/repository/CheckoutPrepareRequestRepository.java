package com.duc.commerce_core_service.checkout.repository;

import com.duc.commerce_core_service.checkout.entity.CheckoutPrepareRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CheckoutPrepareRequestRepository extends JpaRepository<CheckoutPrepareRequest, String> {

    @Modifying
    @Query(value = """
            INSERT INTO checkout_prepare_requests (idempotency_key, request_hash)
            VALUES (:idempotencyKey, :requestHash)
            ON CONFLICT (idempotency_key) DO NOTHING
            """, nativeQuery = true)
    int claim(
            @Param("idempotencyKey") String idempotencyKey,
            @Param("requestHash") String requestHash
    );
}
