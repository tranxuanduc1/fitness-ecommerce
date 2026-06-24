package com.duc.commerce_core_service.event;

public interface DomainEventPublisher {

    void publish(DomainEvent<?> event);
}
