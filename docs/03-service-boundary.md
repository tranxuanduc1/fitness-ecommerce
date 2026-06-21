Dưới đây là bản `docs/03-service-boundary.md`. Tài liệu này nằm giữa `02-system-architecture.md` và `04-api-contract.md`, dùng để khóa rõ ranh giới trách nhiệm giữa 6 service trong kiến trúc đã chốt. 

# 03. Service Boundary — Fitness E-commerce Rebuild

## 1. Purpose

Tài liệu này định nghĩa **service boundary** cho hệ thống **Fitness E-commerce Rebuild**.

Mục tiêu:

```txt id="0j6glh"
- Xác định rõ service nào chịu trách nhiệm nghiệp vụ nào.
- Xác định rõ service nào sở hữu dữ liệu nào.
- Tránh nhiều service cùng ghi chung một loại dữ liệu.
- Tránh tách service sai dẫn đến coupling cao.
- Làm nền cho API contract, event contract và database design.
```

Các service chính:

```txt id="giyx7c"
1. Catalog & CMS Service
2. Commerce Core Service
3. Order & Payment Service
4. Integration Service
5. Notification & Tracking Service
6. Search Indexer Service
```

Frontend:

```txt id="fbje3s"
Next.js Storefront
```

---

## 2. Core Boundary Principles

### 2.1 Service Owns Its Data

Mỗi service sở hữu data của mình.

Rule:

```txt id="baebmy"
Service khác không được ghi trực tiếp vào database của service còn lại.
```

Ví dụ:

```txt id="zj5s07"
- Commerce Core không ghi trực tiếp vào orders table.
- Order & Payment không ghi trực tiếp vào carts table.
- Integration Service không tự sửa order status bằng cách ghi database Order Service.
- Search Indexer không phải source of truth.
```

---

### 2.2 Communicate Through API or Event

Service giao tiếp qua:

```txt id="w8qs2e"
- HTTP API
- RabbitMQ event
```

Không giao tiếp qua:

```txt id="e85sl2"
- Shared database write
- Direct table access
- Copy logic tùy tiện giữa service
```

---

### 2.3 Clear Source of Truth

Mỗi loại dữ liệu chỉ nên có một source of truth.

Ví dụ:

```txt id="rr9lkm"
Product content       → Catalog & CMS
Price / promotion     → Commerce Core
Cart / checkout prep  → Commerce Core
Order / payment       → Order & Payment
D365 sync job         → Integration Service
Notification log      → Notification & Tracking
Search document       → Meilisearch index, but not source of truth
```

---

### 2.4 Synchronous vs Asynchronous Boundary

HTTP API dùng khi cần kết quả ngay:

```txt id="sgboku"
- Get page content
- Get price
- Add to cart
- Prepare checkout
- Create order
- Lookup order
```

Event dùng khi không cần block request chính:

```txt id="h2tls6"
- Push order to D365
- Send notification
- Update search index
- Tracking event processing
- Payment reconciliation
```

---

### 2.5 External Systems Should Not Block Checkout

D365, logistics, notification provider và tracking platform không được nằm trong realtime checkout path.

Rule:

```txt id="nbl9q6"
Checkout/order creation không được fail chỉ vì D365, email, SMS, ZNS hoặc tracking provider bị lỗi.
```

---

## 3. Service Boundary Overview

```txt id="fxrrqy"
[Next.js Storefront]
        |
        |--- reads content/search/commerce/order APIs
        |
        v
[Catalog & CMS] -------- product/content/SEO/media
[Commerce Core] -------- price/promo/stock/cart/checkout/customer/lead/booking
[Order & Payment] ------ order/payment/webhook/timeline
[Integration] ---------- D365/logistics/retry/DLQ/reconciliation
[Notification] --------- email/SMS/ZNS/OTP/tracking
[Search Indexer] ------- product/category index sync
```

---

## 4. Next.js Storefront Boundary

### 4.1 Responsibility

Next.js Storefront chịu trách nhiệm:

```txt id="tuyay3"
- Customer-facing UI
- Page routing
- SEO rendering
- Product listing UI
- Product detail UI
- Cart UI
- Checkout UI
- Payment result UI
- Order lookup UI
- Lead form UI
- Booking showroom UI
- Client-side tracking dataLayer
```

### 4.2 Owns

Frontend không sở hữu business data.

Nó chỉ sở hữu:

```txt id="ekdcl8"
- UI components
- Route structure
- Client state
- Form state
- Tracking trigger logic
- Presentation logic
```

