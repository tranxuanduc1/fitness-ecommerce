package com.duc.commerce_core_service.auth.service;

import com.duc.commerce_core_service.auth.entity.AuthRefreshToken;
import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;
import com.duc.commerce_core_service.auth.repository.AuthRefreshTokenRepository;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.UnauthorizedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final AuthRefreshTokenRepository repository;

    public RefreshTokenService(AuthRefreshTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AuthRefreshToken issue(AuthenticatedSubjectType subjectType, UUID subjectId, UUID tokenId, OffsetDateTime expiresAt) {
        AuthRefreshToken token = new AuthRefreshToken();
        token.setSubjectType(subjectType);
        token.setSubjectId(subjectId);
        token.setTokenId(tokenId);
        token.setExpiresAt(expiresAt);
        return repository.save(token);
    }

    @Transactional(readOnly = true)
    public AuthRefreshToken validate(UUID tokenId, AuthenticatedSubjectType subjectType, UUID subjectId) {
        AuthRefreshToken token = repository.findByTokenId(tokenId)
                .orElseThrow(() -> new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN, "Refresh token not found"));
        OffsetDateTime now = OffsetDateTime.now();
        if (token.isRevoked() || token.isExpired(now)) {
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN, "Refresh token is no longer valid");
        }
        if (token.getSubjectType() != subjectType || !token.getSubjectId().equals(subjectId)) {
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN, "Refresh token subject mismatch");
        }
        return token;
    }

    @Transactional
    public void revoke(UUID tokenId) {
        repository.findByTokenId(tokenId).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(OffsetDateTime.now());
                repository.save(token);
            }
        });
    }
}
