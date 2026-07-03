package com.duc.commerce_core_service.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxEventPublisherServiceTest {

    @Test
    void shouldPersistOutboxEventWithRoutingKeyAndPayload() {
        OutboxEventRepository repository = mock(OutboxEventRepository.class);
        OutboxEventPublisherService publisher = new OutboxEventPublisherService(
                repository,
                new RabbitMqEventProperties(true, "commerce.domain.events", "commerce.domain.events.queue", "commerce", true),
                snakeCaseMapper()
        );
        DomainEvent event = new DomainEvent(
                "evt_123",
                "lead.created",
                1,
                "commerce-core-service",
                OffsetDateTime.parse("2026-06-27T10:15:30+07:00"),
                "trace-1",
                "corr-1",
                "idem-1",
                new Payload("Alice", "webSite")
        );

        publisher.publish(event);

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(captor.capture());

        OutboxEvent saved = captor.getValue();
        assertEquals("evt_123", saved.getEventId());
        assertEquals("lead.created", saved.getEventType());
        assertEquals("commerce.lead.created", saved.getRoutingKey());
        assertEquals(OutboxEventStatus.PENDING, saved.getStatus());
        assertEquals(0, saved.getAttemptCount());
        assertEquals(event.occurredAt(), saved.getAvailableAt());
        assertNotNull(saved.getPayload());
        assertEquals("{\"full_name\":\"Alice\",\"source\":\"webSite\"}", saved.getPayload());
    }

    @Test
    void shouldWireOutboxPublisherWhenRabbitMqEnabled() {
        contextRunner()
                .withPropertyValues(
                        "app.messaging.rabbitmq.enabled=true",
                        "app.messaging.rabbitmq.exchange=commerce.domain.events",
                        "app.messaging.rabbitmq.queue=commerce.domain.events.queue",
                        "app.messaging.rabbitmq.routing-key-prefix=commerce",
                        "app.messaging.rabbitmq.declare-topology=true"
                )
                .run(context -> {
                    assertInstanceOf(OutboxEventPublisherService.class, context.getBean(DomainEventPublisher.class));
                    assertInstanceOf(RabbitMqDomainEventDispatcher.class, context.getBean(RabbitMqDomainEventDispatcher.class));
                });
    }

    @Test
    void shouldWireNoopPublisherWhenRabbitMqDisabled() {
        contextRunner()
                .withPropertyValues(
                        "app.messaging.rabbitmq.enabled=false",
                        "app.messaging.rabbitmq.exchange=commerce.domain.events",
                        "app.messaging.rabbitmq.queue=commerce.domain.events.queue",
                        "app.messaging.rabbitmq.routing-key-prefix=commerce",
                        "app.messaging.rabbitmq.declare-topology=true"
                )
                .run(context -> assertInstanceOf(NoopDomainEventPublisher.class, context.getBean(DomainEventPublisher.class)));
    }

    private ApplicationContextRunner contextRunner() {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        ConfigurationPropertiesAutoConfiguration.class,
                        RabbitAutoConfiguration.class
                ))
                .withUserConfiguration(TestConfig.class);
    }

    private ObjectMapper snakeCaseMapper() {
        return new ObjectMapper()
                .findAndRegisterModules()
                .setPropertyNamingStrategy(com.fasterxml.jackson.databind.PropertyNamingStrategies.SNAKE_CASE);
    }

    record Payload(String fullName, String source) {}

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties({RabbitMqEventProperties.class, OutboxEventProperties.class})
    @Import({
            RabbitMqEventConfig.class,
            RabbitMqDomainEventDispatcher.class,
            OutboxEventPublisherService.class,
            NoopDomainEventPublisher.class
    })
    static class TestConfig {

        @Bean
        RabbitTemplate rabbitTemplate() {
            return mock(RabbitTemplate.class);
        }

        @Bean
        OutboxEventRepository outboxEventRepository() {
            OutboxEventRepository repository = mock(OutboxEventRepository.class);
            when(repository.save(org.mockito.ArgumentMatchers.any(OutboxEvent.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));
            return repository;
        }
    }
}