### 4.3 Can Call

```txt id="pb5pqs"
- Catalog & CMS public APIs
- Search public APIs
- Commerce Core public APIs
- Order & Payment public APIs
- Notification/Tracking public APIs
```

### 4.4 Must Not Do

```txt id="yqwsg3"
- Không tự tính final price.
- Không tự quyết định promotion hợp lệ.
- Không tự quyết định stock hợp lệ.
- Không tự tạo order trực tiếp.
- Không verify payment webhook.
- Không tin dữ liệu giá/stock từ client.
```

### 4.5 Example Correct Flow

```txt id="m57aax"
User add to cart
→ Next.js sends sku + quantity
→ Commerce Core validates price/stock
→ Commerce Core returns cart summary
→ Next.js displays result
```

### 4.6 Example Wrong Flow

```txt id="ixw3d4"
Next.js lấy price từ page
→ tự nhân quantity
→ gửi grand_total sang Order Service
→ Order Service tin grand_total từ client
```

Lý do sai:

```txt id="r5jqv8"
Client không đáng tin cậy. Giá cuối cùng phải được tính ở backend.
```

---

## 5. Catalog & CMS Service Boundary

### 5.1 Responsibility

Catalog & CMS Service chịu trách nhiệm:

```txt id="au8hhw"
- Page builder
- Landing page
- Banner/slider
- Menu
- Product display content
- Product media
- Product specification content
- SEO metadata
- Redirect 301
- Sitemap data
- Blog/article
- Media library
- Preview/publish content
```

### 5.2 Owns Data

Catalog & CMS sở hữu:

```txt id="w2cve7"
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

Product content thuộc CMS:

```txt id="pbcw5w"
- display_name
- slug
- description
- short_description
- media gallery
- specification content
- SEO title
- SEO description
- canonical URL
- H1/H2
- FAQ
- landing content
```

### 5.3 Does Not Own

Catalog & CMS không sở hữu:

```txt id="tftxpe"
- SKU commercial data
- Base price
- Web price
- Promotion
- Coupon
- Stock
- Virtual stock
- Cart
- Checkout session
- Order
- Payment
```

### 5.4 Provides APIs

Public APIs:

```txt id="kzzti3"
GET /api/v1/cms/pages/{slug}
GET /api/v1/cms/banners
GET /api/v1/cms/menus/main
GET /api/v1/cms/products/{slug}/content
GET /api/v1/cms/seo/redirect
GET /api/v1/cms/sitemap
```

Admin APIs:

```txt id="ss64qi"
POST /api/v1/admin/cms/pages
POST /api/v1/admin/cms/banners
POST /api/v1/admin/cms/media
POST /api/v1/admin/cms/seo/redirects
```

### 5.5 Publishes Events

```txt id="tn7ogf"
cms.page.published
cms.page.updated
cms.product_content.updated
cms.media.updated
cms.seo_metadata.updated
cms.redirect.updated
```

### 5.6 Consumes Events

Có thể consume:

```txt id="mmy50o"
product.created
product.updated
product.deleted
```

Mục đích:

```txt id="wge6nk"
- Gắn content với product/SKU.
- Biết product nào còn active để quản lý content.
```

### 5.7 Must Not Do

```txt id="b0mbxc"
- Không tính giá.
- Không validate coupon.
- Không validate stock.
- Không tạo cart.
- Không tạo order.
- Không xử lý payment.
- Không push order sang D365.
```

---

## 6. Commerce Core Service Boundary

### 6.1 Responsibility

Commerce Core Service chịu trách nhiệm:

```txt id="r40gjq"
- Product commercial data
- SKU
- Pricing
- Web price override
- Promotion
- Coupon
- Virtual stock
- Cart
- Checkout preparation
- Customer
- Address book
- Booking showroom
- Lead form
- Commerce RBAC
- Audit log cho thao tác commerce
```

### 6.2 Owns Data

Commerce Core sở hữu:

```txt id="eiuw20"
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

### 6.3 Owns Business Logic

Commerce Core sở hữu các business rule:

```txt id="y5d4u4"
- Tính giá hiện tại.
- Áp dụng promotion.
- Validate coupon.
- Validate cart item.
- Validate virtual stock.
- Reserve stock tạm thời.
- Prepare checkout summary.
- Merge guest cart sau login.
- Quản lý customer profile.
- Quản lý address book.
- Tạo booking.
- Tạo lead.
```

### 6.4 Does Not Own

Commerce Core không sở hữu:

