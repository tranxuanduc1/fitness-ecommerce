package com.duc.commerce_core_service.internal;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class InternalApiGuard {

    private final byte[] expectedToken;

    public InternalApiGuard(
            @Value("${app.internal-api.token:change-me-internal-token}") String token
    ) {
        this.expectedToken = token.getBytes(StandardCharsets.UTF_8);
    }

    public void ensureAuthorized(String presentedToken) {
        if (presentedToken == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Internal token is required");
        }

        byte[] presented = presentedToken.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedToken, presented)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal token");
        }
    }
}
