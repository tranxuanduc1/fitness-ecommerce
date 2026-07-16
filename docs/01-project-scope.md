# 01. Project Scope - Fitness E-commerce Rebuild

## 1. Mục tiêu dự án

Dự án xây dựng lại nền tảng fitness e-commerce theo hướng headless, tách rõ storefront, admin portal, auth, commerce, order/payment, integration, notification/tracking và search.

Luồng chính vẫn là:

```txt
Catalog/Product -> Product Detail -> Cart -> Checkout -> Payment -> Order Confirmation
```

Điểm thay đổi quan trọng:

- Không còn service content/admin riêng cũ.
- Quản lý content và admin UI chuyển sang `admin-reactjs`.
- Xác thực, phân quyền RBAC và quản lý identity chuyển sang `Auth/IAM`.
- `Commerce Core` không còn gánh auth/RBAC.

## 2. Mục tiêu nghiệp vụ

```txt
- Bán hàng online cho sản phẩm fitness.
- Hỗ trợ search, filter, product detail, cart, checkout và payment.
- Hỗ trợ COD, thanh toán online, chuyển khoản và đặt cọc nếu cần.
- Hỗ trợ booking showroom và lead form.
- Hỗ trợ SEO migration và redirect 301.
- Hỗ trợ tracking cho marketing và analytics.
- Tự xử lý tồn kho nội bộ bằng reserve/release/adjustment.
- Có nền tảng mở rộng cho loyalty, CRM, BI và automation.
```

## 3. Người dùng mục tiêu

### Customer

```txt
- Xem sản phẩm
- Tìm kiếm và lọc sản phẩm
- Thêm vào giỏ
- Checkout và thanh toán
- Tra cứu đơn hàng
- Đăng nhập / đăng ký
- Lưu địa chỉ giao hàng
- Gửi lead
- Đặt lịch showroom
```

### Content Marketing Team

```txt
- Quản lý page, banner, menu, media
- Quản lý SEO metadata và redirect 301
- Quản lý landing page và blog/article
```

### Sales / CSKH

```txt
- Xem lead và booking
- Xem trạng thái đơn hàng
- Theo dõi timeline xử lý
```

### Order / Finance / IT Admin

```txt
- Quản lý đơn hàng và thanh toán
- Quản lý giá, promotion, coupon
- Quản lý user, role, permission
- Xem audit log và retry job
```

## 4. Phase 1 Scope

Phase 1 tập trung vào một vertical slice hoàn chỉnh, ưu tiên chạy được thật trước, tối ưu sau.

```txt
- Next.js Storefront cơ bản
- Admin ReactJS shell + content management tối thiểu
- Auth/IAM login + RBAC nền tảng
- Commerce Core: price, promo, stock, cart, checkout prep
- Order & Payment: create order, payment init, webhook
- Integration: logistics/export async nếu cần
- Notification: email/SMS/OTP cơ bản
- Search: index và search/filter cơ bản
```

## 5. Out of Scope cho Phase 1

```txt
- Loyalty engine
- Recommendation engine
- BI data warehouse
- SSO enterprise
- Advanced workflow engine
- Multi-tenant admin
- Complex CMS page builder chuyên sâu
```

## 6. Milestones đề xuất

### Milestone 1 - Foundation

```txt
- Repo structure
- Docker Compose
- PostgreSQL, Redis, RabbitMQ, Meilisearch
- Auth/IAM baseline
- App shells cho storefront và admin
```

### Milestone 2 - Commerce Core

```txt
- Product pricing
- Promotion
- Stock
- Cart
- Checkout preparation
```

### Milestone 3 - Order & Payment

```txt
- Order creation
- Payment initiation
- Webhook verification
- Order timeline
```

### Milestone 4 - Admin & Content

```txt
- Content management trong admin-reactjs
- SEO metadata
- Redirect 301
- Media and page management
```

### Milestone 5 - Integration & Async

```txt
- Logistics/export async
- Retry/DLQ
- Notification async
- Search indexing async
```

### Milestone 6 - Go-live

```txt
- Security baseline
- Observability
- Monitoring and alerting
- Smoke test and release checklist
```

## 7. Nguyên tắc giữ phase tương đồng

Mỗi service sẽ có phase 1 tương ứng với một vertical slice tối thiểu:

```txt
- Phase 1 của commerce-core-service phải chạy được cùng phase 1 của order-payment-service.
- Phase 1 của auth-iam-service phải đủ để storefront và admin đăng nhập.
- Phase 1 của admin-reactjs phải đủ để quản lý content tối thiểu.
- Phase 1 của notification-tracking-go phải gửi được notification cơ bản.
- Phase 1 của integration-service phải push được các tác vụ async tối thiểu.
- Phase 1 của search-indexer-service phải index và tìm kiếm được sản phẩm.
```
