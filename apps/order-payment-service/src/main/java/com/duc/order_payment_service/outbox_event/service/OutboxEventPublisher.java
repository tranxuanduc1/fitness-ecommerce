package com.duc.order_payment_service.outbox_event.service;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.duc.order_payment_service.outbox_event.entity.OutboxEvent;
import com.duc.order_payment_service.outbox_event.repository.OutboxEventRepository;

@Service
public class OutboxEventPublisher {

    private static final int MAX_RETRY = 5;

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final boolean enabled;
    private final String exchange;

    public OutboxEventPublisher(
            OutboxEventRepository outboxEventRepository,
            RabbitTemplate rabbitTemplate,
            @Value("${app.messaging.rabbitmq.enabled:true}") boolean enabled,
            @Value("${app.messaging.rabbitmq.exchange:commerce.domain.events}") String exchange
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.enabled = enabled;
        this.exchange = exchange;
    }

    @Scheduled(fixedDelayString = "${app.messaging.rabbitmq.publish-interval-ms:60000}")
    @Transactional
    public void publishPendingEvents() {
        if (!enabled) {
            return;
        }
        List<OutboxEvent> events = outboxEventRepository.findByStatusOrderByCreatedAtAsc("PENDING");
        for (OutboxEvent event : events.stream().limit(50).toList()) {
            try {
                rabbitTemplate.convertAndSend(exchange, event.getRoutingKey(), event.getPayload());
                event.setStatus("PUBLISHED");
                event.setPublishedAt(OffsetDateTime.now());
                event.setLastError(null);
                outboxEventRepository.save(event);
            } catch (Exception ex) {
                event.setRetryCount(event.getRetryCount() + 1);
                event.setLastError(ex.getMessage());
                if (event.getRetryCount() >= MAX_RETRY) {
                    event.setStatus("FAILED");
                }
                outboxEventRepository.save(event);
            }
        }
    }
}
