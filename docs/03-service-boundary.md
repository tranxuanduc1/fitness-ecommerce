# 03. Service Boundary - Fitness E-commerce Rebuild

## 1. Mục đích

Tài liệu này khóa ranh giới trách nhiệm giữa các app/service.

Nguyên tắc:

```txt
- Mỗi service sở hữu data của mình.
- Không ghi chéo database.
- Giao tiếp qua API hoặc event.
- Auth/RBAC nằm trong Auth/IAM, không nằm trong Commerce Core.
- Content management nằm trong Admin ReactJS.
```

## 2. Danh sách service

```txt
1. Next.js Storefront
2. Admin ReactJS
3. Auth/IAM Service
4. Commerce Core Service
5. Order & Payment Service
6. Integration Service
7. Notification & Tracking Service
8. Search Indexer Service
```

## 3. Boundary theo service

### 3.1 Next.js Storefront

```txt
Sở hữu: UI, route, client state, tracking trigger logic
Không sở hữu: giá cuối, tồn kho cuối, order, payment, RBAC
Gọi được: Auth/IAM, Commerce Core, Order & Payment, Search, Notification public APIs
```

### 3.2 Admin ReactJS

```txt
Sở hữu: admin UI, content workflow, form state, dashboard
Sở hữu data domain: page, banner, menu, media, SEO metadata, redirect 301, article
Không sở hữu: login logic, token store, price engine, order payment
Gọi được: Auth/IAM, content/admin APIs, Commerce Core admin APIs, Order admin APIs
```

### 3.3 Auth/IAM Service

```txt
Sở hữu: user identity, credential, token, session, role, permission, policy
Không sở hữu: product, cart, order, payment, content
Gọi được: register, login, refresh, logout, current user và quản trị RBAC
```

### 3.4 Commerce Core Service

```txt
Sở hữu: price, promotion, stock, inventory reservation/release/adjustment, cart, checkout prep, customer profile, address book, booking, lead
Không sở hữu: auth, RBAC, order finalization, payment gateway webhook
```

### 3.5 Order & Payment Service

```txt
Sở hữu: order, payment transaction, webhook log, timeline, refund, cancel, invoice snapshot
Không sở hữu: cart engine, auth, RBAC, content admin
```

### 3.6 Integration Service

```txt
Sở hữu: logistics/external export job, retry, DLQ, reconciliation, external adapter
Không sở hữu: real-time checkout state, auth, content
```

### 3.7 Notification & Tracking Service

```txt
Sở hữu: notification template, notification log, OTP session, tracking event
Không sở hữu: order state, price, content publishing
```

### 3.8 Search Indexer Service

```txt
Sở hữu: search document, reindex job, index config
Không sở hữu: source-of-truth product data
```

## 4. Source of truth

```txt
Content/admin data      -> Admin ReactJS
Identity/RBAC           -> Auth/IAM
Price/promo/stock/cart/inventory -> Commerce Core
Order/payment           -> Order & Payment
Logistics/external sync  -> Integration Service
Notification/OTP/tracking -> Notification & Tracking
Search read model       -> Search Indexer
```

## 5. Interaction rules

```txt
- HTTP API cho request cần phản hồi ngay.
- RabbitMQ cho tác vụ async.
- Event phải idempotent.
- External system không được block checkout.
```

## 6. Mapping theo phase

### Phase 1

```txt
- Storefront và admin shell chạy được
- Auth/IAM login và RBAC nền tảng
- Commerce Core tính giá/stock/cart/checkout prep
- Order & Payment tạo order và nhận webhook
- Integration export sang hệ thống ngoài nếu cần
- Notification gửi email/SMS/OTP cơ bản
- Search index và search/filter cơ bản
```

### Phase 2

```txt
- Admin workflow hoàn thiện hơn
- Permission matrix chi tiết hơn
- Promotion và stock rule nâng cao
- Refund/cancel/timeline hoàn chỉnh hơn
```

### Phase 3

```txt
- Automation, retry policy, audit mở rộng
- Search tuning và analytics event rộng hơn
- Monitoring và operational tooling
```

### Phase 4

```txt
- Policy hardening
- SSO/MFA/advanced access control
- Compliance and enterprise readiness
```
