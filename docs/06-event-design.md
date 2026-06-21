Dưới đây là bản `docs/06-event-design.md`. Bản này bám theo kiến trúc event-driven đã chốt: RabbitMQ dùng cho integration, notification, tracking và search indexing; D365, notification, search không nằm trong realtime checkout path. 

# 06. Event Design — Fitness E-commerce Rebuild

## 1. Purpose

Tài liệu này mô tả thiết kế event-driven communication cho hệ thống **Fitness E-commerce Rebuild**.

Mục tiêu:

```txt id="z4dg90"
- Chuẩn hóa event giữa các service.
- Tách các tác vụ async khỏi realtime request.
- Giảm coupling giữa service.
- Hỗ trợ retry và dead-letter queue.
- Hỗ trợ trace/debug luồng nghiệp vụ.
- Đảm bảo các event quan trọng có idempotency.
```

Event-driven architecture được dùng cho các tác vụ:

```txt id="dxkfiq"
- Push order sang D365.
- Gửi email/SMS/Zalo ZNS.
- Update search index.
- Tracking event processing.
- Payment reconciliation.
- Logistics sync.
- Retry failed integration jobs.
```

Không dùng event để thay thế những request cần phản hồi realtime như:

```txt id="mfyl0e"
- Add to cart.
- Prepare checkout.
- Create order.
- Get product detail.
- Get order detail.
```

---

## 2. Event Design Principles

### 2.1 Event is for Async Work

Event dùng cho việc không cần block request chính.

Ví dụ đúng:

```txt id="zs6q3v"
Order & Payment tạo order thành công
→ publish order.created
→ Notification Service gửi email sau
```

Ví dụ sai:

```txt id="d8jqcx"
User add to cart
→ publish event
→ chờ consumer xử lý xong mới trả response
```

Add to cart cần response ngay, nên dùng synchronous API.

---

### 2.2 Events Must Be Idempotent

Consumer phải xử lý event theo hướng idempotent.

Lý do:

```txt id="g0w2ze"
- RabbitMQ có thể redeliver message.
- Producer có thể publish lại.
- Consumer có thể xử lý xong nhưng ack lỗi.
- Retry có thể tạo duplicate event.
```

Rule:

```txt id="m5ede5"
Cùng một event_id được consume nhiều lần thì kết quả cuối cùng vẫn không sai.
```

---

### 2.3 Event Should Use Stable Schema

Mỗi event phải có schema rõ ràng.

Bắt buộc có:

```txt id="qe5atk"
- event_id
- event_type
- version
- source
- occurred_at
- trace_id
- data
```

---

### 2.4 Event is Not Database Transaction

Không nên coi event là transaction distributed.

Rule:

```txt id="enw5gp"
Database transaction của service phải hoàn thành trước khi publish event quan trọng.
```

Ví dụ:

```txt id="lyyt7s"
Order & Payment:
1. Create order in DB.
2. Commit transaction.
3. Publish order.created event.
```

Nếu cần đảm bảo không mất event, có thể dùng **outbox pattern**.

---

### 2.5 External System Must Not Block Checkout

D365, notification provider, tracking platform không được block checkout.

Ví dụ:

```txt id="io75t4"
Order paid
→ publish order.paid
→ Integration Service push D365 async
→ Notification Service send confirmation async
```

Nếu D365 lỗi:

```txt id="r2csno"
Order vẫn paid.
D365 sync retry sau.
Nếu retry fail quá nhiều, đưa vào DLQ.
```

---

## 3. Messaging Technology

Phase 1 dùng:

```txt id="ea0dbl"
RabbitMQ
```

Lý do:

```txt id="l0thdw"
- Dễ vận hành hơn Kafka cho Phase 1.
- Phù hợp với task queue và event routing.
- Hỗ trợ topic exchange.
- Hỗ trợ retry/DLQ.
- Phù hợp với integration worker, notification worker và search indexer.
```

---

## 4. RabbitMQ Topology

### 4.1 Main Exchange

```txt id="ztluf7"
Exchange name: ecommerce.events
Exchange type: topic
Durable: true
```

Topic exchange giúp route event theo routing key.

Ví dụ:

```txt id="q9xg1r"
order.created
order.paid
payment.failed
product.updated
price.updated
inventory.updated
lead.created
booking.created
```

---

### 4.2 Dead-letter Exchange

```txt id="j739s7"
Exchange name: ecommerce.dlx
Exchange type: topic
Durable: true
```

Dùng cho message xử lý thất bại sau retry limit.

---

### 4.3 Retry Exchange

```txt id="mquk3w"
Exchange name: ecommerce.retry
Exchange type: topic
Durable: true
```

Dùng cho delayed retry nếu setup RabbitMQ delayed message plugin hoặc TTL-based retry queues.

---

## 5. Standard Event Envelope

Tất cả event nên dùng format chuẩn:

```json id="tf9gr9"
{
  "event_id": "evt_018fdc2a",
  "event_type": "order.paid",
  "version": 1,
  "source": "order-payment-service",
  "occurred_at": "2026-06-20T10:03:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "corr_checkout_001",
  "idempotency_key": "order_paid_ord_001",
  "data": {}
}
```

---

## 6. Event Envelope Fields