```txt id="pk1w0a"
- Product rich content
- SEO metadata
- Order lifecycle
- Payment transaction
- Payment webhook
- D365 sync job
- Notification delivery
- Search index
```

### 6.5 Provides APIs

Public APIs:

```txt id="skcmou"
GET    /api/v1/commerce/products/{sku}/price
GET    /api/v1/commerce/products/{sku}/availability
GET    /api/v1/commerce/cart
POST   /api/v1/commerce/cart/items
PATCH  /api/v1/commerce/cart/items/{item_id}
DELETE /api/v1/commerce/cart/items/{item_id}
POST   /api/v1/commerce/cart/apply-coupon
POST   /api/v1/commerce/checkout/prepare
POST   /api/v1/commerce/customers/login/otp
POST   /api/v1/commerce/customers/verify-otp
GET    /api/v1/commerce/customers/me
POST   /api/v1/commerce/bookings
POST   /api/v1/commerce/leads
```

Internal APIs:

```txt id="felq79"
GET  /api/v1/internal/commerce/checkout-sessions/{checkout_session_id}
POST /api/v1/internal/commerce/stock-reservations/commit
POST /api/v1/internal/commerce/stock-reservations/release
POST /api/v1/internal/commerce/products/sync-from-d365
POST /api/v1/internal/commerce/prices/sync-from-d365
POST /api/v1/internal/commerce/inventory/sync-from-d365
```

Admin APIs:

```txt id="v0n5e2"
GET  /api/v1/admin/prices
POST /api/v1/admin/prices/override
POST /api/v1/admin/promotions
POST /api/v1/admin/coupons
GET  /api/v1/admin/leads
GET  /api/v1/admin/bookings
GET  /api/v1/admin/audit-logs
```

### 6.6 Publishes Events

```txt id="vr5ck9"
product.created
product.updated
price.updated
inventory.updated
promotion.updated
coupon.updated
cart.created
cart.updated
checkout.prepared
lead.created
booking.created
customer.created
```

### 6.7 Consumes Events

```txt id="et3vvc"
d365.product.synced
d365.price.synced
d365.inventory.synced
order.cancelled
payment.failed
```

Mục đích:

```txt id="qo3jr9"
- Cập nhật SKU/price/inventory từ D365.
- Release stock reservation khi order/payment fail.
```

### 6.8 Must Not Do

```txt id="gm62wd"
- Không tạo order cuối cùng.
- Không xử lý payment webhook.
- Không gọi trực tiếp payment gateway để verify payment.
- Không gửi email/SMS/ZNS trực tiếp.
- Không ghi trực tiếp vào order database.
- Không ghi trực tiếp vào integration database.
```

### 6.9 Boundary Example

Correct:

```txt id="lsw5tm"
Commerce Core prepare checkout
→ Order & Payment create order using checkout_session_id
→ Order & Payment asks Commerce Core to validate checkout session
```

Wrong:

```txt id="we02s4"
Commerce Core tự insert order vào orders table của Order Service
```

---

## 7. Order & Payment Service Boundary

### 7.1 Responsibility

Order & Payment Service chịu trách nhiệm:

```txt id="f2ppcp"
- Order creation
- Order item snapshot
- Order code generation
- Order status
- Order timeline
- Payment transaction
- Payment method
- VNPay webhook
- MoMo webhook
- COD
- Bank transfer QR
- Deposit
- Payment idempotency
- Payment webhook logs
- Publish order/payment events
```

### 7.2 Owns Data

Order & Payment sở hữu:

```txt id="stfxis"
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

### 7.3 Owns Business Logic

```txt id="fpw7h7"
- Tạo order từ checkout session hợp lệ.
- Snapshot order items tại thời điểm tạo order.
- Quản lý order status transition.
- Tạo payment transaction.
- Verify payment webhook.
- Idempotent payment update.
- Tạo order timeline.
- Publish order.paid/order.created/payment.failed events.
```

### 7.4 Does Not Own

Order & Payment không sở hữu:

```txt id="fmwjas"
- Product content
- SEO
- Product price master
- Promotion rule master
- Coupon rule master
- Cart
- Checkout preparation
- D365 sync implementation
- Notification delivery
- Search index
```

Order item có thể lưu snapshot của product name, SKU, price tại thời điểm order, nhưng không trở thành source of truth cho product catalog.

### 7.5 Provides APIs

Public APIs:

```txt id="fo895w"
POST /api/v1/orders
GET  /api/v1/orders/{order_code}
GET  /api/v1/orders/lookup
GET  /api/v1/orders/{order_id}/timeline

