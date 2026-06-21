Dưới đây là bản thiết kế đầy đủ cho stack bạn chọn. Mình sẽ thiết kế theo đúng **Phase 1: Core E-commerce & Foundation** của RFP: website e-commerce chạy được từ **Catalog → Cart/Checkout → Payment → Order confirmation**, có SEO migration/tracking, E-com Hub, D365 slim integration, pricing/promo/virtual stock, booking/lead và nền tảng mở rộng. 

# 1. Kiến trúc tổng thể

```txt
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

Backend chính gồm 6 service:

```txt
1. Catalog & CMS Service             Payload CMS / Strapi
2. Commerce Core Service             Spring Boot
3. Order & Payment Service           Spring Boot
4. Integration Service               Go
5. Notification & Tracking Service   Go
6. Search Indexer Service            Go + Meilisearch
```

Frontend:

```txt
Next.js + React + TypeScript
```

Next.js phù hợp cho storefront vì hệ thống yêu cầu SEO mạnh, SSR/SSG, sitemap, robots, metadata, canonical và schema. Next.js có hỗ trợ SSR, sitemap, robots và Metadata API cho SEO/web shareability. ([Next.js][1])

---

# 2. Tech stack tổng thể

| Layer                    | Công nghệ                                         |
| ------------------------ | ------------------------------------------------- |
| Storefront               | Next.js, React, TypeScript                        |
| UI                       | Tailwind CSS, shadcn/ui                           |
| Form validation          | React Hook Form, Zod                              |
| CMS                      | Payload CMS hoặc Strapi                           |
| Commerce Core            | Java 21, Spring Boot                              |
| Order & Payment          | Java 21, Spring Boot                              |
| Integration Worker       | Go                                                |
| Notification Worker      | Go                                                |
| Search Indexer           | Go                                                |
| Search Engine            | Meilisearch                                       |
| Database                 | PostgreSQL                                        |
| Cache/session/rate limit | Redis                                             |
| Queue/Event              | RabbitMQ                                          |
| Object Storage           | Cloudflare R2 / AWS S3 / MinIO                    |
| CDN/WAF                  | Cloudflare                                        |
| Payment                  | VNPay, MoMo, COD, Bank QR                         |
| ERP                      | Microsoft Dynamics 365 adapter                    |
| Tracking                 | GTM, GA4, Meta Pixel, TikTok Pixel, Zalo tracking |
| Observability            | OpenTelemetry, Prometheus, Grafana, Loki, Sentry  |
| CI/CD                    | GitHub Actions / GitLab CI                        |
| Deploy dev               | Docker Compose                                    |
| Deploy production        | Kubernetes hoặc managed container platform        |

---

# 3. Frontend Storefront

## Công nghệ

```txt
Next.js
React
TypeScript
Tailwind CSS
shadcn/ui
React Hook Form
Zod
TanStack Query
next-intl
GTM dataLayer
```

## Chức năng cần có

### Trang khách hàng

```txt
- Trang chủ
- Category page / PLP
- Product detail page / PDP
- Product compare
- Cart
- Checkout
- Payment result
- Order success
- Order lookup
- Customer account
- Address book
- Booking showroom
- Lead form
- Landing page
- Blog/SEO page nếu cần
```

### SEO

```txt
- SSR/SSG cho trang SEO quan trọng
- Dynamic metadata
- Canonical URL
- Product schema
- Breadcrumb schema
- FAQ schema
- Review schema nếu có review
- Sitemap.xml
- Robots.txt
- Redirect 301
- Open Graph image
```

### Tracking

```txt
- view_item
- view_item_list
- select_item
- add_to_cart
- remove_from_cart
- begin_checkout
- add_shipping_info
- add_payment_info
- purchase
- generate_lead
- booking_showroom
```

## Route gợi ý

```txt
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

# 4. Service 1 — Catalog & CMS Service

## Công nghệ

```txt
Payload CMS hoặc Strapi
Node.js / TypeScript
PostgreSQL
S3/R2/MinIO
Sharp image processing
CDN
```

Mình nghiêng về **Payload CMS** vì nó hợp với Next.js/TypeScript, có thể dùng cho headless CMS, internal tools, headless commerce và digital asset management. Payload cũng có REST/GraphQL API, auth, access control, file upload, image resizing và hỗ trợ Postgres. ([Payload][2])