### 6.1 event_id

Unique ID của event.

```txt id="ig3zrq"
event_id = UUID/ULID
```

Dùng để:

```txt id="jk09m5"
- Deduplicate consumer.
- Trace event.
- Debug retry/DLQ.
```

---

### 6.2 event_type

Tên event.

Format:

```txt id="plvh94"
domain.action
```

Ví dụ:

```txt id="nudvmu"
order.created
order.paid
payment.failed
product.updated
price.updated
inventory.updated
```

---

### 6.3 version

Schema version.

Ví dụ:

```json id="y7mg6m"
"version": 1
```

Khi thay đổi schema breaking change thì tăng version.

---

### 6.4 source

Service phát event.

Ví dụ:

```txt id="ksnrba"
catalog-cms-service
commerce-core-service
order-payment-service
integration-service
notification-tracking-service
search-indexer-service
```

---

### 6.5 occurred_at

Thời điểm nghiệp vụ xảy ra.

```json id="p2qpat"
"occurred_at": "2026-06-20T10:03:00Z"
```

Không nhất thiết trùng thời điểm message được consume.

---

### 6.6 trace_id

Dùng cho distributed tracing.

Ví dụ:

```txt id="i91ar6"
trace_id từ request checkout được truyền qua event order.created/order.paid.
```

---

### 6.7 correlation_id

Dùng để group nhiều event trong cùng một business flow.

Ví dụ:

```txt id="xfj5pj"
checkout_session_id
order_id
payment_id
```

---

### 6.8 idempotency_key

Dùng để consumer xử lý idempotent.

Ví dụ:

```txt id="qxxriw"
order_paid_ord_001
d365_push_order_ord_001
notification_order_paid_ord_001_EMAIL
```

---

### 6.9 data

Payload nghiệp vụ.

Rule:

```txt id="np2oag"
data chỉ nên chứa dữ liệu cần thiết cho consumer.
Không nên nhét toàn bộ object quá lớn nếu không cần.
```

---

## 7. Event Naming Convention

Format:

```txt id="yuaoa1"
<domain>.<action>
```

Ví dụ:

```txt id="gko88i"
order.created
order.paid
payment.failed
product.updated
price.updated
inventory.updated
lead.created
booking.created
```

Không nên dùng tên mơ hồ:

```txt id="pre829"
data.changed
process.done
sync.event
```

Nên dùng tên thể hiện sự kiện nghiệp vụ đã xảy ra:

```txt id="xgwnsl"
order.paid
payment.webhook.received
d365.order.synced
notification.email.failed
```

---

## 8. Routing Key Design

Routing key nên trùng với `event_type`.

Ví dụ:

```txt id="jpszwy"
event_type: order.paid
routing_key: order.paid
```

Lợi ích:

```txt id="thj1az"
- Dễ debug.
- Dễ bind queue.
- Dễ tạo pattern.
```

Queue có thể bind theo pattern:

```txt id="e5quwl"
order.*
payment.*
product.*
price.*
inventory.*
lead.*
booking.*
```

---

## 9. Queues

### 9.1 Integration Queues

```txt id="ua103g"
integration.d365.queue
integration.logistics.queue
integration.reconciliation.queue
```

Consume:

```txt id="mvyns0"
order.paid
order.confirmed
order.d365_sync_requested
inventory.sync.requested
payment.reconciliation.requested
logistics.shipment.requested
```

---

### 9.2 Notification Queue

```txt id="zbk9ag"
notification.queue
```

Consume:

```txt id="e2s69i"
order.created
order.paid
order.cancelled
payment.failed
lead.created
booking.created
otp.requested
```

---

### 9.3 Search Indexer Queue

```txt id="wlpl5m"
search.indexer.queue
```

Consume:

```txt id="zddzfk"
product.created
product.updated
product.deleted
cms.product_content.updated
price.updated
inventory.updated
promotion.updated
category.updated
```

---

### 9.4 Tracking Queue

```txt id="w43oa3"
tracking.queue
```

Consume:

```txt id="nkzczb"
tracking.event.created
order.paid
lead.created
booking.created
```

---

### 9.5 Dead-letter Queue

```txt id="wuzlhm"
dead-letter.queue
```

Receive failed messages after retry limit.

---

## 10. Producer and Consumer Matrix

