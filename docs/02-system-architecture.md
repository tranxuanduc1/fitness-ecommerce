# 02. System Architecture — Fitness E-commerce Rebuild

## 1. Architecture Overview

Hệ thống **Fitness E-commerce Rebuild** được thiết kế theo hướng **headless e-commerce** và **service-oriented architecture**.

Mục tiêu chính là tách rõ:

```txt id="chmtlj"
- Frontend experience
- Content management
- Commerce business logic
- Order/payment consistency
- External system integration
- Notification/tracking
- Search/indexing
```

Kiến trúc tổng thể:

```txt id="y7fod8"
[Customer Browser]
        |
        v
[Cloudflare CDN/WAF]
        |
        v
[Next.js Storefront]
        |
        |------------------|------------------|------------------|
        v                  v                  v                  v
[Catalog & CMS]   [Commerce Core]   [Order & Payment]   [Search API/Meilisearch]
        |                  |                  |
        |                  |                  v
        |                  |          [RabbitMQ Events]
        |                  |                  |
        |                  |------------------|
        |                                     |
        v                                     v
[PostgreSQL]                         [Integration Service - Go]
                                             |
                                             |---- D365 ERP
                                             |---- Logistics
                                             |---- Payment reconciliation
                                             |
                                             v
                               [Notification & Tracking - Go]
```

Các service chính:

```txt id="idw1yx"
1. Catalog & CMS Service
2. Commerce Core Service
3. Order & Payment Service
4. Integration Service
5. Notification & Tracking Service
6. Search Indexer Service
```

Frontend:

```txt id="f26glg"
Next.js + React + TypeScript
```

---

## 2. Architecture Goals

Kiến trúc này cần đạt các mục tiêu sau:

```txt id="vobleg"
- Tối ưu SEO cho website e-commerce.
- Cho phép marketing team chỉnh nội dung nhanh qua CMS.
- Tách nghiệp vụ commerce khỏi content.
- Tách order/payment khỏi cart/checkout để đảm bảo consistency.
- Không phụ thuộc realtime vào D365 trong checkout path.
- Dùng event-driven architecture cho integration, notification và search index.
- Có retry và DLQ cho các tác vụ external integration.
- Có observability từ đầu: logs, metrics, traces.
- Có security baseline: WAF, HTTPS, RBAC, audit log, rate limit, webhook verification.
- Có khả năng scale từng service độc lập.
```

---

## 3. High-level Component View

### 3.1 Customer Browser

Customer Browser là nơi khách hàng tương tác với website.

Chức năng chính:

```txt id="do0ibd"
- Browse product
- Search/filter product
- View product detail
- Add to cart
- Checkout
- Payment
- Order lookup
- Booking showroom
- Submit lead form
```

Browser không xử lý business logic quan trọng. Toàn bộ tính toán giá, promotion, stock, order và payment phải được xử lý ở backend.

---

### 3.2 Cloudflare CDN/WAF

Cloudflare nằm trước hệ thống để xử lý:

```txt id="ye5a6e"
- CDN cache
- WAF
- DDoS protection
- TLS termination
- Static asset caching
- Basic bot protection
- Security rules
```

Cloudflare giúp giảm tải cho hệ thống backend và bảo vệ các endpoint public.

Các endpoint public cần đi qua CDN/WAF:

```txt id="d700im"
- Storefront pages
- Product pages
- Search API
- Cart API
- Checkout API
- Lead form API
- Booking form API
```

Các endpoint internal không được expose public:

```txt id="ww0v5x"
- Integration internal APIs
- Search reindex APIs
- RabbitMQ management
- Internal admin APIs
- D365 sync APIs
```

---

### 3.3 Next.js Storefront

Next.js Storefront là frontend chính cho customer-facing website.

Vai trò:

```txt id="e36yqy"
- Render website cho customer.
- Tối ưu SEO bằng SSR/SSG/ISR.
- Hiển thị catalog, product, cart, checkout.
- Gửi tracking event tới GTM/dataLayer.
- Gọi backend APIs qua API Gateway hoặc direct routing.
- Xử lý payment result page.
```

Next.js không chịu trách nhiệm:

```txt id="zh7ezh"
- Tính giá cuối cùng.
- Validate promotion cuối cùng.
- Validate stock cuối cùng.
- Tạo order trực tiếp trong database.
- Verify payment webhook.
```

Route chính:

```txt id="smqomc"
/
 /san-pham
 /danh-muc/[slug]
 /san-pham/[slug]
 /so-sanh
 /cart
 /checkout
 /payment/result
 /order/success
 /tra-cuu-don-hang
 /tai-khoan
 /booking-showroom
 /landing/[slug]
```

