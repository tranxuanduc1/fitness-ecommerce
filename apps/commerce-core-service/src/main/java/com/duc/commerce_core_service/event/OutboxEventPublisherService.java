package com.duc.commerce_core_service.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
@ConditionalOnProperty(prefix = "app.messaging.rabbitmq", name = "enabled", havingValue = "true")
public class OutboxEventPublisherService implements DomainEventPublisher {

    private final OutboxEventRepository repository;
    private final RabbitMqEventProperties rabbitMqEventProperties;
    private final ObjectMapper eventObjectMapper;

    public OutboxEventPublisherService(
            OutboxEventRepository repository,
            RabbitMqEventProperties rabbitMqEventProperties,
            @Qualifier("eventObjectMapper") ObjectMapper eventObjectMapper
    ) {
        this.repository = repository;
        this.rabbitMqEventProperties = rabbitMqEventProperties;
        this.eventObjectMapper = eventObjectMapper;
    }

    @Override
    @Transactional
    public void publish(DomainEvent event) {
        if (event == null) {
            return;
        }

        repository.save(toOutboxEvent(event));
    }

    private OutboxEvent toOutboxEvent(DomainEvent event) {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setEventId(event.eventId());
        outboxEvent.setEventType(event.eventType());
        outboxEvent.setEventVersion(event.version());
        outboxEvent.setEventSource(event.source());
        outboxEvent.setOccurredAt(event.occurredAt());
        outboxEvent.setTraceId(event.traceId());
        outboxEvent.setCorrelationId(event.correlationId());
        outboxEvent.setIdempotencyKey(event.idempotencyKey());
        outboxEvent.setRoutingKey(routingKeyFor(event));
        outboxEvent.setPayload(serializePayload(event));
        outboxEvent.setStatus(OutboxEventStatus.PENDING);
        outboxEvent.setAttemptCount(0);
        outboxEvent.setAvailableAt(resolveAvailableAt(event));
        return outboxEvent;
    }

    private OffsetDateTime resolveAvailableAt(DomainEvent event) {
        return event.occurredAt() == null ? OffsetDateTime.now() : event.occurredAt();
    }

    private String serializePayload(DomainEvent event) {
        try {
            return eventObjectMapper.writeValueAsString(event.data());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize outbox payload for event " + event.eventId(), exception);
        }
    }

    private String routingKeyFor(DomainEvent event) {
        String prefix = rabbitMqEventProperties.routingKeyPrefix();
        if (prefix == null || prefix.isBlank()) {
            return event.eventType();
        }
        return prefix + "." + event.eventType();
    }
}