| Event                       | Producer                | Consumers                                      |
| --------------------------- | ----------------------- | ---------------------------------------------- |
| cms.page.published          | Catalog & CMS           | Search Indexer optional                        |
| cms.product_content.updated | Catalog & CMS           | Search Indexer                                 |
| cms.seo_metadata.updated    | Catalog & CMS           | Search Indexer optional                        |
| product.created             | Commerce Core           | Search Indexer, Catalog & CMS optional         |
| product.updated             | Commerce Core           | Search Indexer, Catalog & CMS optional         |
| product.deleted             | Commerce Core           | Search Indexer                                 |
| price.updated               | Commerce Core           | Search Indexer                                 |
| inventory.updated           | Commerce Core           | Search Indexer                                 |
| promotion.updated           | Commerce Core           | Search Indexer                                 |
| coupon.updated              | Commerce Core           | None / analytics optional                      |
| cart.created                | Commerce Core           | Tracking optional                              |
| cart.updated                | Commerce Core           | Tracking optional                              |
| checkout.prepared           | Commerce Core           | Tracking optional                              |
| lead.created                | Commerce Core           | Notification & Tracking                        |
| booking.created             | Commerce Core           | Notification & Tracking                        |
| order.created               | Order & Payment         | Notification & Tracking                        |
| order.paid                  | Order & Payment         | Integration, Notification & Tracking, Tracking |
| order.confirmed             | Order & Payment         | Integration, Notification & Tracking           |
| order.cancelled             | Order & Payment         | Commerce Core, Notification & Tracking         |
| payment.webhook.received    | Order & Payment         | Tracking optional                              |
| payment.succeeded           | Order & Payment         | Notification & Tracking, Tracking              |
| payment.failed              | Order & Payment         | Commerce Core, Notification & Tracking         |
| d365.order.synced           | Integration             | Order & Payment                                |
| d365.order.failed           | Integration             | Order & Payment, Admin notification optional   |
| d365.product.synced         | Integration             | Commerce Core                                  |
| d365.price.synced           | Integration             | Commerce Core                                  |
| d365.inventory.synced       | Integration             | Commerce Core                                  |
| notification.email.sent     | Notification & Tracking | Tracking optional                              |
| notification.email.failed   | Notification & Tracking | Admin notification optional                    |
| search.product.indexed      | Search Indexer          | None                                           |
| search.product.index_failed | Search Indexer          | Admin notification optional                    |

---

# 11. Core Event Schemas

## 11.1 product.created

Producer:

```txt id="n0c7rw"
Commerce Core
```

Consumers:

```txt id="rbmtxx"
Search Indexer
Catalog & CMS optional
```

Routing key:

```txt id="g5wx68"
product.created
```

Payload:

```json id="u3q59u"
{
  "event_id": "evt_product_created_001",
  "event_type": "product.created",
  "version": 1,
  "source": "commerce-core-service",
  "occurred_at": "2026-06-20T10:00:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "product_001",
  "idempotency_key": "product_created_product_001",
  "data": {
    "product_id": "product_001",
    "product_code": "KS-GM-G99",
    "sku": "KS-GM-G99",
    "category_id": "cat_ghe_massage",
    "brand": "Fitness",
    "status": "ACTIVE"
  }
}
```

---

## 11.2 cms.product_content.updated

Producer:

```txt id="ejc3vl"
Catalog & CMS
```

Consumers:

```txt id="oi0bls"
Search Indexer
```

Routing key:

```txt id="d0nb71"
cms.product_content.updated
```

Payload:

```json id="xk4r5c"
{
  "event_id": "evt_cms_product_content_updated_001",
  "event_type": "cms.product_content.updated",
  "version": 1,
  "source": "catalog-cms-service",
  "occurred_at": "2026-06-20T10:00:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "product_content_001",
  "idempotency_key": "cms_product_content_updated_product_content_001",
  "data": {
    "product_content_id": "product_content_001",
    "product_id": "product_001",
    "sku": "KS-GM-G99",
    "slug": "ghe-massage-fitness-g99",
    "display_name": "Ghế massage Fitness G99",
    "status": "PUBLISHED"
  }
}
```

---

## 11.3 price.updated

Producer:

```txt id="i1qj5u"
Commerce Core
```

Consumers:

```txt id="aw7qo9"
Search Indexer
```

Routing key:

```txt id="td5uqw"
price.updated
```

Payload:

```json id="k49y7e"
{
  "event_id": "evt_price_updated_001",
  "event_type": "price.updated",
  "version": 1,
  "source": "commerce-core-service",
  "occurred_at": "2026-06-20T10:00:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "sku_KS-GM-G99",
  "idempotency_key": "price_updated_KS-GM-G99_20260620",
  "data": {
    "sku": "KS-GM-G99",
    "base_price": 29900000,
    "web_price": 27900000,
    "sale_price": 24900000,
    "currency": "VND",
    "valid_from": "2026-06-01T00:00:00Z",
    "valid_to": "2026-06-30T23:59:59Z"
  }
}
```

---

## 11.4 inventory.updated

Producer:

```txt id="ftqsqx"
Commerce Core
```

Consumers:

```txt id="zsnz5p"
Search Indexer
```

Routing key:

```txt id="alnb6x"
inventory.updated
```

Payload:

```json id="su02yu"
{
  "event_id": "evt_inventory_updated_001",
  "event_type": "inventory.updated",
  "version": 1,
  "source": "commerce-core-service",
  "occurred_at": "2026-06-20T10:00:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "sku_KS-GM-G99",
  "idempotency_key": "inventory_updated_KS-GM-G99_20260620T100000",
  "data": {
    "sku": "KS-GM-G99",
    "available_stock": 15,
    "is_in_stock": true,
    "stock_status": "IN_STOCK",
    "synced_at": "2026-06-20T10:00:00Z"
  }
}
```

---

## 11.5 checkout.prepared

Producer:

```txt id="n3wbq0"
Commerce Core
```

Consumers:

```txt id="gpe9jd"
Tracking optional
```

Routing key:

```txt id="tlwhxs"
checkout.prepared
```

Payload:

