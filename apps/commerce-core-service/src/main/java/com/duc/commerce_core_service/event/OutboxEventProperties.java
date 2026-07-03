package com.duc.commerce_core_service.event;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.messaging.rabbitmq.outbox")
public class OutboxEventProperties {

    private boolean enabled = true;
    private int batchSize = 50;
    private int maxAttempts = 5;
    private Duration pollInterval = Duration.ofSeconds(5);
    private Duration initialBackoff = Duration.ofSeconds(30);
    private Duration maxBackoff = Duration.ofMinutes(15);
}