## Nhiệm vụ chính

```txt
- Page builder
- Landing page
- Banner/slider
- Mega menu
- Product content
- Product media gallery
- SEO metadata
- Redirect 301 mapping
- Sitemap data
- Blog/article
- Media library
- Preview/publish content
```

## Data ownership

Service này sở hữu dữ liệu nội dung:

```txt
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

## Product data nên tách như sau

```txt
Catalog & CMS giữ:
- product display name
- slug
- description
- media
- specification content
- SEO title
- SEO description
- H1/H2
- FAQ content
- landing content

Commerce Core giữ:
- SKU
- base price
- web price
- promo price
- stock
- virtual stock
- coupon rule
- sale status
```

## API chính

```txt
GET /cms/pages/:slug
GET /cms/banners?position=home
GET /cms/menus/main
GET /cms/products/:slug/content
GET /cms/seo/redirect?oldUrl=
GET /cms/sitemap
POST /admin/pages
POST /admin/banners
POST /admin/media
```

---

# 5. Service 2 — Commerce Core Service

## Công nghệ

```txt
Java 21
Spring Boot
Spring Web
Spring Security
Spring Data JPA
PostgreSQL
Redis
Flyway
Bean Validation
OpenAPI/Swagger
Micrometer/OpenTelemetry
```

Spring Boot/Spring Framework hợp với service này vì có transaction management, security, validation và observability tốt. Spring Framework cung cấp abstraction cho transaction management, Spring Security hỗ trợ authentication/authorization và protection against common attacks, Spring MVC có validation cho controller method arguments, còn Spring Boot observability xoay quanh logging, metrics và traces. ([Home][3])

## Nhiệm vụ chính

```txt
- Pricing engine
- Promotion/coupon engine
- Virtual stock
- Cart
- Checkout preparation
- Customer account
- Address book
- Booking showroom
- Lead form
- RBAC cho admin nghiệp vụ
- Audit log
```

## Module bên trong

```txt
commerce-core/
├── pricing
├── promotion
├── inventory
├── cart
├── checkout
├── customer
├── booking
├── lead
├── rbac
├── audit
└── common
```

## Chức năng chi tiết

### Pricing

```txt
- Lưu base price từ D365
- Lưu web price override
- Schedule giá theo thời gian
- MSRP / sale price
- Price history
- Audit log thay đổi giá
```

### Promotion

```txt
- Coupon theo %
- Coupon theo amount
- Min spend
- Time window
- Quota tổng
- Quota theo user/phone
- Áp dụng theo category/product/SKU
- Kiểm tra coupon trong cart/checkout
```

### Virtual stock

```txt
- Stock tổng từ D365
- Safety stock
- Campaign reserved stock
- Available-to-sell stock
- Low stock alert
- Stock snapshot
```

Ví dụ:

```txt
available_stock = d365_stock - safety_stock - reserved_campaign_stock - pending_reserved_stock
```

### Cart

```txt
- Guest cart
- Logged-in cart
- Add item
- Update quantity
- Remove item
- Apply coupon
- Validate price/stock
- Merge guest cart khi login
```

### Checkout preparation

Commerce Core **không tạo order cuối cùng**, mà chuẩn bị checkout:

```txt
- Validate cart
- Calculate subtotal
- Apply promotion
- Calculate discount
- Calculate shipping/install fee
- Check virtual stock
- Reserve stock tạm thời
- Generate checkout summary
```

Sau đó gọi sang **Order & Payment Service** để tạo order/payment.

### Customer

```txt
- Register/login bằng phone OTP hoặc email
- Customer profile
- Address book
- Order history summary
```

### Booking/Lead

```txt
- Form tư vấn nhanh
- Booking showroom
- Chọn sản phẩm muốn thử
- Chọn showroom gần nhất
- Chọn khung giờ
- Lưu UTM source/campaign
- Đẩy event sang Notification/Tracking
```

### Audit log

Audit bắt buộc cho:

```txt
- Sửa giá
- Sửa promotion
- Sửa coupon
- Sửa virtual stock
- Sửa campaign stock
- Sửa role/permission
```

## API chính

```txt
GET    /commerce/products/:sku/price
GET    /commerce/products/:sku/availability
POST   /commerce/cart/items
PATCH  /commerce/cart/items/:id
DELETE /commerce/cart/items/:id
POST   /commerce/cart/apply-coupon
POST   /commerce/checkout/prepare
POST   /commerce/customers/login/otp
POST   /commerce/customers/verify-otp
GET    /commerce/customers/me
POST   /commerce/bookings
POST   /commerce/leads
GET    /admin/prices
POST   /admin/prices/override
POST   /admin/promotions
POST   /admin/coupons
GET    /admin/audit-logs
```

---

# 6. Service 3 — Order & Payment Service

## Công nghệ

```txt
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

