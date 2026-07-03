package com.duc.commerce_core_service.event;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import org.springframework.beans.factory.annotation.Qualifier;

@Configuration
@ConditionalOnProperty(prefix = "app.messaging.rabbitmq", name = "enabled", havingValue = "true")
public class RabbitMqEventConfig {

    @Bean
    public ObjectMapper eventObjectMapper() {
        return new ObjectMapper()
                .findAndRegisterModules()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
    }

    @Bean
    public Jackson2JsonMessageConverter jackson2JsonMessageConverter(
            @Qualifier("eventObjectMapper") ObjectMapper eventObjectMapper
    ) {
        return new Jackson2JsonMessageConverter(eventObjectMapper);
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

    @Bean
    @ConditionalOnProperty(
            prefix = "app.messaging.rabbitmq",
            name = "declare-topology",
            havingValue = "true",
            matchIfMissing = true
    )
    public Queue commerceEventsQueue(RabbitMqEventProperties properties) {
        return QueueBuilder.durable(properties.queue()).build();
    }

    @Bean
    @ConditionalOnProperty(
            prefix = "app.messaging.rabbitmq",
            name = "declare-topology",
            havingValue = "true",
            matchIfMissing = true
    )
    public Binding commerceEventsBinding(
            Queue commerceEventsQueue,
            TopicExchange commerceEventsExchange,
            RabbitMqEventProperties properties
    ) {
        String routingKeyPattern = properties.routingKeyPrefix() == null || properties.routingKeyPrefix().isBlank()
                ? "#"
                : properties.routingKeyPrefix() + ".#";

        return BindingBuilder.bind(commerceEventsQueue).to(commerceEventsExchange).with(routingKeyPattern);
    }
}