POST /api/v1/payments/vnpay/create
POST /api/v1/payments/momo/create
POST /api/v1/payments/bank-transfer/create

POST /api/v1/webhooks/vnpay
POST /api/v1/webhooks/momo
```

Admin APIs:

```txt id="zvq3t5"
GET   /api/v1/admin/orders
GET   /api/v1/admin/orders/{order_id}
PATCH /api/v1/admin/orders/{order_id}/status
GET   /api/v1/admin/payments
GET   /api/v1/admin/payment-webhook-logs
```

Internal APIs:

```txt id="lotwd7"
GET  /api/v1/internal/orders/{order_id}
POST /api/v1/internal/orders/{order_id}/mark-d365-synced
POST /api/v1/internal/orders/{order_id}/mark-d365-failed
```

### 7.6 Calls Other Services

Order & Payment có thể gọi:

```txt id="r9psy7"
- Commerce Core: validate checkout session
- Commerce Core: commit/release stock reservation
```

Không nên gọi trực tiếp:

```txt id="r2dqpg"
- D365
- Email/SMS/ZNS providers
- Meilisearch
```

### 7.7 Publishes Events

```txt id="jrvebz"
order.created
order.paid
order.confirmed
order.cancelled
payment.webhook.received
payment.succeeded
payment.failed
order.d365_sync_requested
```

### 7.8 Consumes Events

Có thể consume:

```txt id="rx87p2"
d365.order.synced
d365.order.failed
```

Mục đích:

```txt id="s8ee40"
- Update order integration status.
- Add order timeline entry.
```

### 7.9 Must Not Do

```txt id="s95hba"
- Không tính lại promotion rule master.
- Không quản lý product content.
- Không push D365 trực tiếp nếu đã có Integration Service.
- Không gửi notification trực tiếp.
- Không ghi cart database.
```

### 7.10 Boundary Example

Correct:

```txt id="xb9ozh"
Payment webhook received
→ Order & Payment verifies signature
→ Update payment/order
→ Publish order.paid
→ Integration pushes to D365
→ Notification sends confirmation
```

Wrong:

```txt id="p0h8jl"
Payment webhook received
→ Order & Payment gọi email provider trực tiếp
→ Order & Payment gọi D365 trực tiếp
```

Lý do sai:

```txt id="ws8ftu"
Order & Payment sẽ bị coupling với external systems và khó retry/DLQ.
```

---

## 8. Integration Service Boundary

### 8.1 Responsibility

Integration Service chịu trách nhiệm:

```txt id="pe5xx9"
- D365 adapter
- D365 SKU sync
- D365 base price sync
- D365 inventory sync
- Push paid/confirmed order to D365
- Sync order status from D365
- Logistics adapter
- Payment reconciliation worker
- Retry jobs
- Dead-letter queue
- Scheduled jobs
- External payload mapping
```

### 8.2 Owns Data

Integration Service sở hữu:

```txt id="iozled"
d365_sync_jobs
d365_sync_logs
external_mappings
external_payloads
retry_jobs
dead_letter_jobs
logistics_jobs
payment_reconciliation_jobs
```

### 8.3 Owns Business Logic

```txt id="q7rwhm"
- Map internal product/order format to D365 format.
- Map D365 response to internal format.
- Manage sync job lifecycle.
- Retry failed external calls.
- Move failed jobs to DLQ.
- Reconcile payment status.
- Sync inventory/price/product from D365.
```

### 8.4 Does Not Own

Integration Service không sở hữu:

```txt id="n9xh17"
- Product content
- Price business rule master
- Cart
- Checkout
- Order source of truth
- Payment source of truth
- Notification template
- Search index
```

### 8.5 Provides APIs

Internal APIs:

```txt id="r257zh"
POST /api/v1/internal/integrations/d365/sync-products
POST /api/v1/internal/integrations/d365/sync-prices
POST /api/v1/internal/integrations/d365/sync-inventory
POST /api/v1/internal/integrations/d365/push-order/{order_id}
GET  /api/v1/internal/integrations/jobs/failed
POST /api/v1/internal/integrations/jobs/{job_id}/retry
GET  /api/v1/internal/integrations/jobs/{job_id}
```

Admin-facing APIs through Admin Gateway:

```txt id="jfe6l4"
GET  /api/v1/admin/integration/jobs
GET  /api/v1/admin/integration/jobs/failed
POST /api/v1/admin/integration/jobs/{job_id}/retry
```

### 8.6 Calls Other Services

Integration Service có thể gọi:

```txt id="h3k01f"
- D365 external APIs
- Logistics external APIs
- Commerce Core internal APIs for product/price/inventory sync
- Order & Payment internal APIs for order detail/status update
```

### 8.7 Publishes Events

```txt id="iteblg"
d365.product.synced
d365.price.synced
d365.inventory.synced
d365.order.synced
d365.order.failed
d365.status.updated
inventory.sync.failed
logistics.status.updated
integration.job.failed
integration.job.dead_lettered
```

### 8.8 Consumes Events

```txt id="kl7wsk"
order.paid
order.confirmed
order.d365_sync_requested
inventory.sync.requested
payment.reconciliation.requested
logistics.shipment.requested
```

### 8.9 Must Not Do

```txt id="rddue9"
- Không tự tạo order.
- Không tự sửa payment transaction bằng direct DB write.
- Không tự tính lại giá/promotion.
- Không gửi notification trực tiếp thay Notification Service.
- Không expose public endpoint ra internet.
```

### 8.10 Boundary Example

Correct:

```txt id="vtzuhq"
Order & Payment publishes order.paid
→ Integration consumes event
→ Integration reads order detail through internal API
→ Integration maps payload
→ Integration pushes to D365
→ Integration publishes d365.order.synced
```

Wrong:

```txt id="udghuw"
Integration Service đọc trực tiếp orders table từ database của Order Service
```

---

## 9. Notification & Tracking Service Boundary

### 9.1 Responsibility

Notification & Tracking Service chịu trách nhiệm:

```txt id="at08df"
- Email sending
- SMS sending
- Zalo ZNS sending
- OTP request/verify
- Notification template
- Notification log
- Lead notification
- Booking confirmation
- Tracking event collector
- Server-side tracking event log
```

### 9.2 Owns Data

Notification & Tracking sở hữu:

```txt id="rxfyp1"
notification_templates
notification_logs
otp_sessions
tracking_events
lead_notifications
```

### 9.3 Owns Business Logic

```txt id="y0qhml"
- Render notification template.
- Send email/SMS/ZNS.
- Retry failed notification.
- Record notification status.
- Generate and verify OTP.
- Store tracking event.
- Normalize tracking event payload.
```

### 9.4 Does Not Own

Notification & Tracking không sở hữu:

```txt id="kz3coq"
- Order source of truth
- Payment source of truth
- Product source of truth
- Price/promotion
- Cart/checkout
- D365 sync
- Search index
```

### 9.5 Provides APIs

Public APIs:

```txt id="f1p5y1"
POST /api/v1/tracking/events
```

OTP APIs:

```txt id="eac08p"
POST /api/v1/notifications/otp/request
POST /api/v1/notifications/otp/verify
```

Internal APIs:

```txt id="gb580u"
POST /api/v1/internal/notifications/email
POST /api/v1/internal/notifications/sms
POST /api/v1/internal/notifications/zns
```

Admin APIs:

```txt id="h235cn"
GET /api/v1/admin/notification-logs
GET /api/v1/admin/tracking-events
GET /api/v1/admin/otp-sessions
```

### 9.6 Publishes Events

```txt id="e8fqnq"
notification.email.sent
notification.email.failed
notification.sms.sent
notification.sms.failed
notification.zns.sent
notification.zns.failed
otp.requested
otp.verified
tracking.event.recorded
```

### 9.7 Consumes Events

```txt id="rlal9h"
order.created
order.paid
order.cancelled
booking.created
lead.created
payment.failed
tracking.event.created
```

### 9.8 Must Not Do

```txt id="tjidvl"
- Không update order/payment status.
- Không tính giá.
- Không validate stock.
- Không push order sang D365.
- Không ghi database của Commerce Core hoặc Order Service.
```

### 9.9 Boundary Example

Correct:

```txt id="bll98c"
Order & Payment publishes order.paid
→ Notification Service consumes event
→ Load ORDER_PAID_EMAIL template
→ Send email/SMS/ZNS
→ Save notification log
```

Wrong:

```txt id="relbvs"
Notification Service gửi email xong rồi tự update order status = COMPLETED
```

---

## 10. Search Indexer Service Boundary

### 10.1 Responsibility

Search Indexer Service chịu trách nhiệm:

```txt id="xp2z40"
- Product index sync
- Category index sync
- Search document build
- Update searchable attributes
- Update filterable attributes
- Update sortable attributes
- Reindex job
- Search/filter support
```

### 10.2 Owns Data

Search Indexer sở hữu:

```txt id="a0vtcx"
Meilisearch indexes:
- products
- categories
- pages optional
```

Có thể có database nhỏ để lưu:

```txt id="pegszg"
search_index_jobs
search_index_logs
reindex_jobs
```

### 10.3 Owns Business Logic

```txt id="dct0mn"
- Build product search document.
- Decide searchable/filterable/sortable attributes.
- Sync data to Meilisearch.
- Handle reindex.
- Handle index update failure.
```

### 10.4 Does Not Own

Search Indexer không sở hữu:

```txt id="dvrkzj"
- Product source of truth
- Product content source of truth
- Price source of truth
- Stock source of truth
- Promotion source of truth
- Cart
- Checkout
- Order
- Payment
```

### 10.5 Provides APIs

Public Search API:

```txt id="d5ujf6"
GET /api/v1/search/products
GET /api/v1/search/suggestions
```

Internal APIs:

```txt id="sff77p"
POST /api/v1/internal/search/reindex/products
POST /api/v1/internal/search/reindex/categories
GET  /api/v1/internal/search/reindex/jobs/{job_id}
```

### 10.6 Calls Other Services

Search Indexer có thể gọi:

```txt id="hk5ew7"
- Catalog & CMS for product content
- Commerce Core for price/stock/commercial data
```

Hoặc nhận đủ event payload nếu event đã chứa dữ liệu cần thiết.

### 10.7 Publishes Events

```txt id="g3x6hf"
search.product.indexed
search.product.index_failed
search.reindex.started
search.reindex.completed
search.reindex.failed
```

### 10.8 Consumes Events

```txt id="lk6o3p"
product.created
product.updated
product.deleted
cms.product_content.updated
price.updated
inventory.updated
promotion.updated
category.updated
```

### 10.9 Must Not Do

```txt id="bv5t90"
- Không làm source of truth cho product.
- Không tính lại price.
- Không validate stock.
- Không tạo order.
- Không xử lý checkout.
```

### 10.10 Boundary Example

Correct:

```txt id="dusrxe"
Commerce Core publishes price.updated
→ Search Indexer consumes event
→ Update product document sale_price
→ Meilisearch index updated
```

Wrong:

```txt id="j1m4pa"
Checkout lấy giá từ Meilisearch và dùng làm giá cuối cùng
```

Lý do sai:

```txt id="wcnzxd"
Search index có thể stale. Giá cuối cùng phải lấy từ Commerce Core.
```

---

## 11. Cross-service Data Mapping

### 11.1 Product Identity

Product có thể tồn tại ở nhiều service với các góc nhìn khác nhau.

```txt id="t556c7"
Catalog & CMS:
- slug
- display_name
- description
- media
- SEO

