# 01. Project Scope — Fitness E-commerce Rebuild

## 1. Project Overview

Dự án **Fitness E-commerce Rebuild** nhằm xây dựng lại nền tảng thương mại điện tử theo hướng **headless e-commerce**, tách rõ phần trải nghiệm khách hàng, quản trị nội dung, nghiệp vụ commerce, order/payment, integration, notification/tracking và search.

Hệ thống mới cần hỗ trợ đầy đủ luồng mua hàng online từ:

```txt
Catalog → Product Detail → Cart → Checkout → Payment → Order Confirmation
```

Đồng thời hệ thống phải có nền tảng để tích hợp với:

```txt
- Microsoft Dynamics 365
- Payment Gateway
- Logistics
- Email/SMS/Zalo ZNS
- Tracking/Analytics platform
```

Mục tiêu không chỉ là làm website bán hàng, mà là xây dựng một **E-commerce Hub** có thể mở rộng, dễ tích hợp, dễ vận hành và phù hợp cho các giai đoạn phát triển tiếp theo.

---

## 2. Project Goals

### 2.1 Business Goals

Mục tiêu nghiệp vụ chính:

```txt
- Rebuild website e-commerce hiện tại thành nền tảng hiện đại hơn.
- Hỗ trợ bán hàng online cho các sản phẩm Fitness.
- Hỗ trợ catalog, search, filter, product detail, cart, checkout, payment.
- Hỗ trợ đặt hàng COD, thanh toán online, đặt cọc và chuyển khoản nếu cần.
- Hỗ trợ booking showroom và lead form.
- Hỗ trợ SEO migration để không mất traffic từ website cũ.
- Hỗ trợ tracking đầy đủ cho marketing và analytics.
- Tích hợp với D365 để đồng bộ sản phẩm, giá, tồn kho và đơn hàng.
- Tạo nền tảng mở rộng cho các phase sau như loyalty, recommendation, CRM, BI.
```

### 2.2 Technical Goals

Mục tiêu kỹ thuật chính:

```txt
- Tách hệ thống thành các service có boundary rõ ràng.
- Frontend dùng Next.js để tối ưu SEO, performance và user experience.
- CMS dùng Payload CMS hoặc Strapi để marketing team quản lý nội dung linh hoạt.
- Backend nghiệp vụ chính dùng Spring Boot cho transaction, business rule và consistency.
- Service async/integration dùng Go để xử lý worker, sync job, retry, DLQ và indexing.
- Dùng RabbitMQ để xử lý event-driven communication.
- Dùng PostgreSQL làm database chính cho các service.
- Dùng Redis cho cache, session, rate limit và temporary reservation.
- Dùng Meilisearch cho search/filter sản phẩm.
- Có observability nền tảng: logs, metrics, tracing, alerting.
- Có security baseline: HTTPS, WAF/CDN, RBAC, audit log, rate limit, input validation.
```

---

## 3. Target Users

Hệ thống phục vụ nhiều nhóm người dùng khác nhau.

### 3.1 Customer

Khách hàng truy cập website để:

```txt
- Xem sản phẩm.
- Tìm kiếm và lọc sản phẩm.
- Xem chi tiết sản phẩm.
- Thêm sản phẩm vào giỏ hàng.
- Checkout.
- Thanh toán online hoặc chọn COD.
- Tra cứu đơn hàng.
- Đăng ký/đăng nhập tài khoản.
- Lưu địa chỉ giao hàng.
- Gửi lead tư vấn.
- Đặt lịch showroom.
```

### 3.2 Content Marketing Team

Quản trị nội dung website:

```txt
- Quản lý landing page.
- Quản lý banner/slider.
- Quản lý menu.
- Quản lý nội dung sản phẩm.
- Quản lý media.
- Quản lý SEO metadata.
- Quản lý redirect 301.
- Quản lý blog/article nếu có.
```

### 3.3 Sales / CSKH Team

Hỗ trợ bán hàng và chăm sóc khách hàng:

```txt
- Xem lead.
- Xem booking showroom.
- Xem thông tin đơn hàng.
- Tra cứu trạng thái thanh toán.
- Theo dõi timeline đơn hàng.
- Hỗ trợ khách hàng khi cần.
```

### 3.4 Order Manager

Quản lý đơn hàng:

```txt
- Xem danh sách order.
- Xem chi tiết order.
- Theo dõi order status.
- Cập nhật trạng thái order trong phạm vi được phép.
- Theo dõi order timeline.
- Xem lỗi đồng bộ D365 nếu có.
```

### 3.5 Promotion Manager

Quản lý giá và khuyến mãi:

```txt
- Quản lý giá bán online.
- Quản lý promotion.
- Quản lý coupon.
- Quản lý campaign stock.
- Xem audit log thay đổi giá/khuyến mãi.
```

### 3.6 Finance Viewer

Theo dõi thanh toán:

```txt
- Xem payment transaction.
- Xem trạng thái thanh toán.
- Xem webhook log.
- Xem reconciliation result.
- Export report nếu cần.
```

### 3.7 IT Admin

Quản trị hệ thống:

```txt
- Quản lý user admin.
- Quản lý role/permission.
- Theo dõi sync job.
- Retry failed job.
- Xem DLQ.
- Theo dõi logs/metrics/traces.
- Quản lý cấu hình hệ thống.
```

---

## 4. High-level Architecture Scope

Hệ thống phase đầu gồm các thành phần chính:

```txt
1. Next.js Storefront
2. Catalog & CMS Service
3. Commerce Core Service
4. Order & Payment Service
5. Integration Service
6. Notification & Tracking Service
7. Search Indexer Service
8. PostgreSQL
9. Redis
10. RabbitMQ
11. Meilisearch
12. Object Storage
13. Observability stack
```

Backend chính được chia thành 6 service:

```txt
1. Catalog & CMS Service
   Tech: Payload CMS / Strapi
   Main role: content, page builder, product content, SEO, media

2. Commerce Core Service
   Tech: Spring Boot
   Main role: pricing, promotion, virtual stock, cart, checkout prep, customer, booking, lead, audit

3. Order & Payment Service
   Tech: Spring Boot
   Main role: order, payment transaction, webhook, deposit, COD, order timeline

4. Integration Service
   Tech: Go
   Main role: D365, logistics, sync jobs, retry, DLQ, payment reconciliation

5. Notification & Tracking Service
   Tech: Go
   Main role: email, SMS, ZNS, OTP, tracking events, lead notification

6. Search Indexer Service
   Tech: Go + Meilisearch
   Main role: sync product index, search/filter support
```

Frontend:

```txt
Next.js + React + TypeScript
```

---

## 5. Phase 1 Scope

Phase 1 tập trung vào **Core E-commerce & Foundation**.

Mục tiêu là hệ thống có thể chạy được luồng e-commerce cơ bản:

```txt
User xem sản phẩm
→ search/filter
→ xem chi tiết sản phẩm
→ thêm vào giỏ hàng
→ checkout
→ thanh toán/COD
→ tạo order
→ gửi notification
→ tracking
→ đẩy order sang D365
```

---

## 6. In Scope

### 6.1 Storefront

Bao gồm:

```txt
- Home page
- Product listing page
- Category page
- Product detail page
- Product compare basic
- Cart page
- Checkout page
- Payment result page
- Order success page
- Order lookup page
- Customer account basic
- Address book basic
- Booking showroom page
- Lead form
- Landing page
```

### 6.2 Catalog & CMS

Bao gồm:

```txt
- Page builder basic
- Landing page management
- Banner/slider management
- Mega menu management
- Product content management
- Product media gallery
- SEO metadata
- Redirect 301 mapping
- Sitemap data
- Media library
- Preview/publish content
```

Catalog & CMS chịu trách nhiệm chính cho dữ liệu nội dung:

```txt
- display name
- slug
- description
- media
- specification content
- SEO title
- SEO description
- H1/H2
- FAQ content
- landing content
```

### 6.3 Commerce Core

Bao gồm:

