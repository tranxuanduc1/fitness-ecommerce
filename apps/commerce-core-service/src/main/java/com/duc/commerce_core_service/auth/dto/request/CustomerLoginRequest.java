package com.duc.commerce_core_service.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CustomerLoginRequest(
        @NotBlank(message = "Login identifier is required")
        String identifier,
        @NotBlank(message = "Password is required")
        String password
) {
}
