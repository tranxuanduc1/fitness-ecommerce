package com.duc.order_payment_service.payment.repository;

import com.duc.order_payment_service.payment.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, UUID> {

    Optional<PaymentTransaction> findByTransactionRef(String transactionRef);

    Optional<PaymentTransaction> findTopByOrderIdOrderByCreatedAtDesc(UUID orderId);

    List<PaymentTransaction> findByOrderIdOrderByCreatedAtDesc(UUID orderId);
}
