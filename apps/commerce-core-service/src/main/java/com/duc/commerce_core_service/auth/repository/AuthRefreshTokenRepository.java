package com.duc.commerce_core_service.auth.repository;

import com.duc.commerce_core_service.auth.entity.AuthRefreshToken;
import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthRefreshTokenRepository extends JpaRepository<AuthRefreshToken, UUID> {

    Optional<AuthRefreshToken> findByTokenId(UUID tokenId);

    List<AuthRefreshToken> findBySubjectTypeAndSubjectIdAndRevokedAtIsNull(
            AuthenticatedSubjectType subjectType,
            UUID subjectId
    );

    void deleteByExpiresAtBefore(OffsetDateTime expiresAt);
}
