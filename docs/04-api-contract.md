Dưới đây là bản `docs/04-api-contract.md`. Mình giữ đúng service boundary đã chốt trong architecture: CMS lo content/SEO, Commerce Core lo cart/pricing/checkout prep, Order & Payment lo order/payment/webhook, Integration lo D365/retry/DLQ, Notification lo OTP/notification/tracking, Search lo search/filter. 

# 04. API Contract — Fitness E-commerce Rebuild

## 1. Purpose

Tài liệu này định nghĩa API contract cho hệ thống **Fitness E-commerce Rebuild**.

Mục tiêu:

```txt id="jwotth"
- Chuẩn hóa cách frontend gọi backend.
- Chuẩn hóa response format.
- Chuẩn hóa error format.
- Chuẩn hóa pagination/filter/sort.
- Tách rõ API theo service boundary.
- Giúp frontend, backend và integration team làm việc song song.
```

Các service trong phạm vi:

```txt id="tq05ig"
1. Catalog & CMS Service
2. Commerce Core Service
3. Order & Payment Service
4. Integration Service
5. Notification & Tracking Service
6. Search Service / Search Indexer Service
```

---

## 2. API Design Principles

### 2.1 REST-first

Phase 1 ưu tiên REST API vì:

```txt id="tibrgb"
- Dễ hiểu.
- Dễ test bằng Postman/cURL.
- Phù hợp với Next.js Storefront.
- Phù hợp với Spring Boot và Go service.
- Dễ viết OpenAPI/Swagger.
```

### 2.2 JSON Format

Request và response mặc định dùng JSON.

```http id="tx91hl"
Content-Type: application/json
Accept: application/json
```

### 2.3 API Versioning

Tất cả public API nên có version prefix:

```txt id="eewsql"
/api/v1/...
```

Ví dụ:

```txt id="bq7hti"
/api/v1/commerce/cart
/api/v1/orders
/api/v1/search/products
```

### 2.4 Service Boundary

Rule quan trọng:

```txt id="k9mmj8"
Frontend hoặc service khác không được ghi trực tiếp vào database của service khác.
```

Giao tiếp giữa service nên thông qua:

```txt id="zptt3y"
- Public/Internal HTTP API
- RabbitMQ event
```

### 2.5 Idempotency

Các API quan trọng cần hỗ trợ idempotency:

```txt id="wkaqxq"
- Create order
- Create payment transaction
- Payment webhook
- Push order to D365
- Retry integration job
```

Header:

```http id="cfy0e4"
Idempotency-Key: checkout_session_123
```

---

## 3. Common Request Headers

### 3.1 Public API Headers

```http id="m2tz1u"
Authorization: Bearer <access_token>
Content-Type: application/json
Accept: application/json
X-Request-Id: req_123
X-Client-Platform: web
X-Client-Version: 1.0.0
```

### 3.2 Internal API Headers

```http id="a9wvof"
X-Internal-Token: <internal_service_token>
X-Service-Name: commerce-core-service
X-Request-Id: req_123
X-Trace-Id: trace_abc
Content-Type: application/json
```

### 3.3 Tracking Headers

```http id="aafn9u"
X-Session-Id: sess_123
X-Anonymous-Id: anon_123
X-UTM-Source: google
X-UTM-Medium: cpc
X-UTM-Campaign: massage-chair-sale
```

---

## 4. Common Response Format

### 4.1 Success Response

