package com.duc.commerce_core_service.event;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "app.messaging.rabbitmq", name = "enabled", havingValue = "true")
public class RabbitMqEventConfig {

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "app.messaging.rabbitmq",
            name = "declare-topology",
            havingValue = "true",
            matchIfMissing = true
    )
    public TopicExchange commerceEventsExchange(RabbitMqEventProperties properties) {
        return new TopicExchange(properties.exchange(), true, false);
    }
}