Commerce Core:
- sku
- product_id
- base_price
- web_price
- stock
- promotion

Search:
- denormalized product document

Order & Payment:
- order item snapshot
```

Shared identifiers nên có:

```txt id="oo6b7w"
product_id
sku
slug
category_id
brand_id
```

### 11.2 Order Identity

Order source of truth nằm ở Order & Payment.

Shared identifiers:

```txt id="mxor28"
order_id
order_code
payment_id
checkout_session_id
customer_id
```

Integration có thể lưu mapping:

```txt id="s93ya3"
internal_order_id
d365_sales_order_id
external_status
last_synced_at
```

### 11.3 Customer Identity

Customer source of truth phase đầu nằm ở Commerce Core.

Shared identifiers:

```txt id="spr0l3"
customer_id
phone
email
```

Order & Payment lưu customer snapshot tại thời điểm order:

```txt id="q0l4yp"
full_name
phone
email
shipping_address
```

Lý do:

```txt id="h9ge37"
Thông tin order phải giữ nguyên kể cả khi customer đổi profile sau này.
```

---

## 12. Boundary by Business Flow

### 12.1 Product Listing Flow

```txt id="gei2bw"
Next.js
→ Search API
→ Meilisearch
→ Returns product list
→ Next.js may call Commerce Core for latest price/stock if needed
```

Boundary:

```txt id="vckzc4"
Search phục vụ listing nhanh.
Commerce Core vẫn là source of truth cho giá/stock.
```

---

### 12.2 Product Detail Flow

```txt id="sdl273"
Next.js
→ Catalog & CMS for content/SEO/media
→ Commerce Core for price/stock
→ Tracking event
```

Boundary:

```txt id="e3y3sm"
CMS quản lý nội dung.
Commerce Core quản lý dữ liệu thương mại.
```

---

### 12.3 Cart Flow

```txt id="l4iy4a"
Next.js
→ Commerce Core
→ Validate SKU/price/stock
→ Save cart/cart_items
```

Boundary:

```txt id="b5nxua"
Cart thuộc Commerce Core.
Order Service không quản lý cart.
```

---

### 12.4 Checkout Flow

```txt id="fctz63"
Next.js
→ Commerce Core /checkout/prepare
→ Commerce Core creates checkout_session
→ Next.js
→ Order & Payment /orders
→ Order & Payment validates checkout_session through Commerce Core
→ Order created
```

Boundary:

```txt id="u8cck8"
Commerce Core chuẩn bị checkout.
Order & Payment tạo order chính thức.
```

---

### 12.5 Payment Flow

```txt id="d98osf"
Payment Gateway
→ Order & Payment webhook
→ Verify signature
→ Update payment/order
→ Publish event
```

Boundary:

```txt id="u2hhf6"
Payment webhook chỉ thuộc Order & Payment.
```

---

### 12.6 D365 Sync Flow

```txt id="jvw54g"
Order & Payment publishes order.paid
→ Integration consumes
→ Integration pushes to D365
→ Integration publishes d365.order.synced
→ Order & Payment updates integration status
```

Boundary:

```txt id="rvstk5"
Integration gọi D365.
Order & Payment không gọi D365 trực tiếp.
```

---

### 12.7 Notification Flow

```txt id="xvu4n6"
Order & Payment publishes order.created/order.paid
→ Notification consumes
→ Send email/SMS/ZNS
→ Save notification log
```

Boundary:

```txt id="jslyi2"
Notification chỉ gửi và ghi log.
Không tự sửa order status.
```

---

### 12.8 Search Index Flow

```txt id="ca0e22"
Catalog/Commerce Core publishes update event
→ Search Indexer consumes
→ Build document
→ Update Meilisearch
```

Boundary:

```txt id="aoc4mb"
Search index là read model.
Không phải source of truth.
```

---

## 13. Shared Concepts

Một số khái niệm được dùng chung giữa service nhưng không có nghĩa là shared database.

### 13.1 Shared IDs

```txt id="y7e1e7"
product_id
sku
slug
category_id
customer_id
cart_id
checkout_session_id
order_id
order_code
payment_id
event_id
trace_id
```

### 13.2 Shared Enums

Order status:

```txt id="msh0te"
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