---

### 3.4 Catalog & CMS Service

Catalog & CMS Service quản lý content, SEO, media và page builder.

Tech stack:

```txt id="w7tmz7"
Payload CMS hoặc Strapi
Node.js / TypeScript
PostgreSQL
Object Storage: S3/R2/MinIO
CDN
```

Vai trò:

```txt id="jzsqe5"
- Page builder
- Landing page
- Banner/slider
- Menu
- Product content
- Product media gallery
- SEO metadata
- Redirect 301
- Sitemap data
- Blog/article
- Media library
```

Service này sở hữu content data:

```txt id="r6rqp1"
pages
page_blocks
banners
menus
media
product_content
seo_metadata
seo_redirects
articles
```

Catalog & CMS chỉ quản lý nội dung hiển thị của sản phẩm, không quản lý giá, stock, cart, checkout hoặc order.

---

### 3.5 Commerce Core Service

Commerce Core là service xử lý nghiệp vụ commerce trước order.

Tech stack:

```txt id="ka47ln"
Java 21
Spring Boot
Spring Web
Spring Security
Spring Data JPA
PostgreSQL
Redis
RabbitMQ producer
Flyway
OpenAPI/Swagger
OpenTelemetry
```

Vai trò:

```txt id="vgaork"
- Product commercial data
- SKU
- Pricing
- Promotion
- Coupon
- Virtual stock
- Cart
- Checkout preparation
- Customer
- Address book
- Booking
- Lead
- Commerce RBAC
- Audit log
```

Commerce Core chịu trách nhiệm cho:

```txt id="uoqrcy"
- Validate cart.
- Calculate price.
- Apply promotion/coupon.
- Check virtual stock.
- Reserve stock temporarily.
- Generate checkout summary.
```

Commerce Core không tạo order cuối cùng. Sau khi checkout được chuẩn bị, Storefront hoặc BFF sẽ gọi sang **Order & Payment Service** để tạo order.

---

### 3.6 Order & Payment Service

Order & Payment Service xử lý order lifecycle và payment consistency.

Tech stack:

```txt id="pg9m33"
Java 21
Spring Boot
Spring Web
Spring Security
Spring Data JPA
PostgreSQL
Redis
RabbitMQ producer
Flyway
OpenAPI/Swagger
OpenTelemetry
```

Vai trò:

```txt id="gbkdke"
- Create order
- Order item
- Order status
- Order timeline
- Payment transaction
- VNPay webhook
- MoMo webhook
- COD
- Bank transfer QR
- Deposit
- Idempotency
- Payment webhook log
- Publish order/payment events
```

Order/payment là vùng nhạy cảm nên được tách riêng để đảm bảo:

```txt id="nyjmwn"
- Consistency
- Auditability
- Idempotency
- Transaction boundary rõ ràng
- Payment webhook safety
```

Order & Payment publish event sau các hành động quan trọng:

```txt id="jy2iy8"
order.created
order.paid
order.cancelled
payment.failed
payment.webhook.received
order.confirmed
```

---

### 3.7 Integration Service

Integration Service xử lý tích hợp với external systems.

Tech stack:

```txt id="dl5uy3"
Go
RabbitMQ consumer
PostgreSQL
Redis
OpenTelemetry
Zap/Zerolog
golang-migrate
Cron scheduler
HTTP client
```

Vai trò:

```txt id="ov79js"
- D365 adapter
- D365 SKU sync
- D365 base price sync
- D365 inventory sync
- Push paid/confirmed order to D365
- Sync order status from D365
- Logistics adapter
- Retry
- Dead-letter queue
- Payment reconciliation
- Scheduled jobs
```

Integration Service consume events như:

```txt id="v7xo07"
order.paid
order.confirmed
inventory.sync.requested
payment.reconciliation.requested
logistics.shipment.requested
```

Integration Service publish events như:

```txt id="gcsgz8"
d365.order.synced
d365.order.failed
d365.status.updated
inventory.synced
inventory.sync.failed
logistics.status.updated
```

D365 không nằm trong realtime checkout path. Checkout vẫn phải hoàn thành được ngay cả khi D365 chậm hoặc tạm lỗi.

---

### 3.8 Notification & Tracking Service

Notification & Tracking Service xử lý gửi thông báo và lưu tracking events.

Tech stack:

```txt id="y8pzx8"
Go
RabbitMQ consumer
PostgreSQL
Redis
Email provider
SMS provider
Zalo ZNS provider
OpenTelemetry
```

Vai trò:

```txt id="sh5m33"
- Email
- SMS
- Zalo ZNS
- OTP
- Notification template
- Notification log
- Lead notification
- Booking confirmation
- Tracking event collector
- Server-side tracking log
```

Service này consume events như:

```txt id="dhe0zd"
order.created
order.paid
order.cancelled
booking.created
lead.created
otp.requested
tracking.event.created
```

Notification failure không được làm fail order. Nếu gửi email/SMS/ZNS lỗi, hệ thống cần log lỗi và retry nếu cần.

---

### 3.9 Search Indexer Service

Search Indexer Service xử lý đồng bộ dữ liệu sang Meilisearch.

Tech stack:

```txt id="i4xr0r"
Go
Meilisearch
RabbitMQ consumer
Redis optional
```

Vai trò:

```txt id="smgk63"
- Product index sync
- Category index sync
- Search/filter support
- Update searchable attributes
- Update filterable attributes
- Update sortable attributes
- Reindex job
```

Search service consume events như:

```txt id="q5vc11"
product.created
product.updated
product.deleted
price.updated
inventory.updated
promotion.updated
```

Search index không phải source of truth. Source of truth vẫn là Catalog & CMS và Commerce Core.

---

## 4. Logical Architecture

Logical architecture được chia thành các layer:

```txt id="uoqyiy"
Presentation Layer
    ↓
API / Routing Layer
    ↓
Business Services Layer
    ↓
Data Layer
    ↓
Integration Layer
    ↓
Observability & Security Layer
```

### 4.1 Presentation Layer

Bao gồm:

```txt id="d39zqz"
- Next.js Storefront
- CMS Admin UI
- Internal Admin UI
```

Nhiệm vụ:

```txt id="dc73gb"
- Hiển thị dữ liệu.
- Nhận input từ user/admin.
- Gọi API backend.
- Không chứa business rule quan trọng.
```

### 4.2 API / Routing Layer

Phase 1 có thể dùng Cloudflare/Nginx routing thay vì API Gateway phức tạp.

Routing gợi ý:

```txt id="wy5qj8"
/api/cms/*              → Catalog & CMS
/api/commerce/*         → Commerce Core
/api/orders/*           → Order & Payment
/api/payments/*         → Order & Payment
/api/search/*           → Search API
/api/notifications/*    → Notification & Tracking
/api/integrations/*     → Integration Service internal only
```

Production cần chặn public access vào endpoint internal.

### 4.3 Business Services Layer

Bao gồm:

```txt id="p2p3c8"
- Catalog & CMS
- Commerce Core
- Order & Payment
- Integration Service
- Notification & Tracking
- Search Indexer
```

Mỗi service có responsibility và data ownership riêng.

### 4.4 Data Layer

Bao gồm:

```txt id="fli5hl"
- PostgreSQL
- Redis
- RabbitMQ
- Meilisearch
- Object Storage
```

Vai trò:

```txt id="zq8bz9"
PostgreSQL      → source of truth cho transactional/service data
Redis           → cache, rate limit, session, temporary reservation
RabbitMQ        → event-driven communication
Meilisearch     → product search/filter index
Object Storage  → media files, product images, CMS assets
```

### 4.5 Integration Layer

Bao gồm:

```txt id="rnotf7"
- D365 ERP
- Payment gateways
- Logistics systems
- Email provider
- SMS provider
- Zalo ZNS
- Analytics platforms
```

Integration layer không nên làm ảnh hưởng trực tiếp đến checkout realtime nếu external system bị chậm.

### 4.6 Observability & Security Layer

Bao gồm:

```txt id="kfu624"
- OpenTelemetry
- Prometheus
- Grafana
- Loki
- Sentry
- Cloudflare WAF
- RBAC
- Audit log
- Rate limit
- Secret management
```

---

## 5. Deployment Architecture

### 5.1 Local Development

Local development dùng Docker Compose.

Services cần có:

```txt id="bkbx0v"
- nextjs-storefront
- catalog-cms
- commerce-core
- order-payment
- integration-service
- notification-tracking
- search-indexer
- postgres
- redis
- rabbitmq
- meilisearch
- minio
```

Mục tiêu local:

```txt id="sgngbh"
- Developer có thể chạy toàn bộ hệ thống trên máy local.
- Có mock D365/payment/logistics khi cần.
- Có sample data.
- Có seed script.
- Có local observability cơ bản nếu cần.
```

### 5.2 Staging

Staging mô phỏng production ở quy mô nhỏ.

Staging cần có:

```txt id="dl4f6y"
- Domain staging riêng.
- Database staging riêng.
- Payment sandbox.
- D365 sandbox/mock.
- Object storage staging.
- Monitoring riêng.
- Test data gần giống production.
```