## Nhiệm vụ chính

```txt
- Order
- Order item
- Order status
- Order timeline
- Payment transaction
- VNPay webhook
- MoMo webhook
- COD
- Bank transfer QR
- Deposit
- Payment idempotency
- Payment webhook logs
- Publish order events
```

## Vì sao tách riêng?

Order/payment là vùng nhạy cảm nhất. Nó cần consistency, audit, idempotency và transaction rõ ràng.

```txt
Commerce Core = tính toán giỏ hàng, giá, promo, stock
Order & Payment = tạo order, nhận webhook, xác nhận paid, publish event
Integration Go = đẩy order đã paid sang D365
```

## Module bên trong

```txt
order-payment-service/
├── order
├── order_item
├── payment
├── webhook
├── deposit
├── refund
├── invoice
├── timeline
├── idempotency
└── common
```

## Trạng thái order

```txt
PENDING_PAYMENT
PAID
CONFIRMED
PUSHING_TO_D365
D365_SYNCED
PROCESSING
READY_TO_SHIP
SHIPPING
DELIVERED
COMPLETED
CANCELLED
PAYMENT_FAILED
D365_SYNC_FAILED
```

## Payment methods

```txt
VNPay
MoMo
COD
Bank Transfer QR
Deposit
Installment placeholder cho Phase 2
```

## Payment flow

```txt
1. Next.js gọi Commerce Core prepare checkout
2. Commerce Core trả checkout summary
3. Next.js gọi Order & Payment create order
4. Order & Payment tạo:
   - order
   - order_items
   - payment_transaction
5. Trả về payment_url hoặc QR
6. User thanh toán
7. VNPay/MoMo gọi webhook
8. Order & Payment verify signature
9. Check idempotency
10. Update payment = PAID
11. Update order = PAID
12. Publish event order.paid
13. Integration Service consume event để đẩy D365
14. Notification Service gửi email/SMS/ZNS
```

## API chính

```txt
POST /orders
GET  /orders/:orderCode
GET  /orders/lookup?phone=&orderCode=
GET  /orders/:id/timeline

POST /payments/vnpay/create
POST /payments/momo/create
POST /payments/bank-transfer/create

POST /webhooks/vnpay
POST /webhooks/momo

GET  /admin/orders
GET  /admin/orders/:id
PATCH /admin/orders/:id/status
GET  /admin/payments
GET  /admin/payment-webhook-logs
```

## Event publish

```txt
order.created
order.paid
order.cancelled
payment.failed
payment.webhook.received
order.confirmed
```

---

# 7. Service 4 — Integration Service

## Công nghệ

```txt
Go
RabbitMQ consumer
PostgreSQL
Redis
OpenTelemetry
Zap/Zerolog
golang-migrate
Resty hoặc native http client
Cron scheduler
```

## Nhiệm vụ chính

```txt
- D365 adapter
- D365 SKU sync
- D365 base price sync
- D365 inventory sync
- Push paid order sang D365
- Sync order status từ D365 về
- Logistics adapter
- Retry
- Dead-letter queue
- Payment reconciliation worker
- Scheduled jobs
```

## Module bên trong

```txt
integration-service/
├── cmd/
│   ├── worker
│   ├── d365-sync
│   └── reconciliation
├── internal/
│   ├── d365
│   ├── logistics
│   ├── paymentrecon
│   ├── queue
│   ├── retry
│   ├── dlq
│   ├── mapper
│   └── scheduler
```

## D365 sync direction

### D365 → Hub

```txt
- SKU master
- Base price
- Inventory tổng/đa kho
- Order processing status
```

### Hub → D365

```txt
- Sales order paid/confirmed
- Discount/campaign code
- Payment reference
- Customer information
- Delivery/install address
```

## Retry/DLQ rule