```json id="etnc30"
{
  "event_id": "evt_checkout_prepared_001",
  "event_type": "checkout.prepared",
  "version": 1,
  "source": "commerce-core-service",
  "occurred_at": "2026-06-20T10:00:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "checkout_001",
  "idempotency_key": "checkout_prepared_checkout_001",
  "data": {
    "checkout_session_id": "checkout_001",
    "cart_id": "cart_001",
    "customer_id": "cus_001",
    "item_count": 1,
    "grand_total": 24400000,
    "currency": "VND",
    "payment_method": "VNPAY"
  }
}
```

---

## 11.6 lead.created

Producer:

```txt id="fp5qk9"
Commerce Core
```

Consumers:

```txt id="j1pzf3"
Notification & Tracking
```

Routing key:

```txt id="m9e6n2"
lead.created
```

Payload:

```json id="oewrb9"
{
  "event_id": "evt_lead_created_001",
  "event_type": "lead.created",
  "version": 1,
  "source": "commerce-core-service",
  "occurred_at": "2026-06-20T10:00:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "lead_001",
  "idempotency_key": "lead_created_lead_001",
  "data": {
    "lead_id": "lead_001",
    "full_name": "Nguyen Van A",
    "phone": "0900000000",
    "email": "customer@example.com",
    "product_sku": "KS-GM-G99",
    "source": "website",
    "utm": {
      "source": "google",
      "medium": "cpc",
      "campaign": "summer_sale"
    }
  }
}
```

---

## 11.7 booking.created

Producer:

```txt id="h11dp8"
Commerce Core
```

Consumers:

```txt id="dqfzqf"
Notification & Tracking
```

Routing key:

```txt id="kt1bmr"
booking.created
```

Payload:

```json id="gskixr"
{
  "event_id": "evt_booking_created_001",
  "event_type": "booking.created",
  "version": 1,
  "source": "commerce-core-service",
  "occurred_at": "2026-06-20T10:00:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "booking_001",
  "idempotency_key": "booking_created_booking_001",
  "data": {
    "booking_id": "booking_001",
    "full_name": "Nguyen Van A",
    "phone": "0900000000",
    "product_sku": "KS-GM-G99",
    "showroom_id": "showroom_hcm_001",
    "booking_date": "2026-06-25",
    "booking_time": "14:00"
  }
}
```

---

## 11.8 order.created

Producer:

```txt id="kd3li8"
Order & Payment
```

Consumers:

```txt id="fvkg0q"
Notification & Tracking
Tracking optional
```

Routing key:

```txt id="wwdjlv"
order.created
```

Payload:

```json id="czewrk"
{
  "event_id": "evt_order_created_001",
  "event_type": "order.created",
  "version": 1,
  "source": "order-payment-service",
  "occurred_at": "2026-06-20T10:01:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "ord_001",
  "idempotency_key": "order_created_ord_001",
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "checkout_session_id": "checkout_001",
    "customer_id": "cus_001",
    "customer_name": "Nguyen Van A",
    "customer_phone": "0900000000",
    "payment_method": "VNPAY",
    "status": "PENDING_PAYMENT",
    "payment_status": "UNPAID",
    "grand_total": 24400000,
    "currency": "VND"
  }
}
```

---

## 11.9 payment.webhook.received

Producer:

```txt id="x3i12s"
Order & Payment
```

Consumers:

```txt id="juwi4l"
Tracking optional
Admin notification optional
```

Routing key:

```txt id="xi3ot0"
payment.webhook.received
```

Payload:

```json id="hb1rqh"
{
  "event_id": "evt_payment_webhook_received_001",
  "event_type": "payment.webhook.received",
  "version": 1,
  "source": "order-payment-service",
  "occurred_at": "2026-06-20T10:03:00Z",
  "trace_id": "trace_payment_abc",
  "correlation_id": "pay_001",
  "idempotency_key": "payment_webhook_vnpay_14123456",
  "data": {
    "provider": "VNPAY",
    "order_code": "KS202606200001",
    "payment_id": "pay_001",
    "transaction_ref": "14123456",
    "signature_valid": true,
    "webhook_status": "PROCESSED"
  }
}
```

---

## 11.10 order.paid

Producer:

```txt id="ehw51q"
Order & Payment
```

Consumers:

```txt id="a7d4ao"
Integration Service
Notification & Tracking
Tracking
```

Routing key:

```txt id="nw4wg4"
order.paid
```

Payload:

```json id="zzdcqc"
{
  "event_id": "evt_order_paid_001",
  "event_type": "order.paid",
  "version": 1,
  "source": "order-payment-service",
  "occurred_at": "2026-06-20T10:03:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "ord_001",
  "idempotency_key": "order_paid_ord_001",
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "payment_id": "pay_001",
    "payment_method": "VNPAY",
    "provider_transaction_id": "14123456",
    "customer_id": "cus_001",
    "customer_name": "Nguyen Van A",
    "customer_phone": "0900000000",
    "grand_total": 24400000,
    "currency": "VND",
    "paid_at": "2026-06-20T10:03:00Z"
  }
}
```

---

## 11.11 payment.failed

Producer:

```txt id="gk9qdi"
Order & Payment
```

Consumers:

```txt id="l7xz38"
Commerce Core
Notification & Tracking
Tracking
```