Payment status:

```txt id="jfvfei"
UNPAID
PENDING
PAID
FAILED
CANCELLED
EXPIRED
REFUNDED
```

Payment method:

```txt id="o9vv5y"
VNPAY
MOMO
COD
BANK_TRANSFER
DEPOSIT
```

Lead status:

```txt id="ib9nnd"
NEW
ASSIGNED
CONTACTED
QUALIFIED
CLOSED
CANCELLED
```

Booking status:

```txt id="v8ox79"
PENDING_CONFIRMATION
CONFIRMED
COMPLETED
CANCELLED
NO_SHOW
```

Integration job status:

```txt id="olspqu"
QUEUED
PROCESSING
SUCCESS
FAILED
RETRYING
DEAD_LETTER
RESOLVED
```

---

## 14. Shared Package Boundary

Có thể có shared package:

```txt id="kjxajy"
packages/
  shared-contracts/
  event-schemas/
  api-clients/
```

Shared package chỉ nên chứa:

```txt id="cxs2cv"
- DTO/schema
- Event envelope
- Enum
- Error code
- API client generated từ OpenAPI
```

Không nên chứa:

```txt id="vgy2dp"
- Business logic phức tạp
- Database model/entity
- Repository
- Service implementation
```

Lý do:

```txt id="pa5bn1"
Nếu shared package chứa quá nhiều business logic, các service sẽ bị coupling chặt với nhau.
```