```txt
- Product commercial data
- SKU data
- Pricing engine
- Web price override
- Promotion engine
- Coupon engine
- Virtual stock
- Cart
- Checkout preparation
- Customer profile
- Customer address
- Booking showroom
- Lead form
- Admin RBAC for commerce operations
- Audit log
```

Commerce Core chịu trách nhiệm cho nghiệp vụ trước khi tạo order:

```txt
- validate cart
- calculate price
- apply promotion
- check coupon
- check virtual stock
- reserve stock temporarily
- prepare checkout summary
```

Commerce Core không phải service tạo order cuối cùng.

### 6.4 Order & Payment

Bao gồm:

```txt
- Create order
- Order item
- Order code
- Order status
- Order timeline
- Payment transaction
- VNPay integration
- MoMo integration
- COD
- Bank transfer QR basic
- Deposit basic
- Payment webhook
- Webhook signature verification
- Idempotency key
- Payment webhook log
- Publish order events
```

Order & Payment là service chịu trách nhiệm cho:

```txt
- order consistency
- payment consistency
- payment webhook safety
- order lifecycle
- order timeline
```

### 6.5 Integration Service

Bao gồm:

```txt
- D365 adapter
- Sync SKU from D365
- Sync base price from D365
- Sync inventory from D365
- Push paid/confirmed order to D365
- Sync order status from D365
- Logistics adapter placeholder/basic
- Payment reconciliation worker
- Retry job
- Dead-letter queue
- Scheduled sync job
```

D365 không nằm trong realtime checkout path. Order chỉ được đẩy sang D365 sau khi đã paid hoặc confirmed tùy payment method.

### 6.6 Notification & Tracking

Bao gồm:

```txt
- Email order confirmation
- SMS order confirmation
- Zalo ZNS basic
- OTP request/verify
- Lead notification
- Booking confirmation
- Notification template
- Notification log
- Tracking event collector
- Server-side tracking event log
```

