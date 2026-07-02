package com.duc.order_payment_service.integration.commerce_core;

import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.duc.order_payment_service.common.exception.BadRequestException;
import com.duc.order_payment_service.common.exception.ConflictException;
import com.duc.order_payment_service.common.exception.NotFoundException;
import com.duc.order_payment_service.integration.commerce_core.dto.CheckoutOrderSnapshotResponse;
import com.duc.order_payment_service.integration.commerce_core.dto.CommerceCoreApiResponse;
import com.duc.order_payment_service.integration.commerce_core.dto.CommerceCoreErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class CommerceCoreCheckoutClient {

    private static final ParameterizedTypeReference<CommerceCoreApiResponse<CheckoutOrderSnapshotResponse>> SNAPSHOT_RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public CommerceCoreCheckoutClient(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${app.integrations.commerce-core.base-url:http://localhost:8081}") String baseUrl,
            @Value("${app.integrations.commerce-core.internal-token:change-me-internal-token}") String internalToken
    ) {
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Token", internalToken)
                .build();
        this.objectMapper = objectMapper;
    }

    public CheckoutOrderSnapshotResponse getOrderSnapshot(UUID checkoutSessionId) {
        try {
            CommerceCoreApiResponse<CheckoutOrderSnapshotResponse> response = restClient.get()
                    .uri("/api/v1/internal/commerce/checkout-sessions/{id}/order-snapshot", checkoutSessionId)
                    .retrieve()
                    .body(SNAPSHOT_RESPONSE_TYPE);
            if (response == null || response.data() == null) {
                throw new IllegalStateException("Commerce core returned an empty checkout snapshot");
            }
            return response.data();
        } catch (RestClientResponseException ex) {
            throw mapException(ex, "load checkout session " + checkoutSessionId);
        }
    }

    public void completeCheckoutSession(UUID checkoutSessionId) {
        transitionCheckoutSession(checkoutSessionId, "COMPLETED", "complete", Set.of("PREPARED", "RESERVED"));
    }

    public void cancelCheckoutSession(UUID checkoutSessionId) {
        transitionCheckoutSession(checkoutSessionId, "CANCELLED", "cancel", Set.of("PREPARED", "RESERVED"));
    }

    public void expireCheckoutSession(UUID checkoutSessionId) {
        transitionCheckoutSession(checkoutSessionId, "EXPIRED", "expire", Set.of("PREPARED", "RESERVED"));
    }

    private void transitionCheckoutSession(UUID checkoutSessionId, String targetStatus, String action, Set<String> allowedStates) {
        CheckoutOrderSnapshotResponse snapshot = getOrderSnapshot(checkoutSessionId);
        if (targetStatus.equalsIgnoreCase(snapshot.status())) {
            return;
        }
        if (!allowedStates.contains(snapshot.status())) {
            throw new ConflictException("Checkout session " + checkoutSessionId + " cannot transition from " + snapshot.status() + " to " + targetStatus);
        }

        try {
            restClient.patch()
                    .uri("/api/v1/internal/commerce/checkout-sessions/{id}/{action}", checkoutSessionId, action)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw mapException(ex, action + " checkout session " + checkoutSessionId);
        }
    }

    private RuntimeException mapException(RestClientResponseException ex, String action) {
        String message = extractMessage(ex);
        return switch (ex.getStatusCode().value()) {
            case 400 -> new BadRequestException("Cannot " + action + ": " + message);
            case 401, 403 -> new IllegalStateException("Commerce core rejected internal request while trying to " + action + ": " + message);
            case 404 -> new NotFoundException("Cannot " + action + ": " + message);
            case 409 -> new ConflictException("Cannot " + action + ": " + message);
            default -> new IllegalStateException("Commerce core request failed while trying to " + action + ": " + message, ex);
        };
    }

    private String extractMessage(RestClientResponseException ex) {
        String body = ex.getResponseBodyAsString();
        if (body == null || body.isBlank()) {
            return ex.getStatusText();
        }
        try {
            CommerceCoreErrorResponse errorResponse = objectMapper.readValue(body, CommerceCoreErrorResponse.class);
            if (errorResponse.error() != null && errorResponse.error().message() != null && !errorResponse.error().message().isBlank()) {
                return errorResponse.error().message();
            }
        } catch (Exception ignored) {
        }
        return body;
    }
}