Routing key:

```txt id="li3aqo"
payment.failed
```

Payload:

```json id="j961yl"
{
  "event_id": "evt_payment_failed_001",
  "event_type": "payment.failed",
  "version": 1,
  "source": "order-payment-service",
  "occurred_at": "2026-06-20T10:05:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "ord_001",
  "idempotency_key": "payment_failed_pay_001",
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "payment_id": "pay_001",
    "payment_method": "VNPAY",
    "failure_code": "PAYMENT_DECLINED",
    "failure_reason": "Payment declined by provider"
  }
}
```

---

## 11.12 order.cancelled

Producer:

```txt id="r7kq32"
Order & Payment
```

Consumers:

```txt id="apgo7c"
Commerce Core
Notification & Tracking
Integration optional
```

Routing key:

```txt id="nyid63"
order.cancelled
```

Payload:

```json id="mokqxv"
{
  "event_id": "evt_order_cancelled_001",
  "event_type": "order.cancelled",
  "version": 1,
  "source": "order-payment-service",
  "occurred_at": "2026-06-20T10:10:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "ord_001",
  "idempotency_key": "order_cancelled_ord_001",
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "reason": "PAYMENT_TIMEOUT",
    "cancelled_by": "SYSTEM"
  }
}
```

---

## 11.13 d365.order.synced

Producer:

```txt id="v7jnkd"
Integration Service
```

Consumers:

```txt id="shwptk"
Order & Payment
```

Routing key:

```txt id="zjhhmi"
d365.order.synced
```

Payload:

```json id="dywqp6"
{
  "event_id": "evt_d365_order_synced_001",
  "event_type": "d365.order.synced",
  "version": 1,
  "source": "integration-service",
  "occurred_at": "2026-06-20T10:04:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "ord_001",
  "idempotency_key": "d365_order_synced_ord_001",
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "d365_sales_order_id": "SO-D365-001",
    "synced_at": "2026-06-20T10:04:00Z"
  }
}
```

---

## 11.14 d365.order.failed

Producer:

```txt id="y0m0mz"
Integration Service
```

Consumers:

```txt id="r7777g"
Order & Payment
Admin notification optional
```

Routing key:

```txt id="uu4te0"
d365.order.failed
```

Payload:

```json id="wfvc4n"
{
  "event_id": "evt_d365_order_failed_001",
  "event_type": "d365.order.failed",
  "version": 1,
  "source": "integration-service",
  "occurred_at": "2026-06-20T10:04:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "ord_001",
  "idempotency_key": "d365_order_failed_ord_001_attempt_5",
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "job_id": "job_001",
    "attempt_count": 5,
    "error_message": "D365 timeout",
    "moved_to_dlq": true
  }
}
```

---

## 11.15 d365.product.synced

Producer:

```txt id="mfwgdu"
Integration Service
```

Consumers:

```txt id="rsj8gx"
Commerce Core
```

Routing key:

```txt id="tvo4u2"
d365.product.synced
```

Payload:

```json id="g3t62y"
{
  "event_id": "evt_d365_product_synced_001",
  "event_type": "d365.product.synced",
  "version": 1,
  "source": "integration-service",
  "occurred_at": "2026-06-20T09:00:00Z",
  "trace_id": "trace_sync_abc",
  "correlation_id": "sku_KS-GM-G99",
  "idempotency_key": "d365_product_synced_KS-GM-G99_20260620",
  "data": {
    "external_product_id": "D365-PROD-001",
    "product_code": "KS-GM-G99",
    "sku": "KS-GM-G99",
    "brand": "Fitness",
    "category_code": "GHE_MASSAGE",
    "status": "ACTIVE"
  }
}
```

---

## 11.16 d365.price.synced

Producer:

```txt id="ydvu3c"
Integration Service
```

Consumers:

```txt id="yu7oxt"
Commerce Core
```

Routing key:

```txt id="xh6b4m"
d365.price.synced
```

Payload:

```json id="b4s2ja"
{
  "event_id": "evt_d365_price_synced_001",
  "event_type": "d365.price.synced",
  "version": 1,
  "source": "integration-service",
  "occurred_at": "2026-06-20T09:00:00Z",
  "trace_id": "trace_sync_abc",
  "correlation_id": "sku_KS-GM-G99",
  "idempotency_key": "d365_price_synced_KS-GM-G99_20260620",
  "data": {
    "sku": "KS-GM-G99",
    "base_price": 29900000,
    "currency": "VND",
    "effective_from": "2026-06-20T00:00:00Z"
  }
}
```

---

## 11.17 d365.inventory.synced

Producer:

```txt id="qzgqn4"
Integration Service
```

Consumers:

```txt id="yiq98q"
Commerce Core
```

Routing key:

```txt id="rk61na"
d365.inventory.synced
```

Payload:

```json id="ybe3xs"
{
  "event_id": "evt_d365_inventory_synced_001",
  "event_type": "d365.inventory.synced",
  "version": 1,
  "source": "integration-service",
  "occurred_at": "2026-06-20T09:00:00Z",
  "trace_id": "trace_sync_abc",
  "correlation_id": "sku_KS-GM-G99",
  "idempotency_key": "d365_inventory_synced_KS-GM-G99_20260620T090000",
  "data": {
    "sku": "KS-GM-G99",
    "warehouse_code": "HCM",
    "total_stock": 20,
    "synced_at": "2026-06-20T09:00:00Z"
  }
}
```

