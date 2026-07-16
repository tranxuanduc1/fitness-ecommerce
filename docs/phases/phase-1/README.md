# Phase 1 - Vertical Slice

Mục tiêu của phase 1 là ghép được một luồng end-to-end chạy được thật.

```txt
Storefront: browse -> cart -> checkout shell
Admin ReactJS: login -> content CRUD cơ bản
Auth/IAM: login -> token -> baseline RBAC
Commerce Core: price -> stock -> reserve/release -> cart -> checkout prepare
Order & Payment: create order -> payment init -> webhook
Integration: export order -> external async nếu cần
Notification: OTP/email/SMS cơ bản
Search: product index -> basic search/filter
```
