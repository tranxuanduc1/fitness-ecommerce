package com.duc.commerce_core_service.rbac.bootstrap;

import com.duc.commerce_core_service.rbac.entity.AdminUser;
import com.duc.commerce_core_service.rbac.entity.Permission;
import com.duc.commerce_core_service.rbac.entity.Role;
import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;
import com.duc.commerce_core_service.rbac.repository.AdminUserRepository;
import com.duc.commerce_core_service.rbac.repository.PermissionRepository;
import com.duc.commerce_core_service.rbac.repository.RoleRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class RbacBootstrap {

    private static final List<String> PERMISSIONS = List.of(
            "PRODUCT_COMMERCIAL_READ", "PRODUCT_COMMERCIAL_CREATE", "PRODUCT_COMMERCIAL_UPDATE", "PRODUCT_COMMERCIAL_DELETE",
            "SKU_READ", "SKU_CREATE", "SKU_UPDATE", "SKU_DELETE", "PRICE_UPDATE",
            "PROMOTION_READ", "PROMOTION_CREATE", "PROMOTION_UPDATE", "PROMOTION_DELETE",
            "COUPON_READ", "COUPON_CREATE", "COUPON_UPDATE", "COUPON_DELETE",
            "VIRTUAL_STOCK_RULE_READ", "VIRTUAL_STOCK_RULE_CREATE", "VIRTUAL_STOCK_RULE_UPDATE", "VIRTUAL_STOCK_RULE_DELETE",
            "LEAD_READ", "LEAD_UPDATE", "LEAD_STATUS_UPDATE",
            "BOOKING_READ", "BOOKING_UPDATE", "BOOKING_STATUS_UPDATE",
            "CART_READ", "CART_UPDATE",
            "CHECKOUT_SESSION_READ", "CHECKOUT_SESSION_UPDATE",
            "ROLE_READ", "ROLE_CREATE", "ROLE_UPDATE", "ROLE_DELETE",
            "PERMISSION_READ", "PERMISSION_CREATE", "PERMISSION_UPDATE", "PERMISSION_DELETE",
            "ADMIN_USER_READ", "ADMIN_USER_CREATE", "ADMIN_USER_UPDATE", "ADMIN_USER_DELETE",
            "AUDIT_LOG_READ"
    );

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminBootstrapProperties adminBootstrapProperties;

    public RbacBootstrap(
            PermissionRepository permissionRepository,
            RoleRepository roleRepository,
            AdminUserRepository adminUserRepository,
            PasswordEncoder passwordEncoder,
            AdminBootstrapProperties adminBootstrapProperties
    ) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminBootstrapProperties = adminBootstrapProperties;
    }

    @PostConstruct
    @Transactional
    public void bootstrap() {
        Map<String, Permission> permissionMap = new LinkedHashMap<>();
        for (String permissionCode : PERMISSIONS) {
            Permission permission = permissionRepository.findByPermissionCodeAndDeletedAtIsNull(permissionCode)
                    .orElseGet(() -> permissionRepository.save(createPermission(permissionCode)));
            permissionMap.put(permissionCode, permission);
        }

        upsertRole(
                "PROMOTION_MANAGER",
                "Promotion manager",
                Set.of(
                        "PROMOTION_READ", "PROMOTION_CREATE", "PROMOTION_UPDATE", "PROMOTION_DELETE",
                        "COUPON_READ", "COUPON_CREATE", "COUPON_UPDATE", "COUPON_DELETE",
                        "SKU_READ", "PRICE_UPDATE",
                        "VIRTUAL_STOCK_RULE_READ", "VIRTUAL_STOCK_RULE_CREATE", "VIRTUAL_STOCK_RULE_UPDATE", "VIRTUAL_STOCK_RULE_DELETE"
                ),
                permissionMap
        );
        upsertRole(
                "ORDER_MANAGER",
                "Order manager",
                Set.of("CART_READ", "CART_UPDATE", "CHECKOUT_SESSION_READ", "BOOKING_READ", "LEAD_READ"),
                permissionMap
        );
        upsertRole(
                "IT_ADMIN",
                "IT administrator",
                Set.of(
                        "ROLE_READ", "ROLE_CREATE", "ROLE_UPDATE", "ROLE_DELETE",
                        "PERMISSION_READ", "PERMISSION_CREATE", "PERMISSION_UPDATE", "PERMISSION_DELETE",
                        "ADMIN_USER_READ", "ADMIN_USER_CREATE", "ADMIN_USER_UPDATE", "ADMIN_USER_DELETE",
                        "AUDIT_LOG_READ"
                ),
                permissionMap
        );
        Role superAdminRole = upsertRole(
                "SUPER_ADMIN",
                "Super administrator",
                permissionMap.keySet(),
                permissionMap
        );

        bootstrapAdminUser(superAdminRole);
    }

    private Permission createPermission(String code) {
        Permission permission = new Permission();
        permission.setPermissionCode(code);
        permission.setName(code.replace('_', ' '));
        permission.setDescription("Bootstrapped permission " + code);
        return permission;
    }

    private Role upsertRole(String roleCode, String roleName, Set<String> permissionCodes, Map<String, Permission> permissionMap) {
        return roleRepository.findByRoleCodeAndDeletedAtIsNull(roleCode).orElseGet(() -> {
            Role role = new Role();
            role.setRoleCode(roleCode);
            role.setName(roleName);
            role.setDescription(roleName);
            role.getPermissions().addAll(permissionCodes.stream().map(permissionMap::get).toList());
            return roleRepository.save(role);
        });
    }

    private void bootstrapAdminUser(Role superAdminRole) {
        if (!adminBootstrapProperties.enabled()
                || adminUserRepository.existsByEmailIgnoreCase(adminBootstrapProperties.email())) {
            return;
        }

        AdminUser adminUser = new AdminUser();
        adminUser.setEmail(adminBootstrapProperties.email());
        adminUser.setFullName(adminBootstrapProperties.fullName());
        adminUser.setPasswordHash(passwordEncoder.encode(adminBootstrapProperties.password()));
        adminUser.setStatus(AdminUserStatus.ACTIVE);
        adminUser.getRoles().add(superAdminRole);
        adminUserRepository.save(adminUser);
    }
}