---

## 11.18 notification.email.sent

Producer:

```txt id="ucyc3c"
Notification & Tracking
```

Consumers:

```txt id="yfnr32"
Tracking optional
```

Routing key:

```txt id="dhl0d6"
notification.email.sent
```

Payload:

```json id="d2l35z"
{
  "event_id": "evt_notification_email_sent_001",
  "event_type": "notification.email.sent",
  "version": 1,
  "source": "notification-tracking-service",
  "occurred_at": "2026-06-20T10:05:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "ord_001",
  "idempotency_key": "email_sent_order_paid_ord_001",
  "data": {
    "notification_id": "noti_001",
    "template_code": "ORDER_PAID_EMAIL",
    "recipient": "customer@example.com",
    "provider": "EMAIL_PROVIDER",
    "provider_message_id": "msg_001"
  }
}
```

---

## 11.19 search.product.indexed

Producer:

```txt id="ecnx9g"
Search Indexer
```

Consumers:

```txt id="g44r4i"
None
```

Routing key:

```txt id="ajd1gr"
search.product.indexed
```

Payload:

```json id="dl63ct"
{
  "event_id": "evt_search_product_indexed_001",
  "event_type": "search.product.indexed",
  "version": 1,
  "source": "search-indexer-service",
  "occurred_at": "2026-06-20T10:01:00Z",
  "trace_id": "trace_abc",
  "correlation_id": "sku_KS-GM-G99",
  "idempotency_key": "search_product_indexed_KS-GM-G99",
  "data": {
    "sku": "KS-GM-G99",
    "index_name": "products",
    "status": "INDEXED"
  }
}
```

---

# 12. Retry Design

## 12.1 Retry Policy

Default retry policy:

```txt id="wze5na"
Attempt 1: immediately
Attempt 2: after 1 minute
Attempt 3: after 5 minutes
Attempt 4: after 15 minutes
Attempt 5: after 1 hour
Then: move to DLQ
```

---

## 12.2 Retryable Errors

Có thể retry:

```txt id="t65x6q"
- External API timeout.
- Temporary network error.
- D365 unavailable.
- Email/SMS/ZNS provider unavailable.
- Meilisearch temporary unavailable.
- Database transient error.
```

Không nên retry:

```txt id="t4hv3m"
- Invalid event schema.
- Invalid signature.
- Missing required field.
- Business validation impossible to fix by retry.
- Unknown SKU that does not exist after validation.
```

---

## 12.3 Retry Metadata

Message retry nên có headers:

```txt id="blgd5g"
x-retry-count
x-first-failed-at
x-last-error
x-original-routing-key
x-original-exchange
```

Ví dụ:

```json id="ii5ewx"
{
  "x-retry-count": 3,
  "x-first-failed-at": "2026-06-20T10:00:00Z",
  "x-last-error": "D365 timeout",
  "x-original-routing-key": "order.paid",
  "x-original-exchange": "ecommerce.events"
}
```

---

# 13. Dead-letter Queue Design

## 13.1 When to Move to DLQ

Message được đưa vào DLQ khi:

```txt id="r1op7h"
- Retry quá số lần cho phép.
- Event payload invalid.
- Consumer xử lý fail không recover được.
- External integration fail kéo dài.
```

---

## 13.2 DLQ Payload

DLQ message nên giữ:

```txt id="zv5fox"
- Original event envelope
- Original routing key
- Consumer name
- Error message
- Stack trace summary
- Retry count
- Failed at
```

Ví dụ:

```json id="k67vby"
{
  "original_event": {
    "event_id": "evt_order_paid_001",
    "event_type": "order.paid",
    "version": 1,
    "source": "order-payment-service",
    "occurred_at": "2026-06-20T10:03:00Z",
    "trace_id": "trace_abc",
    "correlation_id": "ord_001",
    "data": {
      "order_id": "ord_001",
      "order_code": "KS202606200001"
    }
  },
  "dlq": {
    "consumer": "integration-service",
    "queue": "integration.d365.queue",
    "error_message": "D365 timeout after 5 attempts",
    "retry_count": 5,
    "failed_at": "2026-06-20T11:05:00Z"
  }
}
```

---

## 13.3 DLQ Admin Actions

Admin cần có thể:

```txt id="mxktku"
- View failed message.
- View error reason.
- View retry count.
- Retry message.
- Mark as resolved.
- Ignore message with reason.
```

---

# 14. Consumer Idempotency

## 14.1 Processed Event Store

Mỗi consumer quan trọng nên lưu processed event.

Ví dụ table:

```sql id="tiy82o"
CREATE TABLE processed_events (
    id UUID PRIMARY KEY,
    event_id VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    consumer_name VARCHAR(100) NOT NULL,
    idempotency_key VARCHAR(255) NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (event_id, consumer_name)
);
```

---

## 14.2 Idempotency Example: D365 Order Push

Event:

```txt id="jrxcdt"
order.paid
```

Consumer:

```txt id="jb7h1x"
Integration Service
```

Idempotency rule:

