# 02. System Architecture - Fitness E-commerce Rebuild

## 1. Tư duy kiến trúc

Hệ thống được thiết kế theo hướng headless e-commerce và service-oriented architecture.

Mục tiêu chính:

```txt
- Tách storefront và admin portal.
- Tách auth/IAM ra khỏi commerce logic.
- Tách order/payment ra khỏi cart/checkout.
- Tách content admin ra khỏi commerce core.
- Dùng event-driven cho integration, notification và search.
```

## 2. Tổng quan kiến trúc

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
[Commerce Core]     [Order & Payment]   [Search Indexer]   [Auth/IAM]
        |                  |                  |                |
        |                  |                  |                v
        |                  |                  |        [Admin ReactJS]
        |                  |                  |
        |                  v                  |
        |            [RabbitMQ Events]        |
        |                  |                  |
        |------------------|------------------|
                           |
                           v
                [Integration Service - Go]
                           |
                           v
             [Notification & Tracking - Go]
```

## 3. Thành phần chính

### 3.1 Next.js Storefront

```txt
- Render customer-facing pages
- SSR/SSG/ISR cho SEO
- Gọi commerce, order, search và auth APIs
- Không giữ business logic quan trọng
```

### 3.2 Admin ReactJS

```txt
- Quản lý content, page, banner, menu, media và SEO
- Dùng refine / Ant Design Pro style cho admin UX
- Gọi Auth/IAM để xác thực và lấy quyền
- Gọi các admin APIs để thao tác dữ liệu nghiệp vụ
```

### 3.3 Auth/IAM Service

```txt
- Xác thực user
- Quản lý identity, token và session
- Quản lý role, permission và RBAC
- Phát user JWT để các service tự xác thực bằng public key
```

### 3.4 Commerce Core Service

```txt
- Pricing
- Promotion
- Stock
- Inventory reservation / release / adjustment
- Cart
- Checkout preparation
- Customer profile and address book
- Booking and lead
```

### 3.5 Order & Payment Service

```txt
- Order lifecycle
- Payment transaction
- Webhook verification
- Refund / cancel / timeline
```

### 3.6 Integration Service

```txt
- Logistics sync
- External export if needed
- Retry and DLQ
- External reconciliation
```

### 3.7 Notification & Tracking Service

```txt
- OTP
- Email
- SMS
- ZNS
- Tracking event collector
```

### 3.8 Search Indexer Service

```txt
- Build search read model
- Sync product/category/page documents
- Search/filter/facet/sort
```

## 4. Công nghệ đề xuất

```txt
Frontend storefront: Next.js, React, TypeScript
Admin portal: React + refine / Ant Design Pro
Auth/IAM: Go + Chi + GORM + PostgreSQL/pgx
Commerce Core: Java 21, Spring Boot
Order & Payment: Java 21, Spring Boot
Integration: Go
Notification & Tracking: Go
Search Indexer: Go + Meilisearch
Queue: RabbitMQ
Database: PostgreSQL
Cache: Redis
Object storage: S3 / R2 / MinIO
CDN/WAF: Cloudflare
```

## 5. Nguyên tắc kiến trúc

```txt
- Mỗi service sở hữu dữ liệu của mình.
- Không ghi chéo database giữa các service.
- Không đưa auth/RBAC vào commerce core.
- Không để hệ thống bên ngoài nằm trong realtime checkout path.
- Search chỉ là read model, không phải source of truth.
- Content admin nằm ở admin-reactjs.
```

## 6. Luồng chính

### Browse sản phẩm

```txt
Customer -> Storefront -> Search Indexer / Commerce Core -> Render page
```

### Quản lý content

```txt
Admin -> Admin ReactJS -> Auth/IAM -> Admin content APIs -> Publish content
```

### Checkout

```txt
Customer -> Storefront -> Commerce Core -> Order & Payment -> RabbitMQ -> Integration / Notification
```

### Sync hậu kiểm

```txt
Integration Service -> logistics / external systems
Notification Service -> Email/SMS/ZNS
Search Indexer -> Meilisearch
```
