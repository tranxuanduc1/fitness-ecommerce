package com.duc.commerce_core_service.auth.security;

import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AuthenticatedUser currentUserOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            return null;
        }
        return user;
    }

    public static AuthenticatedUser requireSubject(AuthenticatedSubjectType subjectType) {
        AuthenticatedUser user = currentUserOrNull();
        if (user == null) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED, "Authentication is required");
        }
        if (user.subjectType() != subjectType) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED, "Invalid subject type");
        }
        return user;
    }
}
