package com.duc.commerce_core_service.event;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@ConditionalOnProperty(prefix = "app.messaging.rabbitmq", name = "enabled", havingValue = "true")
public class RabbitMqDomainEventPublisher implements DomainEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final RabbitMqEventProperties properties;

    public RabbitMqDomainEventPublisher(RabbitTemplate rabbitTemplate, RabbitMqEventProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(DomainEvent<?> event) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(event);
                }
            });
            return;
        }

        send(event);
    }

    private void send(DomainEvent<?> event) {
        rabbitTemplate.convertAndSend(
                properties.exchange(),
                routingKeyFor(event),
                event,
                message -> {
                    message.getMessageProperties().setHeader("eventId", event.eventId());
                    message.getMessageProperties().setHeader("eventType", event.eventType());
                    message.getMessageProperties().setHeader("eventVersion", event.version());
                    message.getMessageProperties().setHeader("eventSource", event.source());
                    message.getMessageProperties().setHeader("occurredAt", String.valueOf(event.occurredAt()));
                    if (event.traceId() != null) {
                        message.getMessageProperties().setHeader("traceId", event.traceId());
                    }
                    if (event.correlationId() != null) {
                        message.getMessageProperties().setHeader("correlationId", event.correlationId());
                    }
                    if (event.idempotencyKey() != null) {
                        message.getMessageProperties().setHeader("idempotencyKey", event.idempotencyKey());
                    }
                    return message;
                }
        );
    }

    private String routingKeyFor(DomainEvent<?> event) {
        String prefix = properties.routingKeyPrefix();
        if (prefix == null || prefix.isBlank()) {
            return event.eventType();
        }

        return prefix + "." + event.eventType();
    }
}
