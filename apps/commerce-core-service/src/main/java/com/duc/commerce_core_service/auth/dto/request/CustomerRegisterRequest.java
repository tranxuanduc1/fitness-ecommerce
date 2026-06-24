package com.duc.commerce_core_service.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRegisterRequest(
        @Size(max = 30, message = "Phone must not exceed 30 characters")
        String phone,
        String email,
        String fullName,
        @NotBlank(message = "Password is required")
        String password
) {
}
