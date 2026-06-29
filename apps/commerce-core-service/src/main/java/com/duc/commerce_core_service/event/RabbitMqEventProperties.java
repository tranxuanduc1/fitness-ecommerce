package com.duc.commerce_core_service.event;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.messaging.rabbitmq")
public record RabbitMqEventProperties(
        boolean enabled,
        String exchange,
        String queue,
        String routingKeyPrefix,
        boolean declareTopology
) {
}
