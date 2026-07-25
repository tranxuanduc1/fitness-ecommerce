# 04. API Contract - Fitness E-commerce Rebuild

## 1. Mục tiêu

API contract giúp frontend, admin và backend làm việc song song mà không phá boundary.

## 2. Quy ước chung

### Headers

```http
Content-Type: application/json
Accept: application/json
X-Request-Id: req_123
Authorization: Bearer <token>
Idempotency-Key: checkout_session_123
```

### Response format

```json
{
  "success": true,
  "data": {},
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-07-16T00:00:00Z"
  }
}
```

### Error format

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request data"
  }
}
```

## 3. Public API groups

```txt
/api/v1/auth/*         -> Auth/IAM
/api/admin/*           -> Admin ReactJS BFF / admin APIs
/api/content/*         -> Admin ReactJS content APIs
/api/commerce/*        -> Commerce Core
/api/orders/*          -> Order & Payment
/api/notifications/*   -> Notification & Tracking
/api/search/*          -> Search Indexer
```

## 4. Internal API groups

```txt
/api/integrations/*    -> Integration Service
/api/internal/search/* -> Search Indexer reindex
/api/internal/notify/* -> async notification dispatch
```

## 5. API theo service

### Auth/IAM

```txt
POST /api/v1/auth/register
POST /api/v1/auth/login
POST /api/v1/auth/refresh
POST /api/v1/auth/logout
GET  /api/v1/auth/me

GET|POST          /api/v1/admin/users
PATCH             /api/v1/admin/users/:id/status
POST|DELETE       /api/v1/admin/users/:id/roles/:roleId
GET|POST          /api/v1/admin/roles
POST|DELETE       /api/v1/admin/roles/:id/permissions/:permissionId
GET|POST          /api/v1/admin/permissions
```

### Admin ReactJS

```txt
GET  /api/admin/dashboard
GET  /api/content/pages
POST /api/content/pages
PATCH /api/content/pages/:id
POST /api/content/publish
POST /api/content/media
POST /api/content/seo/redirects
```

### Commerce Core

```txt
GET  /api/commerce/products/:sku/price
GET  /api/commerce/products/:sku/availability
GET  /api/commerce/inventory/:sku
POST /api/commerce/cart/items
PATCH /api/commerce/cart/items/:id
POST /api/commerce/cart/apply-coupon
POST /api/commerce/checkout/prepare
POST /api/commerce/inventory/reserve
POST /api/commerce/inventory/release
POST /api/commerce/inventory/adjust
POST /api/commerce/bookings
POST /api/commerce/leads
```

### Order & Payment

```txt
POST /api/orders
GET  /api/orders/:orderCode
POST /api/payments/vnpay/create
POST /api/payments/momo/create
POST /api/payments/bank-transfer/create
POST /api/webhooks/vnpay
POST /api/webhooks/momo
```

### Integration

```txt
POST /api/integrations/logistics/sync
POST /api/integrations/orders/:orderId/export
POST /api/integrations/jobs/:id/retry
GET  /api/integrations/jobs/failed
```

### Notification & Tracking

```txt
POST /api/notifications/email
POST /api/notifications/sms
POST /api/notifications/zns
POST /api/notifications/otp/request
POST /api/notifications/otp/verify
POST /api/tracking/events
```

### Search Indexer

```txt
GET  /api/search/products?q=&category=&price_min=&price_max=&sort=
POST /api/internal/search/reindex/products
POST /api/internal/search/reindex/pages
```

## 6. Idempotency

Các API phải idempotent:

```txt
- create order
- create payment
- webhook receive
- export order to external system
- resend notification
```

## 7. Auth rule

```txt
- Customer auth dùng JWT hoặc cookie HttpOnly tùy frontend.
- Admin auth bắt buộc đi qua Auth/IAM.
- RBAC không được implement riêng trong Commerce Core.
- Admin APIs phải kiểm tra permission theo token/claims từ Auth/IAM.
```
