package com.duc.commerce_core_service.event;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.messaging.rabbitmq", name = "enabled", havingValue = "true")
public class RabbitMqDomainEventDispatcher {

    private final RabbitTemplate rabbitTemplate;
    private final RabbitMqEventProperties properties;

    public RabbitMqDomainEventDispatcher(RabbitTemplate rabbitTemplate, RabbitMqEventProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    public void send(DomainEvent event, String routingKey) {
        rabbitTemplate.convertAndSend(
                properties.exchange(),
                routingKey,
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
}