```txt
Attempt 1: ngay lập tức
Attempt 2: sau 1 phút
Attempt 3: sau 5 phút
Attempt 4: sau 15 phút
Attempt 5: sau 1 giờ
Fail tiếp: đưa vào DLQ
```

## Event consume

```txt
order.paid
order.confirmed
d365.order.push.requested
inventory.sync.requested
payment.reconciliation.requested
logistics.shipment.requested
```

## Event publish

```txt
d365.order.synced
d365.order.failed
d365.status.updated
inventory.synced
inventory.sync.failed
logistics.status.updated
```

## API nội bộ

```txt
POST /internal/d365/sync-products
POST /internal/d365/sync-prices
POST /internal/d365/sync-inventory
POST /internal/d365/push-order/:orderId
POST /internal/jobs/:id/retry
GET  /internal/jobs/failed
```

---

# 8. Service 5 — Notification & Tracking Service

## Công nghệ

```txt
Go
RabbitMQ consumer
PostgreSQL
Redis
Email provider
SMS provider
Zalo ZNS provider
GA4 Measurement Protocol optional
OpenTelemetry
```

## Nhiệm vụ chính

```txt
- Email order confirmation
- SMS order confirmation
- Zalo ZNS
- OTP
- Lead notification
- Booking confirmation
- Tracking event collector
- Server-side tracking event
- Notification template
- Notification log
```

## Module bên trong

```txt
notification-tracking-service/
├── email
├── sms
├── zns
├── otp
├── template
├── tracking
├── provider
├── queue
└── log
```

## Event consume

```txt
order.created
order.paid
order.cancelled
booking.created
lead.created
otp.requested
tracking.event.created
```

## Notification templates

```txt
ORDER_CREATED_EMAIL
ORDER_PAID_EMAIL
ORDER_PAID_SMS
BOOKING_CONFIRMATION
LEAD_INTERNAL_ALERT
OTP_SMS
OTP_ZNS
```

## API chính

```txt
POST /notifications/email
POST /notifications/sms
POST /notifications/zns
POST /otp/request
POST /otp/verify
POST /tracking/events
GET  /admin/notification-logs
GET  /admin/tracking-events
```

## Tracking events cần lưu

```txt
view_item
add_to_cart
begin_checkout
purchase
generate_lead
booking_showroom
payment_success
payment_failed
```

---

# 9. Service 6 — Search Indexer Service

## Công nghệ

```txt
Go
Meilisearch
RabbitMQ consumer
PostgreSQL read/internal API
Redis optional
```

Meilisearch phù hợp cho search/filter vì hỗ trợ full-text search, filtering, faceting và sorting. ([Meilisearch][4])

## Nhiệm vụ chính

```txt
- Sync product index
- Sync category index
- Update searchable attributes
- Update filterable attributes
- Update sortable attributes
- Rebuild index
- Search/filter support
```

## Product index nên chứa

```json
{
  "id": "sku_001",
  "sku": "KS-GM-001",
  "slug": "ghe-massage-fitness-x",
  "name": "Ghế massage Fitness X",
  "category_ids": ["ghe-massage"],
  "brand": "Fitness",
  "price": 29900000,
  "sale_price": 24900000,
  "rating": 4.8,
  "is_active": true,
  "is_in_stock": true,
  "features": ["zero_gravity", "heat", "bluetooth"],
  "created_at": "2026-06-20T00:00:00Z",
  "bestseller_score": 98
}
```

## Filter/sort cần có

```txt
Filter:
- category
- price range
- brand
- features
- rating
- stock availability
- promotion badge

Sort:
- bestseller
- newest
- price asc
- price desc
- rating
```

## Event consume

```txt
product.created
product.updated
product.deleted
price.updated
inventory.updated
promotion.updated
```

## API chính

```txt
GET  /search/products?q=&category=&price_min=&price_max=&sort=
POST /internal/search/reindex/products
POST /internal/search/reindex/categories
```

---

# 10. Database ownership

Nên tách ownership rõ để tránh service ghi lung tung vào DB của nhau.

## Catalog & CMS DB

```txt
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

## Commerce Core DB

```txt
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

## Order & Payment DB

