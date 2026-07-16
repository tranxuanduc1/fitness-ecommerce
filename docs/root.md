# Fitness E-commerce Rebuild

Tài liệu này là cổng vào cho toàn bộ thiết kế hệ thống. Kiến trúc đã được chỉnh lại theo yêu cầu mới:

- Bỏ service content/admin riêng cũ.
- `admin-reactjs` đảm nhận admin portal và quản lý content.
- Thêm `Auth/IAM` để xử lý xác thực và RBAC.
- Các phase giữa các service được căn hàng để phase 1 của từng service có thể ghép thành một vertical slice chạy được.

## Kiến trúc tổng quan

```txt
[Customer Browser]  -> [Cloudflare] -> [Next.js Storefront]
[Admin Browser]     -> [Cloudflare] -> [Admin ReactJS]

[Next.js Storefront] -> [Commerce Core] -> [Order & Payment]
[Next.js Storefront] -> [Search Indexer]
[Admin ReactJS]     -> [Auth/IAM]
[Admin ReactJS]     -> [Admin Content APIs]

[Order & Payment]   -> [RabbitMQ] -> [Integration Service]
[Order & Payment]   -> [RabbitMQ] -> [Notification & Tracking]
[Commerce Core]     -> [RabbitMQ] -> [Search Indexer]
[Admin ReactJS]     -> [RabbitMQ] -> [Search Indexer]
```

## Danh sách app/service

1. `Next.js Storefront`
1. `Admin ReactJS`
1. `Auth/IAM Service`
1. `Commerce Core Service`
1. `Order & Payment Service`
1. `Integration Service`
1. `Notification & Tracking Service`
1. `Search Indexer Service`

## Cấu trúc docs mới

```txt
docs/
├── 01-project-scope.md
├── 02-system-architecture.md
├── 03-service-boundary.md
├── 04-api-contract.md
├── 05-database-design.md
├── 06-event-design.md
├── phases/
└── services/
```

## Cách đọc theo phase

- Phase 1: nền tảng tối thiểu, chạy được end-to-end.
- Phase 2: hoàn thiện nghiệp vụ chính và admin flow.
- Phase 3: tự động hóa, scale và tối ưu vận hành.
- Phase 4: hardening, audit, policy và enterprise readiness.

## Tài liệu liên quan

- [Project Scope](./01-project-scope.md)
- [System Architecture](./02-system-architecture.md)
- [Service Boundary](./03-service-boundary.md)
- [API Contract](./04-api-contract.md)
- [Database Design](./05-database-design.md)
- [Event Design](./06-event-design.md)
- [Services Index](./services/README.md)
- [Phases Index](./phases/README.md)
