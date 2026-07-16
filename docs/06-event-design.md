# 06. Event Design - Fitness E-commerce Rebuild

## 1. Mục tiêu

RabbitMQ được dùng cho các tác vụ async:

```txt
- Integration
- Notification
- Tracking
- Search indexing
- Retry / DLQ
```

## 2. Nguyên tắc

```txt
- Event không thay thế request realtime.
- Consumer phải idempotent.
- Schema event phải ổn định.
- Database transaction phải commit trước khi publish event quan trọng.
- External system không được block checkout.
```

## 3. Event envelope chuẩn

```json
{
  "event_id": "evt_123",
  "event_type": "order.paid",
  "version": 1,
  "source": "order-payment-service",
  "occurred_at": "2026-07-16T00:00:00Z",
  "trace_id": "trace_abc",
  "data": {}
}
```

## 4. Topology RabbitMQ

```txt
Exchange: ecommerce.events
Type: topic

Exchange: ecommerce.retry
Type: topic

Exchange: ecommerce.dlx
Type: topic
```

## 5. Routing key theo domain

### Admin/content

```txt
content.page.published
content.banner.updated
content.menu.updated
content.media.updated
content.seo_metadata.updated
content.redirect.updated
```

### Auth/IAM

```txt
auth.user.created
auth.user.updated
auth.user.disabled
auth.role.updated
auth.permission.updated
auth.login.succeeded
auth.login.failed
auth.session.revoked
```

### Commerce

```txt
product.updated
price.updated
inventory.updated
inventory.reserved
inventory.released
inventory.adjusted
promotion.updated
cart.updated
checkout.prepared
lead.created
booking.created
```

### Order / payment

```txt
order.created
order.paid
order.cancelled
order.confirmed
payment.failed
payment.webhook.received
payment.refunded
```

### Integration

```txt
integration.order.export.requested
integration.order.exported
integration.order.export.failed
integration.logistics.sync.requested
integration.logistics.synced
integration.logistics.failed
reconciliation.requested
```

### Notification / tracking

```txt
notification.email.requested
notification.sms.requested
notification.zns.requested
otp.requested
otp.verified
tracking.event.created
```

### Search

```txt
search.reindex.requested
search.document.updated
search.document.deleted
```

## 6. Phase 1 event set

Phase 1 chỉ cần một tập event tối thiểu để ghép vertical slice:

```txt
- auth.login.succeeded
- content.page.published
- product.updated
- price.updated
- inventory.updated
- inventory.reserved
- inventory.released
- cart.updated
- checkout.prepared
- order.created
- order.paid
- integration.order.export.requested
- notification.email.requested
- tracking.event.created
- search.reindex.requested
```

## 7. Dead-letter và retry

```txt
Attempt 1: ngay lập tức
Attempt 2: sau 1 phút
Attempt 3: sau 5 phút
Attempt 4: sau 15 phút
Attempt 5: sau 1 giờ
Fail tiếp: đưa vào DLQ
```

## 8. Ghi chú phase tương đồng

```txt
- Phase 1 của commerce-core-service xuất ra event mà phase 1 của order-payment-service và search-indexer-service có thể consume ngay.
- Phase 1 của admin-reactjs phát content events tương thích với phase 1 của search-indexer-service.
- Phase 1 của auth-iam-service phát auth events mà storefront và admin đều dùng được.
```