---

## 15. Ownership Matrix

| Domain / Feature        | Owner Service           | Read By                          | Write By                  |
| ----------------------- | ----------------------- | -------------------------------- | ------------------------- |
| Page content            | Catalog & CMS           | Next.js                          | Catalog & CMS             |
| Banner/menu             | Catalog & CMS           | Next.js                          | Catalog & CMS             |
| SEO metadata            | Catalog & CMS           | Next.js                          | Catalog & CMS             |
| Redirect 301            | Catalog & CMS           | Next.js/Nginx                    | Catalog & CMS             |
| Product display content | Catalog & CMS           | Next.js/Search Indexer           | Catalog & CMS             |
| SKU                     | Commerce Core           | Next.js/Search/Order/Integration | Commerce Core / D365 sync |
| Price                   | Commerce Core           | Next.js/Search/Order             | Commerce Core / D365 sync |
| Promotion               | Commerce Core           | Next.js/Search                   | Commerce Core             |
| Coupon                  | Commerce Core           | Next.js                          | Commerce Core             |
| Virtual stock           | Commerce Core           | Next.js/Order                    | Commerce Core             |
| Cart                    | Commerce Core           | Next.js                          | Commerce Core             |
| Checkout session        | Commerce Core           | Next.js/Order                    | Commerce Core             |
| Customer profile        | Commerce Core           | Next.js/Order                    | Commerce Core             |
| Lead                    | Commerce Core           | Admin/Notification               | Commerce Core             |
| Booking                 | Commerce Core           | Admin/Notification               | Commerce Core             |
| Order                   | Order & Payment         | Next.js/Admin/Integration        | Order & Payment           |
| Payment transaction     | Order & Payment         | Admin/Integration                | Order & Payment           |
| Payment webhook log     | Order & Payment         | Admin                            | Order & Payment           |
| Order timeline          | Order & Payment         | Next.js/Admin                    | Order & Payment           |
| D365 sync job           | Integration             | Admin                            | Integration               |
| DLQ                     | Integration             | Admin                            | Integration               |
| Notification template   | Notification & Tracking | Notification/Admin               | Notification & Tracking   |
| Notification log        | Notification & Tracking | Admin                            | Notification & Tracking   |
| OTP session             | Notification & Tracking | Commerce/Auth flow               | Notification & Tracking   |
| Tracking event          | Notification & Tracking | Admin/Analytics                  | Notification & Tracking   |
| Search index            | Search Indexer          | Next.js                          | Search Indexer            |