Mục tiêu staging:

```txt id="kmbwet"
- QA test end-to-end flow.
- Test payment sandbox.
- Test D365 sync.
- Test SEO redirect.
- Test tracking.
- Test deployment/migration.
```

### 5.3 Production

Production deployment:

```txt id="yfovdc"
Cloudflare CDN/WAF
        |
        v
Kubernetes / Managed Container Platform
        |
        |-- Next.js Storefront
        |-- Catalog & CMS
        |-- Commerce Core
        |-- Order & Payment
        |-- Integration Service
        |-- Notification & Tracking
        |-- Search Indexer
        |
        |-- PostgreSQL
        |-- Redis
        |-- RabbitMQ
        |-- Meilisearch
        |-- Object Storage
        |
        |-- Observability Stack
```

Production nên ưu tiên managed service nếu ngân sách cho phép:

```txt id="e0kmzx"
- Managed PostgreSQL
- Managed Redis
- Managed RabbitMQ hoặc cloud message broker
- Cloud object storage
- Managed monitoring hoặc self-hosted monitoring stack
```

---

## 6. Runtime Communication

Hệ thống dùng 2 kiểu communication chính:

```txt id="rfcckz"
1. Synchronous communication qua HTTP API
2. Asynchronous communication qua RabbitMQ events
```

---

### 6.1 Synchronous HTTP Communication

Dùng cho request cần phản hồi ngay:

```txt id="h05vj4"
- Storefront lấy content từ CMS
- Storefront lấy product/search data
- Storefront add cart
- Storefront prepare checkout
- Storefront create order
- Storefront lookup order
- Admin quản lý content/order/payment/promotion
```

Ví dụ:

```txt id="oqghgh"
Next.js
→ Commerce Core
→ Return cart summary
```

```txt id="r9c6bu"
Next.js
→ Order & Payment
→ Create order
→ Return order code/payment URL
```

---

### 6.2 Asynchronous Event Communication

Dùng cho tác vụ không cần block request chính:

```txt id="f7sj30"
- Push order to D365
- Send email/SMS/ZNS
- Update search index
- Payment reconciliation
- Logistics sync
- Tracking processing
```

Ví dụ:

```txt id="a3r0br"
Order & Payment
→ publish order.paid
→ RabbitMQ
→ Integration Service pushes order to D365
→ Notification Service sends confirmation
```

Event-driven giúp:

```txt id="zvud14"
- Giảm coupling giữa service.
- Tránh external system làm chậm checkout.
- Dễ retry khi lỗi.
- Dễ scale worker theo queue lag.
- Dễ mở rộng thêm consumer mới.
```

---

## 7. Main Data Flows

### 7.1 Product Display Flow

```txt id="qurebo"
Customer Browser
→ Cloudflare
→ Next.js Storefront
→ Catalog & CMS for content
→ Search Service/Meilisearch for listing/search
→ Commerce Core for price/stock if needed
→ Render page
→ Tracking event
```

Giải thích:

```txt id="z5nucu"
- Catalog & CMS trả về content, image, SEO.
- Search Service trả về danh sách sản phẩm phù hợp filter/search.
- Commerce Core trả về giá và trạng thái tồn kho.
- Next.js render HTML tối ưu SEO.
```

---

### 7.2 Add to Cart Flow

```txt id="cmwkdv"
Customer
→ Next.js
→ Commerce Core
→ Validate SKU
→ Validate price
→ Validate virtual stock
→ Create/update cart item
→ Return cart summary
→ Tracking add_to_cart
```

Commerce Core là nơi validate cuối cùng. Frontend chỉ hiển thị, không được tin tưởng dữ liệu giá/stock từ client.

---

### 7.3 Checkout Preparation Flow

```txt id="febjk1"
Customer
→ Next.js
→ Commerce Core /checkout/prepare
→ Validate cart
→ Calculate subtotal
→ Apply promotion/coupon
→ Check virtual stock
→ Reserve stock temporarily
→ Return checkout summary
```

Checkout preparation tạo ra checkout summary, nhưng chưa tạo order chính thức.

---

### 7.4 Create Order Flow

```txt id="gduzxu"
Next.js
→ Order & Payment /orders
→ Validate checkout session
→ Create order
→ Create order items
→ Create payment transaction
→ Return order code and payment info
→ Publish order.created
```

Order & Payment là source of truth cho order.

---

### 7.5 Payment Webhook Flow

```txt id="ep2new"
Payment Gateway
→ Order & Payment webhook endpoint
→ Verify signature
→ Check idempotency
→ Store webhook log
→ Update payment transaction
→ Update order status
→ Publish payment/order event
```

