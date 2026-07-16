# 05. Database Design - Fitness E-commerce Rebuild

## 1. Mục tiêu

Thiết kế database theo ownership rõ ràng:

```txt
- Content/admin data thuộc Admin ReactJS.
- Identity/RBAC thuộc Auth/IAM.
- Commerce data thuộc Commerce Core.
- Order/payment data thuộc Order & Payment.
- Integration data thuộc Integration Service.
- Notification/tracking data thuộc Notification & Tracking.
- Search là read model.
```

## 2. Database ownership

```txt
admin_content_db
auth_iam_db
commerce_core_db
order_payment_db
integration_db
notification_tracking_db
search_index (Meilisearch)
```

## 3. Admin ReactJS data

```txt
pages
page_blocks
banners
menus
media
seo_metadata
seo_redirects
articles
content_publish_jobs
content_audit_logs
```

## 4. Auth/IAM data

```txt
users
user_credentials
user_identities
sessions
refresh_tokens
roles
permissions
role_permissions
user_roles
mfa_devices
auth_audit_logs
```

## 5. Commerce Core data

```txt
customer_profiles
customer_addresses
products_commercial
skus
prices
price_overrides
promotions
coupons
coupon_usages
inventory_snapshots
inventory_ledger
inventory_reservations
inventory_adjustments
virtual_stock_rules
carts
cart_items
checkout_sessions
bookings
leads
```

Ghi chú:

```txt
- Commerce Core không giữ role/permission/admin_users.
- Customer profile có thể reference user id từ Auth/IAM nếu cần.
- Inventory được xử lý nội bộ qua ledger/reservation/adjustment.
```

## 6. Order & Payment data

```txt
orders
order_items
order_timelines
payments
payment_transactions
payment_webhook_logs
refunds
idempotency_keys
invoice_snapshots
```

## 7. Integration data

```txt
integration_sync_jobs
integration_sync_logs
external_payloads
retry_jobs
dead_letter_jobs
logistics_jobs
payment_reconciliation_jobs
```

## 8. Notification & Tracking data

```txt
notification_templates
notification_logs
otp_sessions
tracking_events
lead_notifications
delivery_attempts
```

## 9. Search index

```txt
products
categories
pages
synonyms
filterable facets
sortable fields
```

## 10. Quy ước chung

```sql
id UUID PRIMARY KEY,
created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
```

```txt
- Dùng UUID v7 hoặc ULID nếu được.
- Không dùng float cho tiền.
- Dùng snapshot cho order/payment để giữ lịch sử.
- Không ghi chéo database giữa services.
```
