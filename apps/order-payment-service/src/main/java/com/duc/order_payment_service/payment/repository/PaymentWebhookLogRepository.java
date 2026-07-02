package com.duc.order_payment_service.payment.repository;

import com.duc.order_payment_service.payment.entity.PaymentWebhookLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentWebhookLogRepository extends JpaRepository<PaymentWebhookLog, UUID> {

    List<PaymentWebhookLog> findByProviderAndTransactionRef(String provider, String transactionRef);

    List<PaymentWebhookLog> findByProviderOrderByReceivedAtDesc(String provider);
}
