package com.duc.commerce_core_service.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "app.messaging.rabbitmq",
        name = "enabled",
        havingValue = "false",
        matchIfMissing = true
)
public class NoopDomainEventPublisher implements DomainEventPublisher {

    @Override
    public void publish(DomainEvent<?> event) {
        // Intentionally no-op when RabbitMQ publishing is disabled.
    }
}