Yêu cầu quan trọng:

```txt id="e70isg"
- Webhook phải idempotent.
- Không xử lý webhook nếu signature không hợp lệ.
- Không update order sai trạng thái.
- Phải lưu webhook log để debug.
```

---

### 7.6 D365 Order Sync Flow

```txt id="bj3d85"
Order & Payment
→ publish order.paid/order.confirmed
→ RabbitMQ
→ Integration Service
→ Transform internal order to D365 payload
→ Call D365 API
→ Save sync log
→ Publish d365.order.synced or d365.order.failed
```

Nếu D365 lỗi:

```txt id="hi1l8f"
- Retry theo retry policy.
- Nếu vượt retry limit, đưa vào DLQ.
- Admin có thể inspect và retry lại.
```

---

### 7.7 Notification Flow

```txt id="ylckj0"
Order & Payment / Commerce Core
→ publish event
→ RabbitMQ
→ Notification & Tracking Service
→ Load template
→ Send email/SMS/ZNS
→ Store notification log
```

Notification failure không được rollback order.

---

### 7.8 Search Index Flow

```txt id="z3n9y9"
Catalog/Commerce Core
→ publish product/price/inventory event
→ RabbitMQ
→ Search Indexer
→ Build product document
→ Update Meilisearch index
```

Search index có thể eventually consistent. Nếu index cập nhật trễ vài giây thì chấp nhận được trong Phase 1.

---

## 8. Event Architecture

### 8.1 RabbitMQ Exchange

Exchange chính:

```txt id="qa50g3"
ecommerce.events
```

Exchange type:

```txt id="llr67z"
topic
```

Lý do dùng topic exchange:

```txt id="de95d0"
- Cho phép route event theo routing key.
- Dễ thêm consumer mới.
- Dễ tách queue theo nghiệp vụ.
```

---

### 8.2 Routing Keys

Nhóm product/catalog:

```txt id="c0f4fk"
product.created
product.updated
product.deleted
category.updated
```

Nhóm commerce:

```txt id="bcezpe"
price.updated
inventory.updated
promotion.updated
cart.created
checkout.prepared
```

Nhóm order/payment:

```txt id="n9t660"
order.created
order.paid
order.cancelled
order.confirmed
payment.webhook.received
payment.failed
```

Nhóm integration:

```txt id="qnj2t5"
d365.order.synced
d365.order.failed
d365.status.updated
inventory.synced
inventory.sync.failed
```

Nhóm notification/tracking:

```txt id="r7n55d"
notification.email.requested
notification.sms.requested
notification.zns.requested
tracking.event.created
lead.created
booking.created
```

---

### 8.3 Queues

```txt id="brsojn"
integration.d365.queue
integration.logistics.queue
integration.reconciliation.queue
notification.queue
search.indexer.queue
tracking.queue
dead-letter.queue
```

---

### 8.4 Standard Event Envelope

Tất cả event nên dùng format thống nhất:

```json id="qq7f51"
{
  "event_id": "evt_123",
  "event_type": "order.paid",
  "occurred_at": "2026-06-20T10:00:00Z",
  "source": "order-payment-service",
  "trace_id": "trace_abc",
  "version": 1,
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "payment_id": "pay_001"
  }
}
```

Field bắt buộc:

```txt id="j2bdkn"
- event_id
- event_type
- occurred_at
- source
- trace_id
- version
- data
```

---

## 9. Data Architecture

### 9.1 Database-per-service Ownership

Về mặt logic, mỗi service sở hữu data riêng.

```txt id="pgu7f3"
Catalog & CMS DB
Commerce Core DB
Order & Payment DB
Integration DB
Notification & Tracking DB
Meilisearch Indexes
```

Trong local/dev có thể dùng chung một PostgreSQL instance nhưng tách schema/database. Trong production nên cân nhắc tách database hoặc schema theo service tùy chi phí và vận hành.

---

### 9.2 Ownership Rule

Rule quan trọng:

```txt id="jt0k57"
Service khác không được ghi trực tiếp vào database của service còn lại.
```

Ví dụ:

```txt id="w4hy98"
- Order & Payment không ghi trực tiếp vào carts table.
- Commerce Core không ghi trực tiếp vào orders table.
- Integration Service không ghi trực tiếp vào order table nếu không thông qua API/event hợp lệ.
- Search Indexer không phải source of truth.
```

---

### 9.3 Data Ownership Summary

Catalog & CMS owns:

```txt id="z2hi9p"
pages
page_blocks
banners
menus
media
product_content
seo_metadata
seo_redirects
articles
```

Commerce Core owns:

```txt id="zo5vli"
customers
customer_addresses
products_commercial
skus
prices
price_overrides
promotions
coupons
coupon_usages
inventory_snapshots
virtual_stock_rules
carts
cart_items
checkout_sessions
bookings
leads
audit_logs
roles
permissions
admin_users
```

Order & Payment owns:

```txt id="go5s63"
orders
order_items
order_timelines
payments
payment_transactions
payment_webhook_logs
deposit_rules
refunds
idempotency_keys
```

Integration owns:

```txt id="xznmn0"
d365_sync_jobs
d365_sync_logs
external_payloads
retry_jobs
dead_letter_jobs
logistics_jobs
payment_reconciliation_jobs
```

Notification & Tracking owns:

```txt id="a3i3d4"
notification_templates
notification_logs
otp_sessions
tracking_events
lead_notifications
```

Search owns:

```txt id="ztr4zj"
Meilisearch indexes:
- products
- categories
- pages optional
```

---

## 10. Caching Architecture

### 10.1 CDN Cache

Cloudflare cache dùng cho:

```txt id="demujl"
- Static assets
- Product images
- CMS media
- Public landing pages
- Some SEO pages if safe
```

Không cache các response nhạy cảm:

```txt id="twb4t4"
- Cart
- Checkout
- Customer profile
- Order detail
- Payment result personalized data
```

---

### 10.2 Redis Cache

Redis dùng cho:

```txt id="w25cav"
- Session/cache
- OTP rate limit
- Login rate limit
- Cart temporary data if needed
- Checkout session
- Temporary stock reservation
- API response cache for safe data
- Distributed lock if needed
```

Các key ví dụ:

```txt id="i8qs2x"
otp:phone:{phone}
rate_limit:login:{ip}
rate_limit:otp:{phone}
checkout_session:{session_id}
stock_reservation:{sku}:{session_id}
```

---

### 10.3 Search Cache

Search nên ưu tiên Meilisearch thay vì cache SQL query phức tạp.

Có thể cache một số query phổ biến:

```txt id="lcaf6s"
- Homepage product blocks
- Bestseller products
- Category landing product list
```

---

## 11. Security Architecture

### 11.1 Public vs Internal Boundary

Public services/endpoints:

```txt id="xrw3eo"
- Next.js Storefront
- Public CMS content APIs
- Public Commerce APIs
- Public Order lookup APIs
- Payment webhook endpoints
- Tracking event endpoint
```

Internal-only services/endpoints:

```txt id="u3t8zv"
- Integration Service internal APIs
- D365 sync APIs
- Reindex APIs
- Retry/DLQ admin APIs
- RabbitMQ management
- Database
- Redis
- Meilisearch admin APIs
```

---

### 11.2 Authentication

Customer auth:

```txt id="mklmxd"
- Phone OTP
- Email/password optional
- JWT access token short-lived
- Refresh token in HttpOnly Secure SameSite cookie
- Guest cart session
```

Admin auth:

```txt id="vp8evu"
- Email/password
- 2FA optional
- RBAC
- Audit log
```

---

### 11.3 Authorization

Admin roles:

```txt id="fq4u54"
IT_ADMIN
CONTENT_MARKETING
SALES_CSKH
FINANCE_VIEWER
ORDER_MANAGER
PROMOTION_MANAGER
```

Rule:

```txt id="bxyy1j"
- Content Marketing không được sửa order/payment.
- Finance Viewer chỉ xem payment/order report, không update trạng thái.
- Promotion Manager được sửa promotion/coupon/price override.
- IT Admin được retry job, quản lý role và cấu hình hệ thống.
```

---

### 11.4 API Security

Yêu cầu tối thiểu:

```txt id="vbox6k"
- HTTPS only
- Strict CORS
- Security headers
- Input validation
- Rate limit
- Request size limit
- SQL injection prevention
- XSS protection
- CSRF protection if cookie-based auth is used
- Webhook signature verification
- Idempotency key for payment/order APIs
```

---

### 11.5 Sensitive Data Handling

Quy tắc:

```txt id="gbd88b"
- Không lưu card information.
- Không log full payment payload chứa dữ liệu nhạy cảm.
- Mask phone/email trong log khi cần.
- Secrets không commit vào source code.
- Secrets dùng environment variable hoặc secret manager.
- Admin action quan trọng phải có audit log.
```

---

## 12. Observability Architecture

### 12.1 Logging

Logs cần có:

```txt id="gvwboe"
- Request log
- Error log
- Payment webhook log
- D365 sync log
- Notification log
- Queue retry/DLQ log
- Admin audit log
```

Log nên có:

```txt id="pvq9nc"
- timestamp
- service_name
- environment
- trace_id
- request_id
- user_id/admin_id if available
- action
- status
- error_code
- error_message
```

---

### 12.2 Metrics

Metrics quan trọng:

```txt id="m3lh7d"
http_request_duration
http_5xx_rate
checkout_success_rate
payment_success_rate
payment_webhook_failed_count
d365_sync_failed_count
d365_sync_retry_count
queue_lag
notification_failed_count
search_latency
cart_abandonment_rate
```

---

### 12.3 Tracing

Trace quan trọng:

```txt id="e5ej77"
Next.js request
→ Commerce Core
→ Order & Payment
→ RabbitMQ
→ Integration Service
→ D365
```

Trace giúp debug các lỗi như:

```txt id="s34sy3"
- Checkout chậm.
- Payment paid nhưng order chưa update.
- Order paid nhưng chưa sync D365.
- Notification không gửi.
- Search index cập nhật chậm.
```

---

### 12.4 Alerting

Alert tối thiểu:

```txt id="hyeg3u"
- HTTP 5xx rate cao.
- Payment webhook failed tăng bất thường.
- D365 sync failed tăng bất thường.
- Queue lag cao.
- Notification failed cao.
- Search latency cao.
- Database connection high.
- Disk usage high.
- Redis unavailable.
- RabbitMQ unavailable.
```

---

## 13. Reliability Design

### 13.1 Idempotency

Idempotency bắt buộc cho:

```txt id="o7xqnr"
- Create order
- Payment webhook
- Payment reconciliation
- D365 push order
- Notification send if provider supports idempotency
```

Ví dụ idempotency key:

```txt id="d33y23"
payment_gateway + transaction_id
order_code + payment_method
event_id
external_request_id
```

---

### 13.2 Retry Policy

Retry dùng cho external integration:

```txt id="bx2ov3"
Attempt 1: immediately
Attempt 2: after 1 minute
Attempt 3: after 5 minutes
Attempt 4: after 15 minutes
Attempt 5: after 1 hour
Then: move to DLQ
```

Không retry vô hạn để tránh spam external system.

---

### 13.3 Dead-letter Queue

DLQ dùng cho:

```txt id="lxrwn8"
- D365 sync failed
- Logistics sync failed
- Notification failed after retry
- Invalid event payload
- Unexpected integration error
```

Admin cần có khả năng:

```txt id="nx8r08"
- View failed job.
- View error reason.
- View payload summary.
- Retry job.
- Mark as resolved.
```

---

### 13.4 Graceful Degradation

Một số failure không được làm sập toàn bộ flow:

```txt id="u7t2et"
- D365 lỗi: order vẫn được tạo, sync retry sau.
- Notification lỗi: order vẫn thành công, notification retry sau.
- Search index lỗi: checkout không bị ảnh hưởng.
- Tracking lỗi: không ảnh hưởng trải nghiệm checkout.
```

---

## 14. Scalability Design

### 14.1 Scale Storefront

```txt id="w3bno1"
- CDN cache static assets.
- SSR/ISR cho SEO pages.
- Scale Next.js horizontally.
```

### 14.2 Scale Commerce Core

```txt id="f9c9pj"
- Scale app instances horizontally.
- Use Redis for cache/rate limit.
- Optimize PostgreSQL indexes.
- Keep transaction boundary short.
```

### 14.3 Scale Order & Payment

```txt id="sqd13i"
- Scale app instances horizontally.
- Ensure idempotency for webhook.
- Use database transaction carefully.
- Avoid long external calls inside DB transaction.
```

### 14.4 Scale Integration Workers

```txt id="jj39ew"
- Scale by queue lag.
- Separate queues by domain.
- Use retry and DLQ.
- Avoid blocking one integration because another integration is slow.
```

### 14.5 Scale Search

```txt id="8w70bg"
- Use Meilisearch for product search.
- Reindex asynchronously.
- Avoid complex search directly on PostgreSQL for storefront traffic.
```

---

## 15. Technology Decision Summary

### 15.1 Next.js for Storefront

Reason:

```txt id="s3pl4l"
- Strong SEO support.
- SSR/SSG/ISR support.
- Good React ecosystem.
- Suitable for e-commerce storefront.
- Easy integration with tracking and analytics.
```

### 15.2 Payload CMS / Strapi for CMS

Reason:

```txt id="t7h84h"
- Faster content management setup.
- Page/content/media management.
- Good fit for marketing team.
- Avoid building custom CMS from scratch in Phase 1.
```

### 15.3 Spring Boot for Commerce Core and Order & Payment

Reason:

```txt id="ylm9l9"
- Strong transaction management.
- Strong validation/security ecosystem.
- Suitable for complex business rules.
- Good for order/payment consistency.
- Good observability support.
```

### 15.4 Go for Integration, Notification and Search Indexer

Reason:

```txt id="p3t3wr"
- Lightweight service.
- Good concurrency model.
- Suitable for workers.
- Suitable for queue consumers.
- Good for integration jobs, retry, DLQ and indexing.
```

### 15.5 RabbitMQ for Events

Reason:

```txt id="h2j5y5"
- Good for async processing.
- Supports routing by topic.
- Good enough for Phase 1.
- Easier operational model than Kafka for this scale.
```

### 15.6 Meilisearch for Product Search

Reason:

```txt id="nomd4y"
- Fast full-text search.
- Good filtering/faceting.
- Easier to operate than Elasticsearch for Phase 1.
- Suitable for e-commerce product search.
```

---

## 16. Architecture Constraints

Các constraint cần tôn trọng:

```txt id="s000l1"
- D365 không nằm trong realtime checkout path.
- Search index không phải source of truth.
- Service không ghi trực tiếp database của service khác.
- Payment webhook phải verify signature.
- Payment webhook phải idempotent.
- Admin action quan trọng phải audit.
- External integration phải có retry/DLQ.
- Notification failure không được rollback order.
- Tracking failure không được ảnh hưởng checkout.
- Frontend không được tin tưởng giá/stock từ client.
```

---

## 17. Architecture Risks

### 17.1 Service Complexity

Risk:

```txt id="p0s47t"
Tách nhiều service làm tăng complexity trong development, deployment và debugging.
```

Mitigation:

```txt id="yjc85p"
- Chốt API contract.
- Chốt event schema.
- Dùng monorepo hoặc repo convention rõ.
- Có docker-compose local.
- Có distributed tracing.
```

### 17.2 D365 Dependency

Risk:

```txt id="xezrtf"
D365 chậm, lỗi hoặc API không ổn định.
```

Mitigation:

```txt id="kytc8g"
- Không đặt D365 trong checkout realtime.
- Dùng queue.
- Retry/DLQ.
- Sync log.
- Manual retry.
```

### 17.3 SEO Migration

Risk:

```txt id="spiff0"
Rebuild website có thể làm mất organic traffic.
```

Mitigation:

```txt id="o2mzu1"
- URL mapping.
- Redirect 301.
- Preserve metadata.
- Sitemap/robots.
- 404 monitoring.
```

### 17.4 Payment Consistency

Risk:

```txt id="xm2ncn"
Khách đã thanh toán nhưng order không cập nhật đúng.
```

Mitigation:

```txt id="re1guo"
- Webhook idempotency.
- Payment webhook log.
- Reconciliation worker.
- Manual admin review.
```

---

## 18. Architecture Decision Records to Create

Sau tài liệu này, nên tạo thêm ADR cho các quyết định quan trọng:

```txt id="u4g3jn"
ADR-001: Use Next.js for Storefront
ADR-002: Use Payload CMS or Strapi for CMS
ADR-003: Use Spring Boot for Commerce Core
ADR-004: Use Spring Boot for Order & Payment
ADR-005: Use Go for Integration Workers
ADR-006: Use RabbitMQ for Event-driven Communication
ADR-007: Use Meilisearch for Product Search
ADR-008: Keep D365 out of Realtime Checkout Path
ADR-009: Use Database-per-service Ownership
ADR-010: Use Cloudflare as CDN/WAF
```

---

## 19. Summary

System architecture của Fitness E-commerce Rebuild được thiết kế theo hướng:

```txt id="c9rlcr"
Next.js Storefront
→ Backend services
→ PostgreSQL/Redis/RabbitMQ/Meilisearch
→ External systems
```

Các nguyên tắc chính:

```txt id="xq0f42"
- Next.js xử lý trải nghiệm và SEO.
- CMS xử lý content, media và SEO metadata.
- Commerce Core xử lý price, promotion, stock, cart và checkout preparation.
- Order & Payment xử lý order, payment, webhook và order lifecycle.
- Integration Service xử lý D365, logistics, retry, DLQ và reconciliation.
- Notification & Tracking xử lý email, SMS, ZNS, OTP và tracking events.
- Search Indexer xử lý product indexing và search/filter.
```

Kiến trúc này phù hợp cho Phase 1 vì nó giữ được balance giữa:

```txt id="a0yudc"
- Tốc độ triển khai.
- Rõ ràng về ownership.
- Khả năng mở rộng.
- Khả năng vận hành.
- Khả năng tích hợp với D365.
- Khả năng bảo vệ SEO khi rebuild.
```