---

## 16. Anti-patterns to Avoid

### 16.1 Shared Database Write

Bad:

```txt id="r3ktmb"
Commerce Core writes directly to orders table.
```

Correct:

```txt id="gdcmxc"
Commerce Core exposes checkout session.
Order & Payment creates order through its own API.
```

---

### 16.2 Frontend Calculates Trusted Price

Bad:

```txt id="uqixl5"
Frontend sends grand_total and backend trusts it.
```

Correct:

```txt id="c7ounp"
Backend recalculates and validates final price.
```

---

### 16.3 Order Service Calls Every External System

Bad:

```txt id="wflotg"
Order Service calls D365, email provider, SMS provider and search index directly.
```

Correct:

```txt id="voijtr"
Order Service publishes event.
Integration/Notification/Search services consume event.
```

---

### 16.4 Search Index as Source of Truth

Bad:

```txt id="swbwgg"
Checkout uses price from Meilisearch.
```

Correct:

```txt id="fjf3ud"
Checkout uses price from Commerce Core.
```

---

### 16.5 CMS Owns Commercial Data

Bad:

```txt id="d2ag54"
CMS stores sale_price and available_stock as source of truth.
```

Correct:

```txt id="x7p1lz"
CMS stores content.
Commerce Core stores price and stock.
```

---

## 17. Boundary Decision Summary

```txt id="k0lvca"
Next.js Storefront:
- UI, SEO, customer experience

Catalog & CMS:
- Content, media, SEO, redirect, sitemap

Commerce Core:
- Price, promotion, stock, cart, checkout prep, customer, lead, booking

Order & Payment:
- Order, payment, webhook, order timeline, payment consistency

Integration:
- D365, logistics, sync jobs, retry, DLQ, reconciliation

Notification & Tracking:
- Email, SMS, ZNS, OTP, tracking events, notification logs

Search Indexer:
- Product/category index, search/filter read model
```

---

## 18. Summary

Service boundary trong Fitness E-commerce Rebuild được thiết kế theo nguyên tắc:

```txt id="fdt3n9"
- Một service sở hữu một nhóm nghiệp vụ rõ ràng.
- Một loại dữ liệu chỉ có một source of truth.
- Service giao tiếp qua API hoặc event.
- Không ghi database chéo service.
- External systems không block checkout.
- Search index là read model, không phải source of truth.
- Order/payment được tách riêng vì cần consistency và idempotency.
```

Boundary này giúp hệ thống:

```txt id="e873kb"
- Dễ phát triển theo team.
- Dễ scale từng phần.
- Dễ debug bằng tracing/event log.
- Dễ kiểm soát rủi ro payment và D365.
- Dễ mở rộng thêm service ở các phase sau.
```