```txt id="az8tur"
Nếu order_id đã có d365_sales_order_id hoặc mapping đã tồn tại thì không push lần nữa.
```

---

## 14.3 Idempotency Example: Email Notification

Event:

```txt id="vg9iqd"
order.paid
```

Consumer:

```txt id="mozrtu"
Notification Service
```

Idempotency rule:

```txt id="y6un8g"
Nếu notification log đã có template ORDER_PAID_EMAIL cho order_id này với status SENT thì không gửi lại.
```

---

## 15. Outbox Pattern

### 15.1 Problem

Nếu service commit DB xong nhưng publish event fail, dữ liệu đã thay đổi nhưng event bị mất.

Ví dụ:

```txt id="w9p4x5"
Order created in DB
→ RabbitMQ publish failed
→ Notification/Integration không biết order mới
```

---

### 15.2 Solution: Outbox Table

Mỗi service quan trọng nên có outbox table.

Ví dụ trong Order & Payment:

```sql id="e3cugf"
CREATE TABLE order_payment.outbox_events (
    id UUID PRIMARY KEY,
    event_type VARCHAR(100) NOT NULL,
    routing_key VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    last_error TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ NULL
);
```

Status:

```txt id="w6hg66"
PENDING
PUBLISHED
FAILED
```

---

### 15.3 Outbox Flow

```txt id="twk83z"
1. Business transaction writes domain data.
2. Same transaction writes outbox event.
3. Background publisher reads PENDING outbox events.
4. Publisher sends event to RabbitMQ.
5. Mark outbox event as PUBLISHED.
```

Example:

```txt id="a3pg2d"
Create order transaction:
- insert orders
- insert order_items
- insert payment_transaction
- insert order_timeline
- insert outbox event order.created
commit

Outbox publisher:
- publish order.created
- mark outbox published
```

---

### 15.4 Where Outbox Is Required

Recommended for:

```txt id="cel4if"
- Order & Payment Service
- Commerce Core Service
- Integration Service
```

Optional for:

```txt id="w8nc4o"
- Catalog & CMS
- Notification & Tracking
- Search Indexer
```

---

## 16. Event Versioning

### 16.1 Non-breaking Change

Allowed without version bump:

```txt id="okbjhu"
- Add optional field.
- Add new event type.
```

Example:

```json id="j6t17a"
{
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "new_optional_field": "value"
  }
}
```

---

### 16.2 Breaking Change

Requires version bump:

```txt id="ek92qd"
- Remove field.
- Rename field.
- Change field type.
- Change semantic meaning.
```

Example:

```txt id="szz9we"
order.paid version 1 → order.paid version 2
```

---

### 16.3 Consumer Rule

Consumer nên:

```txt id="qy351b"
- Ignore unknown optional fields.
- Validate required fields.
- Reject unsupported major version.
```

---

# 17. Event Validation

Consumer phải validate:

```txt id="lal0hc"
- event_id exists
- event_type matches routing key
- version supported
- source valid
- occurred_at valid
- data required fields exist
```

Invalid event xử lý:

```txt id="dn23tl"
- Không retry vô hạn.
- Log error.
- Move to DLQ.
- Alert nếu event quan trọng.
```

---

# 18. Event Security

### 18.1 Internal Broker Only

RabbitMQ không được expose public internet.

```txt id="b7qcax"
- RabbitMQ chỉ nằm trong private network.
- Management UI chỉ cho internal/VPN.
- User/password riêng theo service.
```

---

### 18.2 Least Privilege

Mỗi service có RabbitMQ credential riêng.

Ví dụ:

```txt id="h4psrm"
commerce-core-service:
- can publish product.*, price.*, inventory.*, checkout.*, lead.*, booking.*
- cannot consume unrelated admin queues

notification-service:
- can consume notification.queue
- can publish notification.*
```

---

### 18.3 Sensitive Data

Không nên đưa dữ liệu nhạy cảm vào event nếu không cần.

Tránh:

```txt id="l9x0o5"
- Full payment raw payload
- Full card information
- OTP plain text
- Password/token
```

Có thể đưa:

```txt id="g6l33q"
- order_id
- order_code
- masked customer info nếu cần
- notification template code
- payment status
```

---

# 19. Observability for Events

### 19.1 Event Logs

Mỗi producer nên log:

```txt id="rwr2o8"
- event_id
- event_type
- routing_key
- source
- trace_id
- publish status
```

Mỗi consumer nên log:

```txt id="hs0y7u"
- event_id
- event_type
- consumer_name
- processing status
- duration_ms
- error_message nếu có
```

---

### 19.2 Metrics

Metrics cần có:

```txt id="k1f5mm"
event_published_total
event_publish_failed_total
event_consumed_total
event_consume_failed_total
event_processing_duration_ms
queue_lag
dlq_message_count
retry_message_count
```

---

### 19.3 Tracing

Trace cần truyền qua event envelope:

```txt id="j0flkx"
trace_id
correlation_id
```

Flow ví dụ:

```txt id="kprgg8"
Checkout request trace
→ order.created event
→ notification consumer
→ integration consumer
→ D365 call
```

---

# 20. Event Flow by Business Process

## 20.1 Product Update Flow

