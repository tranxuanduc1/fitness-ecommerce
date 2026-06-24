package com.duc.commerce_core_service.auth.controller;

import com.duc.commerce_core_service.auth.dto.request.AdminLoginRequest;
import com.duc.commerce_core_service.auth.dto.request.CustomerLoginRequest;
import com.duc.commerce_core_service.auth.dto.request.CustomerRegisterRequest;
import com.duc.commerce_core_service.auth.dto.request.LogoutRequest;
import com.duc.commerce_core_service.auth.dto.request.RefreshTokenRequest;
import com.duc.commerce_core_service.auth.dto.response.AuthTokenResponse;
import com.duc.commerce_core_service.auth.dto.response.CurrentUserResponse;
import com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType;
import com.duc.commerce_core_service.auth.service.AuthService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/admin/login")
    public ApiResponse<AuthTokenResponse> adminLogin(@Valid @RequestBody AdminLoginRequest request) {
        return ApiResponse.success(authService.adminLogin(request));
    }

    @PostMapping("/admin/refresh")
    public ApiResponse<AuthTokenResponse> refreshAdmin(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success(authService.refresh(request.refreshToken(), AuthenticatedSubjectType.ADMIN));
    }

    @PostMapping("/admin/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void adminLogout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request.refreshToken(), AuthenticatedSubjectType.ADMIN);
    }

    @GetMapping("/admin/me")
    public ApiResponse<CurrentUserResponse> adminMe() {
        return ApiResponse.success(authService.currentUser(AuthenticatedSubjectType.ADMIN));
    }

    @PostMapping("/customers/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AuthTokenResponse> registerCustomer(@Valid @RequestBody CustomerRegisterRequest request) {
        return ApiResponse.success(authService.customerRegister(request));
    }

    @PostMapping("/customers/login")
    public ApiResponse<AuthTokenResponse> customerLogin(@Valid @RequestBody CustomerLoginRequest request) {
        return ApiResponse.success(authService.customerLogin(request));
    }

    @PostMapping("/customers/refresh")
    public ApiResponse<AuthTokenResponse> refreshCustomer(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.success(authService.refresh(request.refreshToken(), AuthenticatedSubjectType.CUSTOMER));
    }

    @PostMapping("/customers/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void customerLogout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request.refreshToken(), AuthenticatedSubjectType.CUSTOMER);
    }

    @GetMapping("/customers/me")
    public ApiResponse<CurrentUserResponse> customerMe() {
        return ApiResponse.success(authService.currentUser(AuthenticatedSubjectType.CUSTOMER));
    }
}
