package com.duc.commerce_core_service.rbac.controller;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.rbac.dto.request.AdminUserSearchRequest;
import com.duc.commerce_core_service.rbac.dto.request.CreateAdminUserRequest;
import com.duc.commerce_core_service.rbac.dto.request.UpdateAdminUserStatusRequest;
import com.duc.commerce_core_service.rbac.dto.response.AdminUserResponse;
import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;
import com.duc.commerce_core_service.rbac.service.AdminUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/commerce/admin-users")
public class AdminAdminUserController {

    private final AdminUserService service;

    public AdminAdminUserController(AdminUserService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('ADMIN_USER_CREATE')")
    public ApiResponse<AdminUserResponse> create(@Valid @RequestBody CreateAdminUserRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN_USER_READ')")
    public ApiResponse<AdminUserResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ADMIN_USER_READ')")
    public ApiResponse<PageResponse<AdminUserResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) AdminUserStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<AdminUserResponse> result = service.search(new AdminUserSearchRequest(keyword, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('ADMIN_USER_UPDATE')")
    public ApiResponse<AdminUserResponse> updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateAdminUserStatusRequest request) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @PatchMapping("/{id}/roles/{roleId}")
    @PreAuthorize("hasAuthority('ADMIN_USER_UPDATE')")
    public ApiResponse<AdminUserResponse> assignRole(@PathVariable UUID id, @PathVariable UUID roleId) {
        return ApiResponse.success(service.assignRoleResponse(id, roleId));
    }

    @DeleteMapping("/{id}/roles/{roleId}")
    @PreAuthorize("hasAuthority('ADMIN_USER_UPDATE')")
    public ApiResponse<AdminUserResponse> removeRole(@PathVariable UUID id, @PathVariable UUID roleId) {
        return ApiResponse.success(service.removeRoleResponse(id, roleId));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ADMIN_USER_DELETE')")
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
