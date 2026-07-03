package com.duc.commerce_core_service.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxEventRelayServiceTest {

    @Mock
    private OutboxEventRepository repository;

    @Mock
    private RabbitMqDomainEventDispatcher dispatcher;

    private OutboxEventRelayService service;

    @BeforeEach
    void setUp() {
        OutboxEventProperties properties = new OutboxEventProperties();
        properties.setBatchSize(10);
        properties.setMaxAttempts(3);
        properties.setInitialBackoff(Duration.ofSeconds(10));
        properties.setMaxBackoff(Duration.ofMinutes(1));
        service = new OutboxEventRelayService(repository, dispatcher, snakeCaseMapper(), properties);
    }

    @Test
    void shouldDispatchPendingEventAndMarkItPublished() {
        OutboxEvent outboxEvent = outboxEvent("{\"sku\":\"SKU-1\",\"full_name\":\"Alice\"}");
        when(repository.lockNextBatch(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(10)))
                .thenReturn(List.of(outboxEvent));

        service.dispatchPendingEvents();

        ArgumentCaptor<DomainEvent> eventCaptor = ArgumentCaptor.forClass(DomainEvent.class);
        verify(dispatcher).send(eventCaptor.capture(), org.mockito.ArgumentMatchers.eq("commerce.lead.created"));
        verify(repository).save(outboxEvent);

        DomainEvent dispatched = eventCaptor.getValue();
        assertThat(dispatched.eventId()).isEqualTo(outboxEvent.getEventId());
        assertThat(dispatched.eventType()).isEqualTo(outboxEvent.getEventType());
        assertThat(dispatched.data()).hasToString("{\"sku\":\"SKU-1\",\"full_name\":\"Alice\"}");
        assertThat(outboxEvent.getStatus()).isEqualTo(OutboxEventStatus.PUBLISHED);
        assertThat(outboxEvent.getPublishedAt()).isNotNull();
        assertThat(outboxEvent.getLastError()).isNull();
    }

    @Test
    void shouldRetryFailedDispatchBeforeMaxAttempts() {
        OutboxEvent outboxEvent = outboxEvent("{\"sku\":\"SKU-1\"}");
        when(repository.lockNextBatch(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(10)))
                .thenReturn(List.of(outboxEvent));
        doThrow(new IllegalStateException("rabbit down")).when(dispatcher)
                .send(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString());

        service.dispatchPendingEvents();

        verify(repository).save(outboxEvent);
        assertThat(outboxEvent.getStatus()).isEqualTo(OutboxEventStatus.PENDING);
        assertThat(outboxEvent.getAttemptCount()).isEqualTo(1);
        assertThat(outboxEvent.getAvailableAt()).isAfter(OffsetDateTime.now().plusSeconds(8));
        assertThat(outboxEvent.getLastError()).isEqualTo("rabbit down");
    }

    @Test
    void shouldMarkEventFailedWhenAttemptsReachLimit() {
        OutboxEvent outboxEvent = outboxEvent("{\"sku\":\"SKU-1\"}");
        outboxEvent.setAttemptCount(2);
        when(repository.lockNextBatch(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(10)))
                .thenReturn(List.of(outboxEvent));
        doThrow(new IllegalStateException("rabbit down")).when(dispatcher)
                .send(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString());

        service.dispatchPendingEvents();

        verify(repository).save(outboxEvent);
        assertThat(outboxEvent.getStatus()).isEqualTo(OutboxEventStatus.FAILED);
        assertThat(outboxEvent.getAttemptCount()).isEqualTo(3);
        assertThat(outboxEvent.getLastError()).isEqualTo("rabbit down");
    }

    private OutboxEvent outboxEvent(String payload) {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setId(UUID.randomUUID());
        outboxEvent.setEventId("evt_123");
        outboxEvent.setEventType("lead.created");
        outboxEvent.setEventVersion(1);
        outboxEvent.setEventSource("commerce-core-service");
        outboxEvent.setOccurredAt(OffsetDateTime.parse("2026-06-27T10:15:30+07:00"));
        outboxEvent.setCorrelationId("corr-1");
        outboxEvent.setIdempotencyKey("idem-1");
        outboxEvent.setRoutingKey("commerce.lead.created");
        outboxEvent.setPayload(payload);
        outboxEvent.setStatus(OutboxEventStatus.PENDING);
        outboxEvent.setAvailableAt(OffsetDateTime.now().minusSeconds(1));
        return outboxEvent;
    }

    private ObjectMapper snakeCaseMapper() {
        return new ObjectMapper()
                .findAndRegisterModules()
                .setPropertyNamingStrategy(com.fasterxml.jackson.databind.PropertyNamingStrategies.SNAKE_CASE);
    }
}
