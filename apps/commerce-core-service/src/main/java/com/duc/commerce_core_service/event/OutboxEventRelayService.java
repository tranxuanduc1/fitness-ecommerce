package com.duc.commerce_core_service.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@ConditionalOnProperty(prefix = "app.messaging.rabbitmq", name = "enabled", havingValue = "true")
@ConditionalOnProperty(prefix = "app.messaging.rabbitmq.outbox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OutboxEventRelayService {

    private final OutboxEventRepository repository;
    private final RabbitMqDomainEventDispatcher dispatcher;
    private final ObjectMapper eventObjectMapper;
    private final OutboxEventProperties properties;

    public OutboxEventRelayService(
            OutboxEventRepository repository,
            RabbitMqDomainEventDispatcher dispatcher,
            @Qualifier("eventObjectMapper") ObjectMapper eventObjectMapper,
            OutboxEventProperties properties
    ) {
        this.repository = repository;
        this.dispatcher = dispatcher;
        this.eventObjectMapper = eventObjectMapper;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "#{@outboxEventProperties.pollInterval.toMillis()}")
    @Transactional
    public void dispatchPendingEvents() {
        if (properties.getBatchSize() <= 0) {
            return;
        }

        List<OutboxEvent> outboxEvents = repository.lockNextBatch(OffsetDateTime.now(), properties.getBatchSize());
        for (OutboxEvent outboxEvent : outboxEvents) {
            dispatch(outboxEvent);
        }
    }

    private void dispatch(OutboxEvent outboxEvent) {
        try {
            dispatcher.send(toDomainEvent(outboxEvent), outboxEvent.getRoutingKey());
            markPublished(outboxEvent);
        } catch (Exception exception) {
            markFailed(outboxEvent, exception);
        }
    }

    private DomainEvent toDomainEvent(OutboxEvent outboxEvent) throws JsonProcessingException {
        JsonNode payload = eventObjectMapper.readTree(outboxEvent.getPayload());
        return new DomainEvent(
                outboxEvent.getEventId(),
                outboxEvent.getEventType(),
                outboxEvent.getEventVersion(),
                outboxEvent.getEventSource(),
                outboxEvent.getOccurredAt(),
                outboxEvent.getTraceId(),
                outboxEvent.getCorrelationId(),
                outboxEvent.getIdempotencyKey(),
                payload
        );
    }

    private void markPublished(OutboxEvent outboxEvent) {
        outboxEvent.setStatus(OutboxEventStatus.PUBLISHED);
        outboxEvent.setPublishedAt(OffsetDateTime.now());
        outboxEvent.setLastError(null);
        repository.save(outboxEvent);
    }

    private void markFailed(OutboxEvent outboxEvent, Exception exception) {
        int attempts = outboxEvent.getAttemptCount() + 1;
        outboxEvent.setAttemptCount(attempts);
        outboxEvent.setLastError(trimError(exception));
        if (attempts >= properties.getMaxAttempts()) {
            outboxEvent.setStatus(OutboxEventStatus.FAILED);
        } else {
            outboxEvent.setAvailableAt(OffsetDateTime.now().plus(nextBackoff(attempts)));
        }
        repository.save(outboxEvent);
    }

    private Duration nextBackoff(int attemptCount) {
        Duration delay = properties.getInitialBackoff();
        Duration maxDelay = properties.getMaxBackoff();
        for (int attempt = 1; attempt < attemptCount; attempt++) {
            if (delay.compareTo(maxDelay) >= 0) {
                return maxDelay;
            }
            delay = delay.multipliedBy(2);
        }
        return delay.compareTo(maxDelay) > 0 ? maxDelay : delay;
    }

    private String trimError(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = exception.getClass().getSimpleName();
        }
        return message.length() <= 4000 ? message : message.substring(0, 4000);
    }
}
