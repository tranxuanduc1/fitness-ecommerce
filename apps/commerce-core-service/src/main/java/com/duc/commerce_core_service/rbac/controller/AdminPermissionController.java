package com.duc.commerce_core_service.rbac.controller;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.rbac.dto.request.CreatePermissionRequest;
import com.duc.commerce_core_service.rbac.dto.request.PermissionSearchRequest;
import com.duc.commerce_core_service.rbac.dto.response.PermissionResponse;
import com.duc.commerce_core_service.rbac.service.PermissionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/commerce/permissions")
public class AdminPermissionController {

    private final PermissionService service;

    public AdminPermissionController(PermissionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('PERMISSION_CREATE')")
    public ApiResponse<PermissionResponse> create(@Valid @RequestBody CreatePermissionRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    public ApiResponse<PermissionResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    public ApiResponse<PageResponse<PermissionResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<PermissionResponse> result = service.search(new PermissionSearchRequest(keyword, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('PERMISSION_DELETE')")
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