Tracking events cần có:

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
- payment_success
- payment_failed
```

### 6.7 Search

Bao gồm:

```txt
- Product search
- Product filter
- Product sort
- Product index sync
- Category index sync
- Reindex job
- Searchable attributes
- Filterable attributes
- Sortable attributes
```

Filter phase đầu:

```txt
- category
- price range
- brand
- features
- rating
- stock availability
- promotion badge
```

Sort phase đầu:

```txt
- bestseller
- newest
- price asc
- price desc
- rating
```

### 6.8 SEO Migration

Bao gồm:

```txt
- Import old URL mapping
- Map old URL to new URL
- Redirect 301
- Avoid redirect chain
- Track 404
- Generate sitemap.xml
- Generate robots.txt
- Canonical URL
- Product schema
- Breadcrumb schema
- FAQ schema
- Preserve title/meta/H1/alt text where possible
```

### 6.9 Admin / E-com Hub

Phase 1 admin cần có:

```txt
- CMS admin
- Product content admin
- SEO admin
- Redirect admin
- Price/promotion admin
- Coupon admin
- Order admin
- Payment admin
- Lead admin
- Booking admin
- Notification log admin
- Tracking event admin
- Integration job admin
- Failed job retry
- Audit log viewer
```

### 6.10 Observability

Bao gồm:

```txt
- Request logs
- Application logs
- Error logs
- Payment webhook logs
- D365 sync logs
- Notification logs
- Admin audit logs
- Metrics
- Distributed tracing
- Basic alerting
```

Metrics quan trọng:

```txt
- http_request_duration
- http_5xx_rate
- checkout_success_rate
- payment_success_rate
- payment_webhook_failed_count
- d365_sync_failed_count
- d365_sync_retry_count
- queue_lag
- notification_failed_count
- search_latency
- cart_abandonment_rate
```

### 6.11 Security Baseline

Bao gồm:

```txt
- HTTPS
- Cloudflare CDN/WAF
- Security headers
- Strict CORS
- Rate limit
- Input validation
- SQL injection prevention
- XSS protection
- CSRF protection if cookie-based auth is used
- Webhook signature verification
- Idempotency key
- RBAC
- Audit log
- Secrets management
- Basic SAST/DAST
```

Rate limit cần áp dụng cho:

```txt
- OTP request
- Login
- Checkout
- Payment webhook
- Lead form
- Booking form
- Search API if abused
```

---

## 7. Out of Scope for Phase 1

Những phần chưa làm ở phase đầu:

```txt
- Recommendation engine
- AI personalization
- Advanced loyalty system
- Full CRM replacement
- Full ERP replacement
- Advanced BI dashboard
- Marketing automation complex journey
- Multi-country/multi-language advanced setup
- Multi-warehouse complex allocation
- Marketplace seller portal
- Mobile app native
- Live chat system
- Advanced installment system
- Complex return/refund workflow
- Advanced fraud detection
- Data warehouse
- Customer 360 platform
```

Các phần này có thể được đưa vào Phase 2 hoặc Phase 3.

---

## 8. Main Business Flows

### 8.1 Product Browsing Flow

```txt
Customer
→ Next.js Storefront
→ Search Service / Catalog & CMS
→ Commerce Core for price/stock if needed
→ Render PLP/PDP
→ Push tracking event
```

Mục tiêu:

```txt
- Load nhanh.
- SEO tốt.
- Nội dung sản phẩm đầy đủ.
- Giá và tồn kho chính xác.
- Tracking đầy đủ.
```

### 8.2 Add to Cart Flow

```txt
Customer
→ Next.js Storefront
→ Commerce Core
→ Validate SKU
→ Validate price
→ Validate virtual stock
→ Add item to cart
→ Return cart summary
→ Push add_to_cart tracking
```

### 8.3 Checkout Flow

```txt
Customer
→ Next.js Storefront
→ Commerce Core /checkout/prepare
→ Validate cart
→ Calculate price
→ Apply promotion/coupon
→ Check virtual stock
→ Reserve stock temporarily
→ Return checkout summary
→ Next.js calls Order & Payment /orders
```

### 8.4 Payment Flow

```txt
Customer
→ Select payment method
→ Order & Payment creates payment transaction
→ Redirect to VNPay/MoMo or show QR/COD
→ Payment gateway sends webhook
→ Order & Payment verifies signature
→ Check idempotency
→ Update payment status
→ Update order status
→ Publish order event
```

### 8.5 Order Paid Flow

```txt
Order & Payment
→ Publish order.paid
→ Integration Service consumes event
→ Push order to D365
→ Notification Service sends email/SMS/ZNS
→ Tracking Service records purchase event
```

### 8.6 D365 Sync Flow

```txt
D365
→ Integration Service scheduled sync
→ Sync SKU/base price/inventory
→ Update Commerce Core
→ Publish product/price/inventory event
→ Search Indexer updates Meilisearch
→ Storefront displays latest data
```

### 8.7 Booking Showroom Flow

```txt
Customer
→ Booking form
→ Commerce Core creates booking
→ Publish booking.created
→ Notification Service sends confirmation
→ Tracking records booking_showroom/generate_lead
```

### 8.8 Lead Flow

```txt
Customer
→ Lead form
→ Commerce Core creates lead
→ Publish lead.created
→ Notification Service notifies sales team
→ Tracking records generate_lead
```

---

## 9. Service Responsibilities

### 9.1 Next.js Storefront

Responsible for:

```txt
- Customer-facing UI
- SEO rendering
- Page routing
- Product browsing UX
- Cart/checkout UX
- Tracking dataLayer
- Payment result handling
```

Not responsible for:

```txt
- Final price calculation
- Final promotion validation
- Final stock validation
- Order consistency
- Payment verification
```

### 9.2 Catalog & CMS Service

Responsible for:

```txt
- Content
- Page builder
- Media
- Product description
- SEO metadata
- Redirects
- Sitemap data
```

Not responsible for:

```txt
- Price
- Stock
- Cart
- Checkout
- Payment
- Order lifecycle
```

### 9.3 Commerce Core Service

Responsible for:

```txt
- Pricing
- Promotion
- Coupon
- Virtual stock
- Cart
- Checkout preparation
- Customer
- Address
- Booking
- Lead
- Audit log for commerce operations
```

Not responsible for:

```txt
- Payment webhook finalization
- D365 direct sync worker
- Sending notification directly
- Search indexing directly
```

### 9.4 Order & Payment Service

Responsible for:

```txt
- Order creation
- Order status
- Order timeline
- Payment transaction
- Payment webhook
- COD
- Deposit
- Idempotency
- Payment logs
- Publishing order/payment events
```

Not responsible for:

```txt
- CMS content
- Product page rendering
- D365 sync worker
- Notification delivery
```

### 9.5 Integration Service

Responsible for:

```txt
- D365 integration
- Logistics integration
- Sync jobs
- Retry
- Dead-letter queue
- Payment reconciliation
```

Not responsible for:

```txt
- Customer-facing checkout
- Final payment verification
- Product content management
```

### 9.6 Notification & Tracking Service

Responsible for:

```txt
- Email
- SMS
- Zalo ZNS
- OTP
- Notification templates
- Notification logs
- Tracking events
- Lead/booking notification
```

Not responsible for:

```txt
- Price calculation
- Order consistency
- Payment verification
```

### 9.7 Search Indexer Service

Responsible for:

```txt
- Product index sync
- Category index sync
- Search/filter support
- Reindex jobs
```

Not responsible for:

```txt
- Source-of-truth product data
- Price calculation
- Stock reservation
- Order creation
```

---

## 10. Data Ownership

Mỗi service sở hữu database/schema riêng về mặt logic. Service khác không được ghi trực tiếp vào database của service còn lại.

### 10.1 Catalog & CMS owns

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

### 10.2 Commerce Core owns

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

### 10.3 Order & Payment owns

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

### 10.4 Integration owns

```txt
d365_sync_jobs
d365_sync_logs
external_payloads
retry_jobs
dead_letter_jobs
logistics_jobs
payment_reconciliation_jobs
```

### 10.5 Notification & Tracking owns

```txt
notification_templates
notification_logs
otp_sessions
tracking_events
lead_notifications
```

### 10.6 Search owns

```txt
Meilisearch indexes:
- products
- categories
- pages optional
```

---

## 11. External Systems

### 11.1 Microsoft Dynamics 365

Used for:

```txt
- SKU master sync
- Base price sync
- Inventory sync
- Sales order sync
- Order status sync
```

D365 is not used as realtime dependency during customer checkout.

### 11.2 Payment Gateways

Phase 1 payment methods:

```txt
- VNPay
- MoMo
- COD
- Bank transfer QR
- Deposit basic
```

### 11.3 Logistics

Phase 1:

```txt
- Logistics adapter placeholder/basic
- Shipment request optional
- Logistics status update optional
```

### 11.4 Notification Providers

```txt
- Email provider
- SMS provider
- Zalo ZNS provider
```

### 11.5 Analytics / Marketing

```txt
- Google Tag Manager
- GA4
- Meta Pixel
- TikTok Pixel
- Zalo tracking
```

---

## 12. MVP Acceptance Criteria

Phase 1 được xem là đạt MVP khi:

```txt
- Customer có thể xem danh sách sản phẩm.
- Customer có thể search/filter sản phẩm.
- Customer có thể xem chi tiết sản phẩm.
- Customer có thể thêm sản phẩm vào cart.
- Customer có thể checkout.
- Hệ thống tính được giá, promo, coupon và virtual stock.
- Customer có thể tạo order.
- Customer có thể thanh toán bằng ít nhất một payment method online.
- COD hoạt động.
- Payment webhook được verify và xử lý idempotent.
- Order status và order timeline được lưu.
- Order confirmation được gửi qua email/SMS/ZNS tùy cấu hình.
- Order paid/confirmed được đẩy sang D365 qua Integration Service.
- Failed D365 sync có retry và DLQ.
- Product index được sync sang Meilisearch.
- SEO metadata, sitemap, robots và redirect 301 hoạt động.
- Tracking events chính được ghi nhận.
- Admin có thể quản lý content, product content, order, payment, promotion, lead, booking.
- Có logging, metrics, tracing cơ bản.
- Có RBAC và audit log cho thao tác quan trọng.
```

---

## 13. Non-functional Requirements

### 13.1 Performance

```txt
- Storefront cần tối ưu SEO và Core Web Vitals.
- Product listing/search phải phản hồi nhanh.
- Cart/checkout API phải ổn định.
- Payment webhook phải xử lý nhanh, an toàn và idempotent.
- Search API nên dùng Meilisearch thay vì query trực tiếp PostgreSQL cho full-text/filter phức tạp.
```

### 13.2 Scalability

```txt
- Các service có thể scale độc lập.
- Storefront có thể cache qua CDN.
- Worker service có thể scale theo queue lag.
- Search index có thể rebuild độc lập.
- Integration job không được block checkout realtime.
```

### 13.3 Reliability

```txt
- Payment webhook phải idempotent.
- D365 sync phải có retry và DLQ.
- Notification failure không được làm fail order.
- Search index failure không được làm fail checkout.
- Cần backup database.
- Cần rollback plan cho deployment.
```

### 13.4 Security

```txt
- Không lưu card information.
- Không log dữ liệu thanh toán nhạy cảm.
- Mask phone/email khi cần.
- Admin operation quan trọng phải có audit log.
- Webhook phải verify signature.
- Secrets phải quản lý qua environment/secret manager.
```

### 13.5 Observability

```txt
- Mỗi request quan trọng có trace_id.
- Logs có correlation id.
- Payment webhook log phải đủ để debug.
- D365 sync log phải có request/response summary.
- DLQ phải có màn hình hoặc endpoint để inspect/retry.
```

---

## 14. Assumptions

Các giả định ban đầu:

```txt
- D365 là hệ thống ERP chính.
- D365 cung cấp API hoặc integration mechanism để sync SKU, price, inventory và order.
- D365 không cần nằm trong realtime checkout path.
- Website mới cần giữ SEO traffic từ website cũ.
- Marketing team cần CMS để tự chỉnh nội dung.
- Payment phase đầu cần VNPay, MoMo, COD, Bank QR hoặc ít nhất một số trong các phương thức này.
- Search/filter sản phẩm là requirement quan trọng.
- Phase 1 ưu tiên core e-commerce trước, chưa làm loyalty/recommendation nâng cao.
- Hệ thống cần đủ nền tảng để mở rộng lên 100k users.
```

---

## 15. Risks

### 15.1 D365 Integration Risk

Rủi ro:

```txt
- API D365 không đầy đủ.
- Mapping SKU/price/inventory/order phức tạp.
- Sync chậm hoặc lỗi.
- Dữ liệu D365 không sạch.
```

Mitigation:

```txt
- Làm adapter riêng trong Integration Service.
- Có external mapping table.
- Có retry/DLQ.
- Có sync log.
- Không đặt D365 vào realtime checkout path.
```

### 15.2 SEO Migration Risk

Rủi ro:

```txt
- Mất traffic organic sau khi rebuild.
- Redirect thiếu hoặc sai.
- Metadata không được migrate đầy đủ.
- Tạo redirect chain.
- Nhiều 404 sau go-live.
```

Mitigation:

```txt
- Crawl old site.
- Import old URL mapping.
- Quản lý redirect 301 trong CMS/admin.
- Theo dõi 404.
- Preserve title/meta/H1/canonical/schema khi có thể.
```

### 15.3 Payment Risk

Rủi ro:

```txt
- Webhook bị gọi lặp.
- Payment status không đồng bộ.
- User paid nhưng order chưa update.
- Sai signature verification.
```

Mitigation:

```txt
- Idempotency key.
- Payment webhook log.
- Verify signature.
- Payment reconciliation worker.
- Manual admin review.
```

### 15.4 Service Complexity Risk

Rủi ro:

```txt
- Tách service quá sớm làm tăng complexity.
- API contract giữa service chưa rõ.
- Debug distributed system khó hơn monolith.
```

Mitigation:

```txt
- Chốt service boundary rõ.
- Chốt API contract sớm.
- Dùng event schema chuẩn.
- Có tracing/log correlation.
- Phase đầu chỉ tách những boundary thật sự cần thiết.
```

### 15.5 Data Ownership Risk

Rủi ro:

```txt
- Nhiều service cùng ghi một loại dữ liệu.
- Product content, price, stock bị lẫn ownership.
- Dữ liệu hiển thị trên storefront không nhất quán.
```

Mitigation:

```txt
- Catalog & CMS sở hữu content.
- Commerce Core sở hữu price/stock/cart/checkout.
- Order & Payment sở hữu order/payment.
- Integration sở hữu sync job.
- Search chỉ là index, không phải source of truth.
```

---

## 16. Phase 1 Milestones

### Milestone 1 — Foundation

```txt
- Repository structure
- Docker Compose
- PostgreSQL
- Redis
- RabbitMQ
- Meilisearch
- Basic Next.js app
- Basic CMS
- Basic Spring Boot services
- Basic Go worker services
- Shared event schema
```

### Milestone 2 — Catalog & SEO

```txt
- Product/category model
- Product content
- Media
- PLP/PDP
- SEO metadata
- Sitemap
- Robots
- Redirect 301
- Search/filter
```

### Milestone 3 — Cart & Checkout

```txt
- Cart
- Pricing
- Promotion
- Coupon
- Virtual stock
- Checkout prepare
- Checkout summary
```

### Milestone 4 — Order & Payment

```txt
- Create order
- Order item
- Order status
- Order timeline
- VNPay/MoMo/COD/Bank QR basic
- Payment webhook
- Idempotency
```

### Milestone 5 — D365 Integration

```txt
- Sync SKU
- Sync base price
- Sync inventory
- Push paid/confirmed order
- Retry
- DLQ
- Sync order status
```

### Milestone 6 — Notification, Tracking & Go-live

```txt
- Email/SMS/ZNS
- OTP
- Lead notification
- Booking confirmation
- Tracking event collector
- GTM/GA4 events
- Observability
- Security baseline
- Go-live checklist
```

---

## 17. Definition of Done

Một feature được xem là hoàn thành khi:

```txt
- Có API hoặc UI hoạt động đúng.
- Có validation.
- Có error handling.
- Có logging cần thiết.
- Có test cơ bản.
- Có migration DB nếu cần.
- Có tài liệu API nếu là backend feature.
- Có event publish/consume nếu feature liên quan event.
- Có audit log nếu là thao tác admin quan trọng.
- Có permission check nếu là admin feature.
- Không làm sai data ownership.
- Không ghi trực tiếp vào database của service khác.
```

---

## 18. Documents to Create Next

Sau tài liệu scope này, cần tạo tiếp:

```txt
docs/02-system-architecture.md
docs/03-service-boundary.md
docs/04-business-flows.md
docs/05-api-contract.md
docs/06-event-contract.md
docs/07-database-design.md
docs/08-security-design.md
docs/09-observability-design.md
docs/10-deployment-plan.md
docs/11-go-live-checklist.md
```

---

## 19. Summary

Phase 1 của Fitness E-commerce Rebuild tập trung vào việc xây dựng nền tảng e-commerce có thể vận hành thật:

```txt
Catalog
→ Search
→ Product Detail
→ Cart
→ Checkout
→ Payment
→ Order
→ Notification
→ Tracking
→ D365 Integration
```

Thiết kế này ưu tiên:

```txt
- Rõ service boundary.
- Không phụ thuộc realtime vào D365 khi checkout.
- Tách content khỏi commerce data.
- Tách order/payment khỏi cart/checkout.
- Dùng event-driven cho integration, notification và search indexing.
- Đảm bảo SEO migration.
- Có observability, security và audit từ đầu.
```

Mục tiêu cuối cùng của Phase 1 là tạo ra một nền tảng e-commerce đủ ổn định để go-live, đồng thời đủ linh hoạt để mở rộng cho các phase tiếp theo.
