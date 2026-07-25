# IAM Service

Go service responsible for user authentication, RS256 access tokens, opaque refresh sessions and basic RBAC.

## Architecture

The HTTP adapter depends on application use cases. Application code works with domain objects and repository ports.
GORM models are isolated in `internal/model` and mappings/repositories in `internal/store`; domain packages do not import GORM or Chi.

```text
cmd/api
  -> internal/httpapi
  -> internal/application
  -> internal/domain
  -> internal/store (GORM/PostgreSQL through pgx)
```

Database changes are explicit Goose SQL migrations embedded from `internal/database/migrations`.
GORM `AutoMigrate` is not used.

## Local setup

1. Create the PostgreSQL database. The Compose init script creates it for new volumes. For an existing volume:

   ```bash
   docker exec fitness-ecommerce-postgres createdb -U postgres auth_iam_db
   ```

2. Generate an RSA key pair:

   ```bash
   make iam-keygen
   ```

3. Copy `.env.example` to `.env`, export its variables, and optionally enable the one-time super-admin bootstrap.

4. Run with a local Go installation:

   ```bash
   set -a
   . ./.env
   set +a
   go run ./cmd/api
   ```

   Or use Compose from the repository root:

   ```bash
   BOOTSTRAP_SUPER_ADMIN_ENABLED=true \
   BOOTSTRAP_SUPER_ADMIN_EMAIL=admin@example.com \
   BOOTSTRAP_SUPER_ADMIN_PASSWORD='replace-this-password' \
   make iam-up
   ```

Bootstrap is idempotent. It always reconciles the system roles and IAM permissions; the configured admin is created
only when the email does not already exist.

## Token model

- Access token: RS256 JWT, 15 minutes by default.
- Claims: `sub`, `iss`, `aud`, `jti`, `iat`, `exp`, `roles`, `permissions`.
- Refresh token: random opaque value; only its SHA-256 hash is persisted.
- Refresh rotates atomically. Reusing the old token returns `INVALID_REFRESH_TOKEN`.
- Multiple sessions per user are allowed. Logout revokes one session; disabling a user revokes all refresh sessions.
- Role/status changes do not invalidate an already issued access token. Downstream services may accept it until `exp`.

The IAM private key must never leave this service. Downstream services receive only `keys/public.pem`.

## API

All JSON fields use `camelCase`. Successful responses use `{ "success": true, "data": ..., "meta": ... }`;
errors use a stable `error.code`.

Public authentication:

```text
POST /api/v1/auth/register
POST /api/v1/auth/login
POST /api/v1/auth/refresh
POST /api/v1/auth/logout
GET  /api/v1/auth/me
```

Admin RBAC:

```text
GET|POST       /api/v1/admin/users
GET            /api/v1/admin/users/{id}
PATCH          /api/v1/admin/users/{id}/status
POST|DELETE    /api/v1/admin/users/{id}/roles/{roleId}

GET|POST       /api/v1/admin/roles
GET|PATCH|DELETE /api/v1/admin/roles/{id}
POST|DELETE    /api/v1/admin/roles/{id}/permissions/{permissionId}

GET|POST       /api/v1/admin/permissions
GET|PATCH|DELETE /api/v1/admin/permissions/{id}
```

List endpoints accept `page`, `pageSize`, and `keyword`; users additionally accept `status`.

Health endpoints:

```text
GET /health/live
GET /health/ready
```
