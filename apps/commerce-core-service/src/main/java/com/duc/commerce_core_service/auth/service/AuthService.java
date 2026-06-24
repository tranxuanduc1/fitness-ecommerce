package com.duc.commerce_core_service.auth.service;

import com.duc.commerce_core_service.auth.dto.request.AdminLoginRequest;
import com.duc.commerce_core_service.auth.dto.request.CustomerLoginRequest;
import com.duc.commerce_core_service.auth.dto.request.CustomerRegisterRequest;
import com.duc.commerce_core_service.auth.dto.response.AuthTokenResponse;
import com.duc.commerce_core_service.auth.dto.response.CurrentUserResponse;
import com.duc.commerce_core_service.auth.entity.AuthRefreshToken;
import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;
import com.duc.commerce_core_service.auth.enums.TokenType;
import com.duc.commerce_core_service.auth.security.AuthenticatedUser;
import com.duc.commerce_core_service.auth.security.SecurityUtils;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.UnauthorizedException;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.rbac.entity.AdminUser;
import com.duc.commerce_core_service.rbac.entity.Permission;
import com.duc.commerce_core_service.rbac.service.AdminUserService;
import io.jsonwebtoken.Claims;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private final AdminUserService adminUserService;
    private final CustomerService customerService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            AdminUserService adminUserService,
            CustomerService customerService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.adminUserService = adminUserService;
        this.customerService = customerService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional(readOnly = true)
    public AuthTokenResponse adminLogin(AdminLoginRequest request) {
        AdminUser adminUser = adminUserService.getActiveByEmailForAuth(request.email());
        verifyPassword(request.password(), adminUser.getPasswordHash());
        return issueTokens(toAuthenticatedAdmin(adminUser));
    }

    @Transactional
    public AuthTokenResponse customerRegister(CustomerRegisterRequest request) {
        Customer customer = customerService.register(request.phone(), request.email(), request.fullName(), request.password());
        return issueTokens(toAuthenticatedCustomer(customer));
    }

    @Transactional(readOnly = true)
    public AuthTokenResponse customerLogin(CustomerLoginRequest request) {
        Customer customer = customerService.getActiveByIdentifierForAuth(request.identifier());
        verifyPassword(request.password(), customer.getPasswordHash());
        return issueTokens(toAuthenticatedCustomer(customer));
    }

    @Transactional
    public AuthTokenResponse refresh(String refreshToken, AuthenticatedSubjectType expectedSubjectType) {
        Claims claims = jwtService.parseClaims(refreshToken);
        if (jwtService.tokenType(claims) != TokenType.REFRESH) {
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN, "Expected a refresh token");
        }

        AuthenticatedUser tokenUser = jwtService.toAuthenticatedUser(claims);
        if (tokenUser.subjectType() != expectedSubjectType) {
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN, "Refresh token subject type mismatch");
        }

        UUID tokenId = jwtService.refreshTokenId(claims);
        AuthRefreshToken storedToken = refreshTokenService.validate(tokenId, tokenUser.subjectType(), tokenUser.subjectId());
        refreshTokenService.revoke(storedToken.getTokenId());
        return issueTokens(reloadUser(expectedSubjectType, tokenUser.subjectId()));
    }

    @Transactional
    public void logout(String refreshToken, AuthenticatedSubjectType expectedSubjectType) {
        Claims claims = jwtService.parseClaims(refreshToken);
        if (jwtService.tokenType(claims) != TokenType.REFRESH) {
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN, "Expected a refresh token");
        }
        AuthenticatedUser tokenUser = jwtService.toAuthenticatedUser(claims);
        if (tokenUser.subjectType() != expectedSubjectType) {
            throw new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN, "Refresh token subject type mismatch");
        }
        refreshTokenService.revoke(jwtService.refreshTokenId(claims));
    }

    public CurrentUserResponse currentUser(AuthenticatedSubjectType expectedSubjectType) {
        AuthenticatedUser user = SecurityUtils.requireSubject(expectedSubjectType);
        return new CurrentUserResponse(
                user.subjectType(),
                user.subjectId(),
                user.email(),
                user.fullName(),
                user.status(),
                user.authorities()
        );
    }

    private void verifyPassword(String rawPassword, String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank() || !passwordEncoder.matches(rawPassword, passwordHash)) {
            throw new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS, "Invalid credentials");
        }
    }

    private AuthTokenResponse issueTokens(AuthenticatedUser user) {
        UUID refreshTokenId = UUID.randomUUID();
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user, refreshTokenId);
        refreshTokenService.issue(
                user.subjectType(),
                user.subjectId(),
                refreshTokenId,
                jwtService.expiresAt(jwtService.parseClaims(refreshToken))
        );
        return new AuthTokenResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.accessTokenTtlSeconds(),
                user.subjectType(),
                user.subjectId(),
                user.email(),
                user.fullName(),
                user.authorities()
        );
    }

    private AuthenticatedUser reloadUser(AuthenticatedSubjectType subjectType, UUID subjectId) {
        return switch (subjectType) {
            case ADMIN -> toAuthenticatedAdmin(adminUserService.getActiveByIdForAuth(subjectId));
            case CUSTOMER -> toAuthenticatedCustomer(customerService.getActiveByIdForAuth(subjectId));
        };
    }

    private AuthenticatedUser toAuthenticatedAdmin(AdminUser adminUser) {
        List<String> authorities = adminUser.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(Permission::getPermissionCode)
                .distinct()
                .sorted()
                .toList();
        return new AuthenticatedUser(
                AuthenticatedSubjectType.ADMIN,
                adminUser.getId(),
                adminUser.getEmail(),
                adminUser.getFullName(),
                adminUser.getStatus().name(),
                authorities
        );
    }

    private AuthenticatedUser toAuthenticatedCustomer(Customer customer) {
        return new AuthenticatedUser(
                AuthenticatedSubjectType.CUSTOMER,
                customer.getId(),
                customer.getEmail(),
                customer.getFullName(),
                customer.getStatus().name(),
                List.of()
        );
    }
}
