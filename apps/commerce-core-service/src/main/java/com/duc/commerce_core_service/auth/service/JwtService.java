package com.duc.commerce_core_service.auth.service;

import com.duc.commerce_core_service.auth.config.JwtProperties;
import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;
import com.duc.commerce_core_service.auth.enums.TokenType;
import com.duc.commerce_core_service.auth.security.AuthenticatedUser;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.UnauthorizedException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private final JwtProperties properties;
    private final SecretKey secretKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.secretKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(AuthenticatedUser user) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime expiresAt = now.plus(properties.accessTokenTtl());
        return Jwts.builder()
                .issuer(properties.issuer())
                .subject(user.subjectId().toString())
                .issuedAt(Date.from(now.toInstant()))
                .expiration(Date.from(expiresAt.toInstant()))
                .claim("token_type", TokenType.ACCESS.name())
                .claim("subject_type", user.subjectType().name())
                .claim("email", user.email())
                .claim("full_name", user.fullName())
                .claim("status", user.status())
                .claim("authorities", user.authorities())
                .signWith(secretKey)
                .compact();
    }

    public String generateRefreshToken(AuthenticatedUser user, UUID tokenId) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime expiresAt = now.plus(properties.refreshTokenTtl());
        return Jwts.builder()
                .issuer(properties.issuer())
                .subject(user.subjectId().toString())
                .id(tokenId.toString())
                .issuedAt(Date.from(now.toInstant()))
                .expiration(Date.from(expiresAt.toInstant()))
                .claim("token_type", TokenType.REFRESH.name())
                .claim("subject_type", user.subjectType().name())
                .claim("email", user.email())
                .signWith(secretKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED, "Invalid or expired token");
        }
    }

    public TokenType tokenType(Claims claims) {
        return TokenType.valueOf(claims.get("token_type", String.class));
    }

    @SuppressWarnings("unchecked")
    public AuthenticatedUser toAuthenticatedUser(Claims claims) {
        List<String> authorities = claims.get("authorities", List.class);
        return new AuthenticatedUser(
                AuthenticatedSubjectType.valueOf(claims.get("subject_type", String.class)),
                UUID.fromString(claims.getSubject()),
                claims.get("email", String.class),
                claims.get("full_name", String.class),
                claims.get("status", String.class),
                authorities == null ? List.of() : authorities
        );
    }

    public UUID refreshTokenId(Claims claims) {
        if (claims.getId() == null) {
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN, "Refresh token id is missing");
        }
        return UUID.fromString(claims.getId());
    }

    public OffsetDateTime expiresAt(Claims claims) {
        return claims.getExpiration().toInstant().atOffset(ZoneOffset.UTC);
    }

    public long accessTokenTtlSeconds() {
        return properties.accessTokenTtl().toSeconds();
    }
}
