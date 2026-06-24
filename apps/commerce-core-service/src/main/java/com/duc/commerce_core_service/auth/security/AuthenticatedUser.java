package com.duc.commerce_core_service.auth.security;

import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public record AuthenticatedUser(
        AuthenticatedSubjectType subjectType,
        UUID subjectId,
        String email,
        String fullName,
        String status,
        List<String> authorities
) {
    public Collection<? extends GrantedAuthority> grantedAuthorities() {
        return authorities.stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }
}
