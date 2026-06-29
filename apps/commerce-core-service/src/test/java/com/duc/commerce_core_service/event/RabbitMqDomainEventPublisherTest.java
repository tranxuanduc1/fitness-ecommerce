package com.duc.commerce_core_service.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class RabbitMqDomainEventPublisherTest {

    @Test
    void shouldPublishDomainEventToRabbitMqWithHeaders() {
        RabbitTemplate rabbitTemplate = org.mockito.Mockito.mock(RabbitTemplate.class);
        RabbitMqEventProperties properties = new RabbitMqEventProperties(
                true,
                "commerce.domain.events",
                "commerce.domain.events.queue",
                "commerce",
                true
        );
        RabbitMqDomainEventPublisher publisher = new RabbitMqDomainEventPublisher(rabbitTemplate, properties);
        DomainEvent event = new DomainEvent(
                "evt_123",
                "lead.created",
                1,
                "commerce-core-service",
                OffsetDateTime.parse("2026-06-27T10:15:30+07:00"),
                "trace-1",
                "corr-1",
                "idem-1",
                "payload"
        );

        publisher.publish(event);

        ArgumentCaptor<MessagePostProcessor> postProcessorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate).convertAndSend(
                eq("commerce.domain.events"),
                eq("commerce.lead.created"),
                eq(event),
                postProcessorCaptor.capture()
        );

        Message message = postProcessorCaptor.getValue().postProcessMessage(new Message(new byte[0]));
        assertEquals("evt_123", message.getMessageProperties().getHeaders().get("eventId"));
        assertEquals("lead.created", message.getMessageProperties().getHeaders().get("eventType"));
        assertEquals(1, message.getMessageProperties().getHeaders().get("eventVersion"));
        assertEquals("corr-1", message.getMessageProperties().getHeaders().get("correlationId"));
        assertEquals("idem-1", message.getMessageProperties().getHeaders().get("idempotencyKey"));
        assertNotNull(message.getMessageProperties().getHeaders().get("occurredAt"));
    }

    @Test
    void shouldPublishOnlyAfterTransactionCommit() {
        RabbitTemplate rabbitTemplate = org.mockito.Mockito.mock(RabbitTemplate.class);
        RabbitMqEventProperties properties = new RabbitMqEventProperties(
                true,
                "commerce.domain.events",
                "commerce.domain.events.queue",
                "commerce",
                true
        );
        RabbitMqDomainEventPublisher publisher = new RabbitMqDomainEventPublisher(rabbitTemplate, properties);
        DomainEvent event = new DomainEvent(
                "evt_123",
                "lead.created",
                1,
                "commerce-core-service",
                OffsetDateTime.now(),
                null,
                null,
                null,
                "payload"
        );

        TransactionSynchronizationManager.initSynchronization();
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            publisher.publish(event);

            verify(rabbitTemplate, never()).convertAndSend(any(), any(), any(), any(MessagePostProcessor.class));

            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(synchronization -> synchronization.afterCommit());

            verify(rabbitTemplate).convertAndSend(
                    eq("commerce.domain.events"),
                    eq("commerce.lead.created"),
                    eq(event),
                    any(MessagePostProcessor.class)
            );
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void shouldWireRabbitPublisherWhenEnabled() {
        contextRunner()
                .withPropertyValues(
                        "app.messaging.rabbitmq.enabled=true",
                        "app.messaging.rabbitmq.exchange=commerce.domain.events",
                        "app.messaging.rabbitmq.queue=commerce.domain.events.queue",
                        "app.messaging.rabbitmq.routing-key-prefix=commerce",
                        "app.messaging.rabbitmq.declare-topology=true"
                )
                .run(context -> {
                    assertInstanceOf(RabbitMqDomainEventPublisher.class, context.getBean(DomainEventPublisher.class));
                    assertInstanceOf(TopicExchange.class, context.getBean(TopicExchange.class));
                    Queue queue = context.getBean(Queue.class);
                    Binding binding = context.getBean(Binding.class);

                    assertEquals("commerce.domain.events.queue", queue.getName());
                    assertEquals("commerce.domain.events", binding.getExchange());
                    assertEquals("commerce.#", binding.getRoutingKey());
                });
    }

    @Test
    void shouldWireNoopPublisherWhenDisabled() {
        contextRunner()
                .withPropertyValues(
                        "app.messaging.rabbitmq.enabled=false",
                        "app.messaging.rabbitmq.exchange=commerce.domain.events",
                        "app.messaging.rabbitmq.queue=commerce.domain.events.queue",
                        "app.messaging.rabbitmq.routing-key-prefix=commerce",
                        "app.messaging.rabbitmq.declare-topology=true"
                )
                .run(context -> {
                    assertInstanceOf(NoopDomainEventPublisher.class, context.getBean(DomainEventPublisher.class));
                });
    }

    private ApplicationContextRunner contextRunner() {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        ConfigurationPropertiesAutoConfiguration.class,
                        RabbitAutoConfiguration.class
                ))
                .withUserConfiguration(TestConfig.class);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(RabbitMqEventProperties.class)
    @Import({
            RabbitMqEventConfig.class,
            RabbitMqDomainEventPublisher.class,
            NoopDomainEventPublisher.class
    })
    static class TestConfig {

        @Bean
        RabbitTemplate rabbitTemplate() {
            return org.mockito.Mockito.mock(RabbitTemplate.class);
        }
    }
}
