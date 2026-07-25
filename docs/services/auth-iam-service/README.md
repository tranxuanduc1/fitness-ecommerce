# Auth/IAM Service

## Vai trò

IAM là source of truth cho user identity và RBAC:

```txt
- Đăng ký/đăng nhập user.
- Phát access JWT ký bằng RS256.
- Quản lý opaque refresh session có rotation.
- Quản lý user, role và permission cơ bản.
```

Service được triển khai bằng Go, Chi, GORM và PostgreSQL/pgx tại
[`apps/iam-service`](../../../apps/iam-service/README.md).

## Mô hình xác thực

```txt
- IAM giữ private key; các service khác chỉ giữ public key.
- Service downstream tự kiểm tra signature, issuer, audience và expiry.
- JWT chứa sub (user ID), roles và permissions.
- Request có user tiếp tục truyền user JWT giữa các service.
- Luồng nội bộ không có user dùng X-Internal-Token giữa các service liên quan.
```

Không dùng JWKS, OAuth Client Credentials, token exchange hay service refresh token trong mô hình hiện tại.

## Phase roadmap

```txt
Phase 1: login, logout, refresh token, me endpoint, baseline RBAC
Phase 2: role/permission management và admin policies mở rộng
Phase 3: MFA, session management, token rotation, account recovery
Phase 4: SSO, advanced policy engine, compliance, audit enhancement
```