```txt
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

## Integration DB

```txt
d365_sync_jobs
d365_sync_logs
external_payloads
retry_jobs
dead_letter_jobs
logistics_jobs
payment_reconciliation_jobs
```

## Notification & Tracking DB

```txt
notification_templates
notification_logs
otp_sessions
tracking_events
lead_notifications
```

## Search

```txt
Meilisearch indexes:
- products
- categories
- pages optional
```

---

# 11. Event design qua RabbitMQ

## Exchange

```txt
ecommerce.events
```

## Routing keys

```txt
product.created
product.updated
price.updated
inventory.updated
promotion.updated

cart.created
checkout.prepared

order.created
order.paid
order.cancelled
order.confirmed

payment.webhook.received
payment.failed

booking.created
lead.created

d365.order.synced
d365.order.failed
d365.status.updated

notification.email.requested
notification.sms.requested
notification.zns.requested

tracking.event.created
```

## Queues

```txt
integration.d365.queue
integration.logistics.queue
integration.reconciliation.queue
notification.queue
search.indexer.queue
tracking.queue
dead-letter.queue
```

## Event payload chuẩn

```json
{
  "event_id": "evt_123",
  "event_type": "order.paid",
  "occurred_at": "2026-06-20T10:00:00Z",
  "source": "order-payment-service",
  "trace_id": "trace_abc",
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "payment_id": "pay_001"
  }
}
```

---

# 12. Luồng chính của hệ thống

## Luồng xem sản phẩm

```txt
User
→ Next.js
→ Search Service / Catalog & CMS
→ Commerce Core lấy giá + tồn kho nếu cần
→ Render PLP/PDP chuẩn SEO
→ Push view_item/view_item_list tracking
```

## Luồng add cart

```txt
User
→ Next.js
→ Commerce Core
→ Validate SKU, price, stock
→ Add item to cart
→ Return cart summary
→ Push add_to_cart tracking
```

## Luồng checkout/payment

```txt
User
→ Next.js
→ Commerce Core /checkout/prepare
→ Commerce Core tính giá, promo, stock, shipping/install fee
→ Next.js gọi Order & Payment /orders
→ Order & Payment tạo order PENDING_PAYMENT
→ Order & Payment tạo payment transaction
→ User thanh toán VNPay/MoMo
→ Payment gateway gọi webhook
→ Order & Payment verify webhook
→ Mark order PAID
→ Publish order.paid
→ Integration Service push D365
→ Notification Service gửi email/SMS/ZNS
→ Tracking purchase
```

## Luồng D365 sync

```txt
D365
→ Integration Service scheduled sync
→ Commerce Core internal API update SKU/price/inventory
→ Commerce Core publish product/price/inventory updated
→ Search Indexer update Meilisearch
→ Storefront hiển thị dữ liệu mới
```

## Luồng booking showroom

```txt
User
→ Next.js booking form
→ Commerce Core tạo booking
→ Publish booking.created
→ Notification Service gửi xác nhận
→ Tracking generate_lead / booking_showroom
→ Optional: Integration Service đẩy CRM/call center
```

---

# 13. API Gateway / Routing

Phase 1 có thể chưa cần Kong hay Spring Cloud Gateway. Dùng Cloudflare/Nginx routing là đủ.

```txt
/api/cms/*              → Catalog & CMS
/api/commerce/*         → Commerce Core
/api/orders/*           → Order & Payment
/api/payments/*         → Order & Payment
/api/search/*           → Search API
/api/notifications/*    → Notification Service
/api/integrations/*     → Integration Service internal only
```

Production nên chặn external access vào:

```txt
- Integration Service
- Search Indexer internal endpoints
- RabbitMQ management
- Internal admin APIs
```

---

# 14. Authentication & Authorization

## Customer auth

```txt
- Phone OTP
- Email/password optional
- JWT access token ngắn hạn
- Refresh token HttpOnly Secure SameSite cookie
- Guest cart session
```

## Admin auth

```txt
- Email/password
- 2FA optional
- RBAC
- Audit log
```

## Roles

```txt
IT_ADMIN
CONTENT_MARKETING
SALES_CSKH
FINANCE_VIEWER
ORDER_MANAGER
PROMOTION_MANAGER
```

## Permission ví dụ

```txt
CONTENT_MARKETING:
- manage pages
- manage banners
- manage media
- manage SEO metadata
- không được sửa payment/order

PROMOTION_MANAGER:
- manage price override
- manage promotion
- manage coupon
- xem audit log liên quan

FINANCE_VIEWER:
- view orders
- view payments
- export report
- không update order/payment

IT_ADMIN:
- full access
- retry integration jobs
- manage roles
```

---

# 15. Security requirements

Cần có tối thiểu:

```txt
- HTTPS
- WAF/CDN
- Security headers
- CORS strict
- Rate limit
- Input validation
- SQL injection prevention
- XSS protection
- CSRF protection nếu dùng cookie
- Webhook signature verification
- Idempotency key
- RBAC
- Audit log
- Secrets management
- SAST/DAST basic
```

## Rate limit nên áp dụng cho

```txt
- OTP request
- Login
- Payment webhook
- Checkout
- Lead form
- Booking form
- Search API nếu bị abuse
```

## Sensitive data

```txt
- Không log full payment payload chứa dữ liệu nhạy cảm
- Không lưu card information
- Mask phone/email khi cần
- Mã hóa secrets
- Audit tất cả thao tác admin quan trọng
```

---

# 16. SEO Migration & Technical SEO

RFP yêu cầu SEO migration rất mạnh: redirect 301, sitemap/robots, canonical/schema, giữ metadata cũ, tracking continuity. 

## Module cần có

```txt
seo_redirects
seo_metadata
sitemap_entries
legacy_url_mapping
seo_audit_logs
```

## Chức năng

```txt
- Import URL cũ
- Map old URL → new URL
- Redirect 301 không tạo redirect chain
- Theo dõi 404
- Generate sitemap
- Generate robots.txt
- Canonical URL
- Product schema
- Breadcrumb schema
- FAQ schema
- Review schema nếu có
- Preserve title/meta/H1/alt text
```

## Admin SEO

```txt
- Màn hình quản lý redirect 301
- Màn hình metadata
- Import CSV URL mapping
- Export 404 report
- Redirect hit count
```

---

# 17. Tracking & Analytics

## Client-side

```txt
- GTM
- GA4
- Meta Pixel
- TikTok Pixel
- Zalo tracking
```

## Server-side/internal

```txt
- tracking_events table
- event collector API
- purchase event log
- lead source attribution
- UTM source/campaign/medium
```

## Data layer chuẩn

```js
window.dataLayer.push({
  event: "purchase",
  ecommerce: {
    transaction_id: "KS202606200001",
    value: 24900000,
    currency: "VND",
    items: [
      {
        item_id: "KS-GM-001",
        item_name: "Ghế massage Fitness X",
        price: 24900000,
        quantity: 1
      }
    ]
  }
})
```

---

# 18. Observability

## Công nghệ

```txt
OpenTelemetry
Prometheus
Grafana
Loki
Sentry
```

## Metrics quan trọng

```txt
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

## Logs cần có

```txt
- request log
- payment webhook log
- D365 sync log
- admin audit log
- notification log
- queue retry/DLQ log
```

## Trace cần có

```txt
Next.js request
→ Commerce Core
→ Order & Payment
→ RabbitMQ
→ Integration Service
→ D365
```

---

# 19. Deployment

## Dev / local

```txt
docker-compose.yml:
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

## Production

```txt
Cloudflare CDN/WAF
Kubernetes hoặc managed containers
Managed PostgreSQL nếu có ngân sách
Redis managed hoặc self-host
RabbitMQ cluster hoặc managed broker
S3/R2 object storage
Grafana/Prometheus/Loki/Sentry
CI/CD GitHub Actions
```

## Deployment strategy

```txt
- Rolling deployment
- Blue-green cho storefront nếu cần
- Database migration bằng Flyway/golang-migrate
- Backup trước migration
- Rollback plan
```

---

# 20. Repository structure gợi ý

```txt
fitness-ecommerce/
├── apps/
│   ├── storefront-nextjs/
│   ├── catalog-cms/
│   ├── commerce-core-spring/
│   ├── order-payment-spring/
│   ├── integration-service-go/
│   ├── notification-tracking-go/
│   └── search-indexer-go/
├── packages/
│   ├── shared-contracts/
│   ├── event-schemas/
│   └── api-clients/
├── infra/
│   ├── docker-compose/
│   ├── k8s/
│   ├── terraform/
│   └── monitoring/
└── docs/
    ├── architecture.md
    ├── api-contracts.md
    ├── event-contracts.md
    ├── runbook.md
    └── go-live-checklist.md
```

---

# 21. Phase 1 scope nên triển khai theo thứ tự

## Milestone 1 — Foundation

```txt
- Docker Compose
- PostgreSQL/Redis/RabbitMQ/Meilisearch
- Auth admin/customer
- Basic CMS
- Product/category model
- Next.js layout
```

## Milestone 2 — Catalog & SEO

```txt
- PLP/PDP
- Product content
- Media
- SEO metadata
- Sitemap/robots
- Redirect 301
- Search/filter
```

## Milestone 3 — Cart & Checkout

```txt
- Cart
- Pricing
- Promotion
- Virtual stock
- Checkout prepare
- Create order
```

## Milestone 4 — Payment

```txt
- VNPay
- MoMo
- COD
- Bank QR
- Webhook
- Idempotency
- Order timeline
```

## Milestone 5 — D365 Integration

```txt
- Sync SKU
- Sync base price
- Sync inventory
- Push paid order
- Retry/DLQ
- Sync order status
```

## Milestone 6 — Notification/Tracking/Go-live

```txt
- Email/SMS/ZNS
- GTM/GA4 ecommerce events
- Tracking event collector
- Monitoring
- Security baseline
- Go-live checklist
```

---

# 22. Bản chốt công nghệ theo service

| Service                 | Tech chính                 | DB/storage        | Queue/cache              | Vai trò                                        |
| ----------------------- | -------------------------- | ----------------- | ------------------------ | ---------------------------------------------- |
| Storefront              | Next.js, React, TypeScript | None              | CDN cache                | UI, SEO, checkout UX                           |
| Catalog & CMS           | Payload CMS / Strapi       | PostgreSQL, S3/R2 | Optional Redis           | CMS, page builder, SEO, media                  |
| Commerce Core           | Spring Boot, Java 21       | PostgreSQL        | Redis, RabbitMQ producer | Pricing, promo, cart, stock, customer, booking |
| Order & Payment         | Spring Boot, Java 21       | PostgreSQL        | Redis, RabbitMQ producer | Order, payment, webhook, timeline              |
| Integration             | Go                         | PostgreSQL        | RabbitMQ, Redis          | D365, logistics, retry, DLQ                    |
| Notification & Tracking | Go                         | PostgreSQL        | RabbitMQ, Redis          | Email, SMS, ZNS, tracking                      |
| Search Indexer          | Go + Meilisearch           | Meilisearch       | RabbitMQ                 | Search/filter/index sync                       |

---

# 23. Câu mô tả ngắn để bạn dùng khi trình bày

```txt
Hệ thống được thiết kế theo kiến trúc headless e-commerce. 
Frontend dùng Next.js để đảm bảo SSR/SEO, Core Web Vitals và tracking continuity. 
Backend được chia thành 6 service: Catalog & CMS cho content/SEO/media, Commerce Core bằng Spring Boot cho pricing/promotion/cart/virtual stock, Order & Payment bằng Spring Boot cho order/payment/webhook, Integration Service bằng Go cho D365/logistics/retry/DLQ, Notification & Tracking bằng Go cho email/SMS/ZNS/tracking, và Search Indexer bằng Go kết hợp Meilisearch cho search/filter sản phẩm.

Spring Boot được dùng cho các service có nhiều business rule và transaction. 
Go được dùng cho các service async, integration, worker và indexing. 
D365 không nằm trong realtime checkout path; chỉ nhận order khi đã paid/confirmed thông qua queue và Integration Service.
```

Tóm lại, thiết kế này là hợp lý cho Phase 1 vì nó có đủ separation of concerns: **Next.js lo experience/SEO, CMS lo content, Spring Boot lo nghiệp vụ transaction, Go lo async/integration, RabbitMQ lo event/retry, PostgreSQL lo source of truth, Meilisearch lo search/filter, D365 chỉ là system of record phía ERP.**

[1]: https://nextjs.org/docs/pages/building-your-application/rendering/server-side-rendering?utm_source=chatgpt.com "Server-side Rendering (SSR)"
[2]: https://payloadcms.com/docs/getting-started/what-is-payload?utm_source=chatgpt.com "What is Payload? | Documentation"
[3]: https://docs.spring.io/spring-framework/reference/data-access/transaction.html?utm_source=chatgpt.com "Transaction Management :: Spring Framework"
[4]: https://www.meilisearch.com/?utm_source=chatgpt.com "Meilisearch: Unified Search & AI Retrieval Platform"