```txt id="eopanz"
Admin updates product content in CMS
→ Catalog & CMS commits data
→ publish cms.product_content.updated
→ Search Indexer consumes
→ Fetch latest content/commercial data if needed
→ Update Meilisearch
```

---

## 20.2 Price Update Flow

```txt id="nfmu07"
Promotion Manager updates price override
→ Commerce Core commits price_override
→ publish price.updated
→ Search Indexer consumes
→ Update product price in Meilisearch
```

---

## 20.3 Inventory Sync Flow

```txt id="p04uz9"
Integration syncs inventory from D365
→ publish d365.inventory.synced
→ Commerce Core consumes
→ update inventory snapshot
→ publish inventory.updated
→ Search Indexer consumes
→ update stock status in index
```

---

## 20.4 Order Paid Flow

```txt id="ayovys"
Payment webhook received
→ Order & Payment verifies signature
→ update payment/order
→ publish order.paid
→ Integration consumes and pushes D365
→ Notification consumes and sends confirmation
→ Tracking records purchase
```

---

## 20.5 D365 Failed Flow

```txt id="sumd3d"
Integration consumes order.paid
→ call D365 failed
→ retry according to policy
→ failed after max attempts
→ move to DLQ
→ publish d365.order.failed
→ Order & Payment marks D365_SYNC_FAILED
→ Admin can retry
```

---

## 20.6 Booking Flow

```txt id="tj0nhl"
Customer submits booking
→ Commerce Core creates booking
→ publish booking.created
→ Notification sends confirmation
→ Tracking records booking_showroom
```

---

## 20.7 Lead Flow

```txt id="x741pu"
Customer submits lead form
→ Commerce Core creates lead
→ publish lead.created
→ Notification alerts sales team
→ Tracking records generate_lead
```

---

# 21. Event Contract Checklist

Mỗi event mới phải có:

```txt id="kyzj8y"
- Event name
- Producer
- Consumer
- Routing key
- Payload schema
- Required fields
- Idempotency key
- Retry behavior
- DLQ behavior
- Security consideration
```

---

# 22. Events for Phase 1

Phase 1 bắt buộc có:

```txt id="q0ial3"
cms.product_content.updated
product.created
product.updated
product.deleted
price.updated
inventory.updated
promotion.updated
checkout.prepared
lead.created
booking.created
order.created
order.paid
order.confirmed
order.cancelled
payment.webhook.received
payment.succeeded
payment.failed
d365.product.synced
d365.price.synced
d365.inventory.synced
d365.order.synced
d365.order.failed
notification.email.sent
notification.email.failed
search.product.indexed
search.product.index_failed
```

Có thể thêm sau:

```txt id="odmfx7"
customer.created
cart.created
cart.updated
coupon.updated
tracking.event.created
logistics.shipment.created
logistics.status.updated
payment.reconciliation.completed
```

---

# 23. Anti-patterns to Avoid

### 23.1 Using Event for Realtime Validation

Bad:

```txt id="yp51vc"
Checkout publish event to validate stock and wait for consumer.
```

Correct:

```txt id="unib0a"
Checkout calls Commerce Core directly to validate stock.
```

---

### 23.2 Consumer Updates Another Service DB Directly

Bad:

```txt id="qca02b"
Integration Service consumes order.paid and updates orders table directly.
```

Correct:

```txt id="yrqq06"
Integration Service publishes d365.order.synced.
Order & Payment updates its own order status.
```

---

### 23.3 Event Contains Too Much Data

Bad:

```txt id="rtrsi3"
order.paid contains full order, full customer profile, raw payment payload, full address, provider response.
```

Correct:

```txt id="jjhae5"
order.paid contains order_id, order_code, payment_id, amount and essential fields.
Consumer calls internal API if it needs full detail.
```

---

### 23.4 No Idempotency

Bad:

```txt id="tjfwa3"
Notification consumer sends email every time it receives order.paid.
```

Correct:

```txt id="o19y4c"
Notification consumer checks if ORDER_PAID_EMAIL for order_id was already sent.
```

---

### 23.5 No DLQ

Bad:

```txt id="n4sl8i"
D365 failed message retries forever.
```

Correct:

```txt id="ccza1s"
Retry limited times, then move to DLQ and allow admin retry.
```

---

# 24. Summary

Event design của Fitness E-commerce Rebuild dùng RabbitMQ để xử lý các tác vụ async:

```txt id="eb8gym"
- D365 sync
- Notification
- Search indexing
- Tracking
- Payment reconciliation
- Logistics integration
```

Nguyên tắc quan trọng:

```txt id="fg7sfr"
- Event không dùng cho request cần response realtime.
- Mỗi event có envelope chuẩn.
- Consumer phải idempotent.
- Retry có giới hạn.
- Failed message phải vào DLQ.
- Payment/order event phải trace được.
- External system không được block checkout.
- Search index chỉ là read model.
- Không service nào update database của service khác thông qua event consumer.
```

Thiết kế này giúp hệ thống:

```txt id="yjlfoz"
- Giảm coupling giữa service.
- Dễ mở rộng thêm consumer.
- Dễ retry khi external system lỗi.
- Dễ debug bằng trace_id/correlation_id.
- Bảo vệ checkout khỏi D365/notification/search failure.
```
