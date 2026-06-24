package com.duc.commerce_core_service.auth.dto.response;

import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;

import java.util.List;
import java.util.UUID;

public record CurrentUserResponse(
        AuthenticatedSubjectType subjectType,
        UUID subjectId,
        String email,
        String fullName,
        String status,
        List<String> authorities
) {
}