```json id="yq93vs"
{
  "success": true,
  "data": {},
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

### 4.2 List Response

```json id="ypzalo"
{
  "success": true,
  "data": [],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 100,
    "total_pages": 5
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

### 4.3 Error Response

```json id="dwvdx0"
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request data",
    "details": [
      {
        "field": "phone",
        "message": "Phone number is required"
      }
    ]
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 5. Common Error Codes

```txt id="t0u6yb"
VALIDATION_ERROR
UNAUTHORIZED
FORBIDDEN
NOT_FOUND
CONFLICT
RATE_LIMITED
INTERNAL_SERVER_ERROR
SERVICE_UNAVAILABLE
INVALID_COUPON
OUT_OF_STOCK
PRICE_CHANGED
CHECKOUT_SESSION_EXPIRED
PAYMENT_FAILED
PAYMENT_SIGNATURE_INVALID
ORDER_NOT_FOUND
D365_SYNC_FAILED
```

---

## 6. Pagination, Filtering and Sorting

### 6.1 Pagination Query

```http id="v4ybtc"
GET /api/v1/admin/orders?page=1&page_size=20
```

Rules:

```txt id="ldzutq"
- page starts from 1.
- default page_size = 20.
- max page_size = 100.
```

### 6.2 Sorting Query

```http id="te0zub"
GET /api/v1/search/products?sort=price_asc
```

Common sort values:

```txt id="pihd9h"
newest
price_asc
price_desc
bestseller
rating
```

### 6.3 Filtering Query

```http id="w60m5p"
GET /api/v1/search/products?category=ghe-massage&price_min=10000000&price_max=50000000&brand=fitness
```

---

# 7. Catalog & CMS API

Base path:

```txt id="pxw3ek"
/api/v1/cms
```

## 7.1 Get Page by Slug

```http id="m6chm7"
GET /api/v1/cms/pages/{slug}
```

Example:

```http id="rowc7i"
GET /api/v1/cms/pages/home
```

Response:

```json id="h3l9cv"
{
  "success": true,
  "data": {
    "id": "page_001",
    "slug": "home",
    "title": "Trang chủ",
    "status": "published",
    "seo": {
      "title": "Fitness - Thiết bị chăm sóc sức khỏe",
      "description": "Mua ghế massage, máy chạy bộ, thiết bị thể thao chính hãng Fitness.",
      "canonical_url": "https://fitness.vn"
    },
    "blocks": [
      {
        "type": "hero_banner",
        "data": {
          "title": "Khuyến mãi ghế massage",
          "image_url": "https://cdn.fitness.vn/banner.jpg",
          "cta_url": "/danh-muc/ghe-massage"
        }
      }
    ]
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 7.2 Get Banners

```http id="vsqcig"
GET /api/v1/cms/banners?position=home_hero
```

Response:

```json id="a2ga1p"
{
  "success": true,
  "data": [
    {
      "id": "banner_001",
      "position": "home_hero",
      "title": "Summer Sale",
      "image_url": "https://cdn.fitness.vn/banner.jpg",
      "link_url": "/landing/summer-sale",
      "start_at": "2026-06-01T00:00:00Z",
      "end_at": "2026-06-30T23:59:59Z"
    }
  ],
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 7.3 Get Main Menu

```http id="k9g66x"
GET /api/v1/cms/menus/main
```

Response:

```json id="z8ul0i"
{
  "success": true,
  "data": {
    "id": "menu_main",
    "items": [
      {
        "label": "Ghế massage",
        "url": "/danh-muc/ghe-massage",
        "children": [
          {
            "label": "Ghế massage toàn thân",
            "url": "/danh-muc/ghe-massage-toan-than"
          }
        ]
      }
    ]
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 7.4 Get Product Content

```http id="fgsyp1"
GET /api/v1/cms/products/{slug}/content
```

Response:

```json id="jokj53"
{
  "success": true,
  "data": {
    "slug": "ghe-massage-fitness-g99",
    "display_name": "Ghế massage Fitness G99",
    "short_description": "Ghế massage cao cấp cho gia đình.",
    "description": "<p>Nội dung HTML hoặc rich text...</p>",
    "media": [
      {
        "type": "image",
        "url": "https://cdn.fitness.vn/products/g99.jpg",
        "alt": "Ghế massage Fitness G99"
      }
    ],
    "specifications": [
      {
        "name": "Công suất",
        "value": "150W"
      }
    ],
    "faq": [
      {
        "question": "Sản phẩm có bảo hành không?",
        "answer": "Có, sản phẩm được bảo hành theo chính sách Fitness."
      }
    ],
    "seo": {
      "title": "Ghế massage Fitness G99",
      "description": "Mua ghế massage Fitness G99 chính hãng.",
      "canonical_url": "https://fitness.vn/san-pham/ghe-massage-fitness-g99"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 7.5 Get Redirect Mapping

```http id="t4epgv"
GET /api/v1/cms/seo/redirect?old_url=/old-product-url
```

Response:

```json id="sy2y2x"
{
  "success": true,
  "data": {
    "old_url": "/old-product-url",
    "new_url": "/san-pham/ghe-massage-fitness-g99",
    "status_code": 301
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 7.6 Get Sitemap Entries

```http id="kh2hsv"
GET /api/v1/cms/sitemap
```

Response:

```json id="t6f91m"
{
  "success": true,
  "data": [
    {
      "url": "https://fitness.vn/",
      "last_modified": "2026-06-20T00:00:00Z",
      "change_frequency": "daily",
      "priority": 1.0
    },
    {
      "url": "https://fitness.vn/san-pham/ghe-massage-fitness-g99",
      "last_modified": "2026-06-18T00:00:00Z",
      "change_frequency": "weekly",
      "priority": 0.8
    }
  ],
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

# 8. Search API

Base path:

```txt id="x3twgc"
/api/v1/search
```

## 8.1 Search Products

```http id="gyujtd"
GET /api/v1/search/products?q=massage&category=ghe-massage&price_min=10000000&price_max=50000000&sort=price_asc&page=1&page_size=20
```

Query params:

```txt id="rzdv5t"
q
category
brand
price_min
price_max
features
rating_min
is_in_stock
has_promotion
sort
page
page_size
```

Response:

```json id="huyyiv"
{
  "success": true,
  "data": [
    {
      "id": "sku_001",
      "sku": "KS-GM-G99",
      "slug": "ghe-massage-fitness-g99",
      "name": "Ghế massage Fitness G99",
      "thumbnail_url": "https://cdn.fitness.vn/products/g99.jpg",
      "category": {
        "id": "cat_ghe_massage",
        "name": "Ghế massage",
        "slug": "ghe-massage"
      },
      "brand": "Fitness",
      "price": 29900000,
      "sale_price": 24900000,
      "currency": "VND",
      "is_in_stock": true,
      "promotion_badge": "Giảm 5 triệu",
      "rating": 4.8
    }
  ],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 120,
    "total_pages": 6
  },
  "facets": {
    "brands": [
      {
        "value": "Fitness",
        "count": 120
      }
    ],
    "price_ranges": [
      {
        "label": "10M - 20M",
        "min": 10000000,
        "max": 20000000,
        "count": 40
      }
    ]
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 8.2 Get Search Suggestions

```http id="yy92d1"
GET /api/v1/search/suggestions?q=ghe
```

Response:

```json id="z88itb"
{
  "success": true,
  "data": [
    {
      "type": "keyword",
      "value": "ghế massage"
    },
    {
      "type": "product",
      "value": "Ghế massage Fitness G99",
      "slug": "ghe-massage-fitness-g99"
    }
  ],
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 8.3 Internal Reindex Products

Internal only.

```http id="jby8wt"
POST /api/v1/internal/search/reindex/products
```

Headers:

```http id="jofumg"
X-Internal-Token: <internal_token>
```

Request:

```json id="m8hppy"
{
  "mode": "full"
}
```

Response:

```json id="hnbi3k"
{
  "success": true,
  "data": {
    "job_id": "reindex_job_001",
    "status": "queued"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

# 9. Commerce Core API

Base path:

```txt id="g147bo"
/api/v1/commerce
```

---

## 9.1 Get Product Price

```http id="tvty72"
GET /api/v1/commerce/products/{sku}/price
```

Response:

```json id="wqotsd"
{
  "success": true,
  "data": {
    "sku": "KS-GM-G99",
    "base_price": 29900000,
    "web_price": 27900000,
    "sale_price": 24900000,
    "currency": "VND",
    "discount_amount": 5000000,
    "discount_percent": 16.72,
    "promotion_badge": "Giảm 5 triệu",
    "valid_from": "2026-06-01T00:00:00Z",
    "valid_to": "2026-06-30T23:59:59Z"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 9.2 Get Product Availability

```http id="tfoztp"
GET /api/v1/commerce/products/{sku}/availability
```

Response:

```json id="szf1n2"
{
  "success": true,
  "data": {
    "sku": "KS-GM-G99",
    "is_in_stock": true,
    "available_stock": 15,
    "stock_status": "IN_STOCK",
    "allow_backorder": false
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 9.3 Get Cart

```http id="g7vlrd"
GET /api/v1/commerce/cart
```

Headers:

```http id="kr5jko"
Authorization: Bearer <access_token>
X-Session-Id: sess_123
```

Response:

```json id="bzfzsz"
{
  "success": true,
  "data": {
    "cart_id": "cart_001",
    "customer_id": "cus_001",
    "items": [
      {
        "id": "cart_item_001",
        "sku": "KS-GM-G99",
        "name": "Ghế massage Fitness G99",
        "thumbnail_url": "https://cdn.fitness.vn/products/g99.jpg",
        "quantity": 1,
        "unit_price": 24900000,
        "line_total": 24900000,
        "is_available": true
      }
    ],
    "summary": {
      "subtotal": 24900000,
      "discount_total": 0,
      "shipping_fee": 0,
      "grand_total": 24900000,
      "currency": "VND"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 9.4 Add Cart Item

```http id="jsg4h3"
POST /api/v1/commerce/cart/items
```

Request:

```json id="x1povo"
{
  "sku": "KS-GM-G99",
  "quantity": 1
}
```

Response:

```json id="xoxgay"
{
  "success": true,
  "data": {
    "cart_id": "cart_001",
    "item_count": 1,
    "summary": {
      "subtotal": 24900000,
      "discount_total": 0,
      "shipping_fee": 0,
      "grand_total": 24900000,
      "currency": "VND"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

Possible errors:

```txt id="kvzrp5"
OUT_OF_STOCK
PRICE_CHANGED
VALIDATION_ERROR
```

---

## 9.5 Update Cart Item

```http id="j8a6yd"
PATCH /api/v1/commerce/cart/items/{item_id}
```

Request:

```json id="xoxcle"
{
  "quantity": 2
}
```

Response:

```json id="m0qx7c"
{
  "success": true,
  "data": {
    "cart_id": "cart_001",
    "item_count": 2,
    "summary": {
      "subtotal": 49800000,
      "discount_total": 0,
      "shipping_fee": 0,
      "grand_total": 49800000,
      "currency": "VND"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 9.6 Remove Cart Item

```http id="lb2k48"
DELETE /api/v1/commerce/cart/items/{item_id}
```

Response:

```json id="uq8d96"
{
  "success": true,
  "data": {
    "cart_id": "cart_001",
    "item_count": 0,
    "summary": {
      "subtotal": 0,
      "discount_total": 0,
      "shipping_fee": 0,
      "grand_total": 0,
      "currency": "VND"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 9.7 Apply Coupon

```http id="vg7h8r"
POST /api/v1/commerce/cart/apply-coupon
```

Request:

```json id="hbym2a"
{
  "coupon_code": "SUMMER500K"
}
```

Response:

```json id="wcc0ra"
{
  "success": true,
  "data": {
    "coupon_code": "SUMMER500K",
    "discount_amount": 500000,
    "cart_summary": {
      "subtotal": 24900000,
      "discount_total": 500000,
      "shipping_fee": 0,
      "grand_total": 24400000,
      "currency": "VND"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

Possible errors:

```txt id="i4lzeg"
INVALID_COUPON
COUPON_EXPIRED
COUPON_USAGE_LIMIT_EXCEEDED
MIN_SPEND_NOT_REACHED
```

---

## 9.8 Prepare Checkout

```http id="gh4gy4"
POST /api/v1/commerce/checkout/prepare
```

Request:

```json id="ex4htl"
{
  "cart_id": "cart_001",
  "shipping_address": {
    "full_name": "Nguyen Van A",
    "phone": "0900000000",
    "province": "Ho Chi Minh",
    "district": "Binh Thanh",
    "ward": "Ward 1",
    "address_line": "123 Nguyen Huu Canh"
  },
  "payment_method": "VNPAY",
  "coupon_code": "SUMMER500K"
}
```

Response:

```json id="jn9lvh"
{
  "success": true,
  "data": {
    "checkout_session_id": "checkout_001",
    "expires_at": "2026-06-20T10:15:00Z",
    "cart_id": "cart_001",
    "customer": {
      "customer_id": "cus_001",
      "full_name": "Nguyen Van A",
      "phone": "0900000000"
    },
    "items": [
      {
        "sku": "KS-GM-G99",
        "name": "Ghế massage Fitness G99",
        "quantity": 1,
        "unit_price": 24900000,
        "line_total": 24900000
      }
    ],
    "summary": {
      "subtotal": 24900000,
      "discount_total": 500000,
      "shipping_fee": 0,
      "grand_total": 24400000,
      "currency": "VND"
    },
    "stock_reservations": [
      {
        "sku": "KS-GM-G99",
        "quantity": 1,
        "reserved_until": "2026-06-20T10:15:00Z"
      }
    ]
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

Possible errors:

```txt id="l8u5f4"
OUT_OF_STOCK
PRICE_CHANGED
INVALID_COUPON
CHECKOUT_SESSION_EXPIRED
VALIDATION_ERROR
```

---

## 9.9 Customer OTP Login

```http id="hkg6ce"
POST /api/v1/commerce/customers/login/otp
```

Request:

```json id="h290mx"
{
  "phone": "0900000000"
}
```

Response:

```json id="l3xm5p"
{
  "success": true,
  "data": {
    "otp_session_id": "otp_001",
    "expires_in": 300
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 9.10 Verify OTP

```http id="k30blc"
POST /api/v1/commerce/customers/verify-otp
```

Request:

```json id="plu31b"
{
  "otp_session_id": "otp_001",
  "otp_code": "123456"
}
```

Response:

```json id="beaxh9"
{
  "success": true,
  "data": {
    "access_token": "jwt_access_token",
    "expires_in": 900,
    "customer": {
      "id": "cus_001",
      "phone": "0900000000",
      "full_name": "Nguyen Van A"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

Note:

```txt id="p84sq5"
Refresh token nên được set bằng HttpOnly Secure SameSite cookie từ response header.
```

---

## 9.11 Create Booking

```http id="xebgsp"
POST /api/v1/commerce/bookings
```

Request:

```json id="jr0u8n"
{
  "full_name": "Nguyen Van A",
  "phone": "0900000000",
  "product_sku": "KS-GM-G99",
  "showroom_id": "showroom_hcm_001",
  "booking_date": "2026-06-25",
  "booking_time": "14:00",
  "note": "Muốn trải nghiệm ghế massage",
  "utm": {
    "source": "facebook",
    "medium": "cpc",
    "campaign": "summer_sale"
  }
}
```

Response:

```json id="al7tau"
{
  "success": true,
  "data": {
    "booking_id": "booking_001",
    "status": "PENDING_CONFIRMATION"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 9.12 Create Lead

```http id="dxr954"
POST /api/v1/commerce/leads
```

Request:

```json id="l6dk94"
{
  "full_name": "Nguyen Van A",
  "phone": "0900000000",
  "email": "customer@example.com",
  "product_sku": "KS-GM-G99",
  "message": "Tôi cần tư vấn sản phẩm này",
  "utm": {
    "source": "google",
    "medium": "cpc",
    "campaign": "search_ads"
  }
}
```

Response:

```json id="us9rcr"
{
  "success": true,
  "data": {
    "lead_id": "lead_001",
    "status": "NEW"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

# 10. Order & Payment API

Base path:

```txt id="sm9d7g"
/api/v1
```

---

## 10.1 Create Order

```http id="jxm6zd"
POST /api/v1/orders
```

Headers:

```http id="pytyml"
Authorization: Bearer <access_token>
Idempotency-Key: checkout_001
```

Request:

```json id="v6fo9u"
{
  "checkout_session_id": "checkout_001",
  "payment_method": "VNPAY",
  "customer_note": "Giao hàng giờ hành chính"
}
```

Response:

```json id="asdug0"
{
  "success": true,
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "status": "PENDING_PAYMENT",
    "payment_status": "UNPAID",
    "payment": {
      "payment_id": "pay_001",
      "method": "VNPAY",
      "amount": 24400000,
      "currency": "VND",
      "payment_url": "https://sandbox.vnpay.vn/payment-url"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

Possible errors:

```txt id="vpt8jz"
CHECKOUT_SESSION_EXPIRED
ORDER_ALREADY_CREATED
PRICE_CHANGED
OUT_OF_STOCK
VALIDATION_ERROR
```

---

## 10.2 Get Order by Code

```http id="g6nlnp"
GET /api/v1/orders/{order_code}
```

Response:

```json id="v93q4l"
{
  "success": true,
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "status": "PAID",
    "payment_status": "PAID",
    "customer": {
      "full_name": "Nguyen Van A",
      "phone": "0900000000"
    },
    "items": [
      {
        "sku": "KS-GM-G99",
        "name": "Ghế massage Fitness G99",
        "quantity": 1,
        "unit_price": 24900000,
        "line_total": 24900000
      }
    ],
    "summary": {
      "subtotal": 24900000,
      "discount_total": 500000,
      "shipping_fee": 0,
      "grand_total": 24400000,
      "currency": "VND"
    },
    "created_at": "2026-06-20T10:00:00Z"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 10.3 Order Lookup

```http id="g6brf4"
GET /api/v1/orders/lookup?phone=0900000000&order_code=KS202606200001
```

Response:

```json id="e59zoc"
{
  "success": true,
  "data": {
    "order_id": "ord_001",
    "order_code": "KS202606200001",
    "status": "PAID",
    "payment_status": "PAID",
    "created_at": "2026-06-20T10:00:00Z"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 10.4 Get Order Timeline

```http id="ka4dcb"
GET /api/v1/orders/{order_id}/timeline
```

Response:

```json id="cibfbf"
{
  "success": true,
  "data": [
    {
      "status": "PENDING_PAYMENT",
      "message": "Order created",
      "created_at": "2026-06-20T10:00:00Z"
    },
    {
      "status": "PAID",
      "message": "Payment confirmed by VNPay",
      "created_at": "2026-06-20T10:03:00Z"
    },
    {
      "status": "D365_SYNCED",
      "message": "Order synced to D365",
      "created_at": "2026-06-20T10:04:00Z"
    }
  ],
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 10.5 Create VNPay Payment

```http id="i1ys48"
POST /api/v1/payments/vnpay/create
```

Request:

```json id="e7tsmo"
{
  "order_id": "ord_001",
  "return_url": "https://fitness.vn/payment/result"
}
```

Response:

```json id="cibm1a"
{
  "success": true,
  "data": {
    "payment_id": "pay_001",
    "payment_url": "https://sandbox.vnpay.vn/payment-url",
    "expires_at": "2026-06-20T10:15:00Z"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 10.6 VNPay Webhook

```http id="cn2n4p"
POST /api/v1/webhooks/vnpay
```

Request:

```json id="jrgdls"
{
  "vnp_TxnRef": "KS202606200001",
  "vnp_Amount": "2440000000",
  "vnp_ResponseCode": "00",
  "vnp_TransactionNo": "14123456",
  "vnp_BankCode": "NCB",
  "vnp_PayDate": "20260620100300",
  "vnp_SecureHash": "secure_hash"
}
```

Response:

```json id="ixbjag"
{
  "success": true,
  "data": {
    "message": "Webhook processed",
    "order_code": "KS202606200001",
    "payment_status": "PAID"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:03:00Z"
  }
}
```

Important rules:

```txt id="z6hfn7"
- Verify signature before processing.
- Store raw webhook summary.
- Must be idempotent.
- Same webhook called multiple times must not double-update order.
```

---

## 10.7 MoMo Webhook

```http id="k78cn5"
POST /api/v1/webhooks/momo
```

Request:

```json id="cl21d6"
{
  "partnerCode": "MOMO",
  "orderId": "KS202606200001",
  "requestId": "req_momo_001",
  "amount": 24400000,
  "resultCode": 0,
  "message": "Successful",
  "transId": 123456789,
  "signature": "signature"
}
```

Response:

```json id="c6k556"
{
  "success": true,
  "data": {
    "message": "Webhook processed",
    "order_code": "KS202606200001",
    "payment_status": "PAID"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:03:00Z"
  }
}
```

---

# 11. Notification & Tracking API

Base path:

```txt id="as2rel"
/api/v1/notifications
/api/v1/tracking
```

---

## 11.1 Request OTP

```http id="ou8d5j"
POST /api/v1/notifications/otp/request
```

Request:

```json id="dbwudr"
{
  "phone": "0900000000",
  "purpose": "CUSTOMER_LOGIN"
}
```

Response:

```json id="knhfvq"
{
  "success": true,
  "data": {
    "otp_session_id": "otp_001",
    "expires_in": 300
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 11.2 Verify OTP

```http id="b3nstt"
POST /api/v1/notifications/otp/verify
```

Request:

```json id="i1rvld"
{
  "otp_session_id": "otp_001",
  "otp_code": "123456"
}
```

Response:

```json id="ikt6e2"
{
  "success": true,
  "data": {
    "verified": true
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 11.3 Send Email

Internal only.

```http id="ors1zz"
POST /api/v1/internal/notifications/email
```

Request:

```json id="lvqn2k"
{
  "template_code": "ORDER_CREATED_EMAIL",
  "to": "customer@example.com",
  "variables": {
    "customer_name": "Nguyen Van A",
    "order_code": "KS202606200001",
    "grand_total": "24,400,000 VND"
  }
}
```

Response:

```json id="rxjjl8"
{
  "success": true,
  "data": {
    "notification_id": "noti_001",
    "status": "QUEUED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 11.4 Send SMS

Internal only.

```http id="uu62gd"
POST /api/v1/internal/notifications/sms
```

Request:

```json id="k8bfko"
{
  "template_code": "ORDER_PAID_SMS",
  "phone": "0900000000",
  "variables": {
    "order_code": "KS202606200001"
  }
}
```

Response:

```json id="c0toda"
{
  "success": true,
  "data": {
    "notification_id": "noti_002",
    "status": "QUEUED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 11.5 Create Tracking Event

```http id="qacwr0"
POST /api/v1/tracking/events
```

Request:

```json id="sqv85r"
{
  "event_name": "add_to_cart",
  "anonymous_id": "anon_001",
  "session_id": "sess_001",
  "customer_id": "cus_001",
  "occurred_at": "2026-06-20T10:00:00Z",
  "page_url": "https://fitness.vn/san-pham/ghe-massage-fitness-g99",
  "utm": {
    "source": "google",
    "medium": "cpc",
    "campaign": "summer_sale"
  },
  "data": {
    "sku": "KS-GM-G99",
    "quantity": 1,
    "price": 24900000
  }
}
```

Response:

```json id="ks1vms"
{
  "success": true,
  "data": {
    "event_id": "track_001",
    "status": "RECORDED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

# 12. Integration API

Most Integration APIs are internal only.

Base path:

```txt id="p5kukb"
/api/v1/internal/integrations
```

---

## 12.1 Trigger D365 Product Sync

```http id="dgx4sc"
POST /api/v1/internal/integrations/d365/sync-products
```

Request:

```json id="k59ne7"
{
  "mode": "incremental",
  "from": "2026-06-20T00:00:00Z"
}
```

Response:

```json id="fbpcan"
{
  "success": true,
  "data": {
    "job_id": "sync_job_001",
    "status": "QUEUED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 12.2 Trigger D365 Price Sync

```http id="kgnm6d"
POST /api/v1/internal/integrations/d365/sync-prices
```

Request:

```json id="rj0zev"
{
  "mode": "incremental",
  "from": "2026-06-20T00:00:00Z"
}
```

Response:

```json id="qsnsoe"
{
  "success": true,
  "data": {
    "job_id": "sync_job_002",
    "status": "QUEUED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 12.3 Trigger D365 Inventory Sync

```http id="nr42p2"
POST /api/v1/internal/integrations/d365/sync-inventory
```

Request:

```json id="ay4146"
{
  "mode": "incremental",
  "from": "2026-06-20T00:00:00Z"
}
```

Response:

```json id="gpm6ou"
{
  "success": true,
  "data": {
    "job_id": "sync_job_003",
    "status": "QUEUED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 12.4 Push Order to D365

Internal only.

```http id="wst883"
POST /api/v1/internal/integrations/d365/push-order/{order_id}
```

Headers:

```http id="cdgacj"
Idempotency-Key: d365_push_order_ord_001
```

Request:

```json id="f16cmn"
{
  "reason": "manual_retry"
}
```

Response:

```json id="bf5gjd"
{
  "success": true,
  "data": {
    "job_id": "d365_push_001",
    "order_id": "ord_001",
    "status": "QUEUED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 12.5 Get Failed Jobs

```http id="t7uidz"
GET /api/v1/internal/integrations/jobs/failed?page=1&page_size=20
```

Response:

```json id="w2gx56"
{
  "success": true,
  "data": [
    {
      "job_id": "job_001",
      "type": "D365_PUSH_ORDER",
      "status": "FAILED",
      "attempt_count": 5,
      "last_error": "D365 timeout",
      "created_at": "2026-06-20T10:00:00Z",
      "updated_at": "2026-06-20T11:00:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 1,
    "total_pages": 1
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T11:00:00Z"
  }
}
```

---

## 12.6 Retry Job

```http id="wur4hd"
POST /api/v1/internal/integrations/jobs/{job_id}/retry
```

Request:

```json id="p5vumi"
{
  "reason": "Manual retry after D365 recovered"
}
```

Response:

```json id="xpwv0u"
{
  "success": true,
  "data": {
    "job_id": "job_001",
    "status": "RETRY_QUEUED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T11:00:00Z"
  }
}
```

---

# 13. Admin API

Admin APIs cần authentication và authorization.

Base path:

```txt id="lmxgve"
/api/v1/admin
```

---

## 13.1 Get Orders

```http id="jxyd60"
GET /api/v1/admin/orders?status=PAID&page=1&page_size=20
```

Response:

```json id="s0d8bb"
{
  "success": true,
  "data": [
    {
      "order_id": "ord_001",
      "order_code": "KS202606200001",
      "customer_name": "Nguyen Van A",
      "customer_phone": "0900000000",
      "status": "PAID",
      "payment_status": "PAID",
      "grand_total": 24400000,
      "created_at": "2026-06-20T10:00:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 1,
    "total_pages": 1
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 13.2 Update Order Status

```http id="kmbu7x"
PATCH /api/v1/admin/orders/{order_id}/status
```

Request:

```json id="dmgd57"
{
  "status": "CONFIRMED",
  "reason": "Confirmed by order manager"
}
```

Response:

```json id="z6h3mn"
{
  "success": true,
  "data": {
    "order_id": "ord_001",
    "status": "CONFIRMED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

Rules:

```txt id="w7f0nm"
- Must check permission ORDER_MANAGER.
- Must create order timeline entry.
- Must create audit log.
- Invalid status transition must be rejected.
```

---

## 13.3 Get Payments

```http id="gw2z7f"
GET /api/v1/admin/payments?status=PAID&page=1&page_size=20
```

Response:

```json id="f68wpw"
{
  "success": true,
  "data": [
    {
      "payment_id": "pay_001",
      "order_code": "KS202606200001",
      "method": "VNPAY",
      "status": "PAID",
      "amount": 24400000,
      "transaction_ref": "14123456",
      "paid_at": "2026-06-20T10:03:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 1,
    "total_pages": 1
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 13.4 Get Payment Webhook Logs

```http id="ovpomg"
GET /api/v1/admin/payment-webhook-logs?order_code=KS202606200001
```

Response:

```json id="vxw8eh"
{
  "success": true,
  "data": [
    {
      "id": "webhook_log_001",
      "provider": "VNPAY",
      "order_code": "KS202606200001",
      "status": "PROCESSED",
      "signature_valid": true,
      "received_at": "2026-06-20T10:03:00Z"
    }
  ],
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 13.5 Get Leads

```http id="v2he7b"
GET /api/v1/admin/leads?status=NEW&page=1&page_size=20
```

Response:

```json id="lhfu64"
{
  "success": true,
  "data": [
    {
      "lead_id": "lead_001",
      "full_name": "Nguyen Van A",
      "phone": "0900000000",
      "product_sku": "KS-GM-G99",
      "status": "NEW",
      "created_at": "2026-06-20T10:00:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 1,
    "total_pages": 1
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 13.6 Get Bookings

```http id="yiml2p"
GET /api/v1/admin/bookings?status=PENDING_CONFIRMATION&page=1&page_size=20
```

Response:

```json id="hjftza"
{
  "success": true,
  "data": [
    {
      "booking_id": "booking_001",
      "full_name": "Nguyen Van A",
      "phone": "0900000000",
      "product_sku": "KS-GM-G99",
      "showroom_id": "showroom_hcm_001",
      "booking_date": "2026-06-25",
      "booking_time": "14:00",
      "status": "PENDING_CONFIRMATION",
      "created_at": "2026-06-20T10:00:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 1,
    "total_pages": 1
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 13.7 Create Price Override

```http id="k5oim2"
POST /api/v1/admin/prices/override
```

Request:

```json id="zv4fz9"
{
  "sku": "KS-GM-G99",
  "web_price": 27900000,
  "sale_price": 24900000,
  "valid_from": "2026-06-01T00:00:00Z",
  "valid_to": "2026-06-30T23:59:59Z",
  "reason": "Summer campaign"
}
```

Response:

```json id="zz1czy"
{
  "success": true,
  "data": {
    "price_override_id": "price_override_001",
    "sku": "KS-GM-G99",
    "status": "ACTIVE"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

Rules:

```txt id="w88xp7"
- Must check permission PROMOTION_MANAGER.
- Must create audit log.
- Must publish price.updated event.
```

---

## 13.8 Create Promotion

```http id="d2ny2k"
POST /api/v1/admin/promotions
```

Request:

```json id="ovrq65"
{
  "name": "Summer Sale",
  "type": "PERCENTAGE",
  "value": 10,
  "start_at": "2026-06-01T00:00:00Z",
  "end_at": "2026-06-30T23:59:59Z",
  "conditions": {
    "category_ids": ["cat_ghe_massage"],
    "min_spend": 10000000
  }
}
```

Response:

```json id="fu7vy1"
{
  "success": true,
  "data": {
    "promotion_id": "promo_001",
    "status": "ACTIVE"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 13.9 Get Audit Logs

```http id="pkdkfy"
GET /api/v1/admin/audit-logs?entity_type=PRICE&page=1&page_size=20
```

Response:

```json id="iguwq2"
{
  "success": true,
  "data": [
    {
      "audit_id": "audit_001",
      "actor_id": "admin_001",
      "actor_email": "admin@fitness.vn",
      "action": "CREATE_PRICE_OVERRIDE",
      "entity_type": "PRICE",
      "entity_id": "price_override_001",
      "before": null,
      "after": {
        "sku": "KS-GM-G99",
        "sale_price": 24900000
      },
      "created_at": "2026-06-20T10:00:00Z"
    }
  ],
  "pagination": {
    "page": 1,
    "page_size": 20,
    "total_items": 1,
    "total_pages": 1
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

# 14. Internal Service-to-Service API

## 14.1 Commerce Core: Validate Checkout Session

Used by Order & Payment.

```http id="s1k2e9"
GET /api/v1/internal/commerce/checkout-sessions/{checkout_session_id}
```

Response:

```json id="zmqbab"
{
  "success": true,
  "data": {
    "checkout_session_id": "checkout_001",
    "status": "VALID",
    "expires_at": "2026-06-20T10:15:00Z",
    "cart_id": "cart_001",
    "customer_id": "cus_001",
    "items": [
      {
        "sku": "KS-GM-G99",
        "quantity": 1,
        "unit_price": 24900000,
        "line_total": 24900000
      }
    ],
    "summary": {
      "subtotal": 24900000,
      "discount_total": 500000,
      "shipping_fee": 0,
      "grand_total": 24400000,
      "currency": "VND"
    },
    "shipping_address": {
      "full_name": "Nguyen Van A",
      "phone": "0900000000",
      "province": "Ho Chi Minh",
      "district": "Binh Thanh",
      "ward": "Ward 1",
      "address_line": "123 Nguyen Huu Canh"
    }
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 14.2 Commerce Core: Commit Stock Reservation

Used by Order & Payment after order created.

```http id="k2a9ud"
POST /api/v1/internal/commerce/stock-reservations/commit
```

Request:

```json id="pwmrn5"
{
  "checkout_session_id": "checkout_001",
  "order_id": "ord_001"
}
```

Response:

```json id="yzs8jz"
{
  "success": true,
  "data": {
    "checkout_session_id": "checkout_001",
    "reservation_status": "COMMITTED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

## 14.3 Commerce Core: Release Stock Reservation

Used when payment/order is cancelled or checkout expires.

```http id="o1ebpf"
POST /api/v1/internal/commerce/stock-reservations/release
```

Request:

```json id="wiy1sw"
{
  "checkout_session_id": "checkout_001",
  "reason": "PAYMENT_TIMEOUT"
}
```

Response:

```json id="l36jgd"
{
  "success": true,
  "data": {
    "checkout_session_id": "checkout_001",
    "reservation_status": "RELEASED"
  },
  "meta": {
    "request_id": "req_123",
    "timestamp": "2026-06-20T10:00:00Z"
  }
}
```

---

# 15. Webhook Contract

## 15.1 Webhook Security Rules

Payment webhook must:

```txt id="x5pvaq"
- Verify provider signature.
- Store webhook log.
- Be idempotent.
- Return response quickly.
- Never trust amount/order status without validation.
- Match amount with internal payment transaction.
- Reject invalid signature.
```

## 15.2 Webhook Processing Rules

```txt id="fddrej"
1. Receive webhook.
2. Validate required fields.
3. Verify signature.
4. Find payment transaction.
5. Compare amount.
6. Check idempotency.
7. Update payment transaction.
8. Update order status.
9. Create order timeline.
10. Publish event.
11. Return success.
```

---

# 16. Status Enum

## 16.1 Order Status

```txt id="du07d8"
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

## 16.2 Payment Status

```txt id="xvlmbe"
UNPAID
PENDING
PAID
FAILED
CANCELLED
EXPIRED
REFUNDED
```

## 16.3 Payment Method

```txt id="j0katd"
VNPAY
MOMO
COD
BANK_TRANSFER
DEPOSIT
```

## 16.4 Lead Status

```txt id="bmrmxi"
NEW
ASSIGNED
CONTACTED
QUALIFIED
CLOSED
CANCELLED
```

## 16.5 Booking Status

```txt id="ub033f"
PENDING_CONFIRMATION
CONFIRMED
COMPLETED
CANCELLED
NO_SHOW
```

## 16.6 Integration Job Status

```txt id="z444i6"
QUEUED
PROCESSING
SUCCESS
FAILED
RETRYING
DEAD_LETTER
RESOLVED
```

---

# 17. API Security Requirements

## 17.1 Public API

```txt id="esmktu"
- HTTPS only.
- Strict CORS.
- Rate limit.
- Input validation.
- Request body size limit.
- Bot protection for lead/booking/OTP.
```

## 17.2 Customer API

```txt id="qk4vp6"
- Access token required for account APIs.
- Guest cart can use session id.
- Refresh token stored in HttpOnly Secure SameSite cookie.
```

## 17.3 Admin API

```txt id="l8sgg8"
- Admin authentication required.
- RBAC required.
- Audit log required for important actions.
- 2FA optional but recommended.
```

## 17.4 Internal API

```txt id="wirzbp"
- Not exposed to public internet.
- Require internal token or mTLS.
- Allow only private network/security group.
- Log all internal write operations.
```

---

# 18. OpenAPI Requirement

Each service should publish OpenAPI spec:

```txt id="xkdden"
Catalog & CMS        → /api/docs or /openapi.json
Commerce Core        → /swagger-ui.html or /v3/api-docs
Order & Payment      → /swagger-ui.html or /v3/api-docs
Integration Service  → /openapi.json
Notification Service → /openapi.json
Search Service       → /openapi.json
```

OpenAPI spec must include:

```txt id="vw6kbu"
- Endpoint path
- Method
- Request schema
- Response schema
- Error schema
- Auth requirement
- Permission requirement for admin APIs
```

---

# 19. Summary

API contract của Phase 1 tập trung vào các flow chính:

```txt id="o7fao7"
Catalog/content
→ Search/filter
→ Product price/availability
→ Cart
→ Checkout preparation
→ Create order
→ Payment
→ Webhook
→ Notification
→ Tracking
→ D365 sync
```

Nguyên tắc quan trọng nhất:

```txt id="njji0j"
- Frontend không tự tính giá cuối cùng.
- Commerce Core là nơi validate cart, promotion, coupon và stock.
- Order & Payment là nơi tạo order và xử lý payment consistency.
- Integration Service xử lý D365 qua async job.
- Notification failure không làm fail order.
- Search index không phải source of truth.
- Internal API không được expose public.
- Payment webhook phải verify signature và idempotent.
```
