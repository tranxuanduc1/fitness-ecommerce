package com.duc.commerce_core_service.auth.dto.response;

import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;

import java.util.List;
import java.util.UUID;

public record AuthTokenResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        AuthenticatedSubjectType subjectType,
        UUID subjectId,
        String email,
        String fullName,
        List<String> authorities
) {
}
