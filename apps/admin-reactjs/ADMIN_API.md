# Commerce Core Service — Admin API

> Tài liệu dành cho frontend admin, phản ánh implementation hiện tại trong `commerce-core-service`.
> Cập nhật theo source code ngày 2026-06-28. Tổng cộng: **4 API xác thực admin + 109 API admin**.

## Mục lục

- [1. Quy ước chung](#1-quy-ước-chung)
- [2. Xác thực admin](#2-xác-thực-admin)
- [3. Product Commercial](#3-product-commercial)
- [4. SKU](#4-sku)
- [5. Inventory](#5-inventory)
- [6. Customer và Address](#6-customer-và-address)
- [7. Cart](#7-cart)
- [8. Checkout Session](#8-checkout-session)
- [9. Booking](#9-booking)
- [10. Lead](#10-lead)
- [11. Promotion, Coupon và Usage](#11-promotion-coupon-và-usage)
- [12. RBAC](#12-rbac)
- [13. Audit Log](#13-audit-log)
- [14. Request schemas](#14-request-schemas)
- [15. Response schemas](#15-response-schemas)
- [16. Enum và chuyển trạng thái](#16-enum-và-chuyển-trạng-thái)
- [17. Error codes](#17-error-codes)
- [18. Ví dụ tích hợp](#18-ví-dụ-tích-hợp)

## 1. Quy ước chung

### 1.1 Base URL và headers

Local mặc định:

```text
http://localhost:8081
```

Mọi API admin, ngoại trừ login và refresh, nên gửi:

```http
Authorization: Bearer <accessToken>
Content-Type: application/json
Accept: application/json
```

- Body và response JSON dùng **camelCase**.
- Query phân trang dùng `page` và `page_size` (snake_case riêng cho `page_size`).
- `UUID` là chuỗi UUID chuẩn. `OffsetDateTime` là chuỗi ISO-8601 có offset, ví dụ `2026-06-28T10:30:00+07:00`.
- Trường tiền là JSON number theo `BigDecimal`, đơn vị theo `currency`; implementation hiện chỉ có `VND`.
- Các trường không được đánh dấu bắt buộc có thể gửi `null` hoặc bỏ khỏi JSON. Với request update, cần xem kỹ schema: một số API vẫn bắt buộc gửi lại các trường chính.

### 1.2 Xác thực và phân quyền

- Mọi URL `/api/v1/admin/**` yêu cầu access token hợp lệ của admin.
- `401 UNAUTHORIZED`: không có token, token sai/hết hạn, sai subject, hoặc tài khoản không còn hoạt động. Frontend nên thử refresh một lần; nếu thất bại thì xóa session và về trang login.
- `403 ACCESS_DENIED`: token hợp lệ nhưng thiếu permission. Không refresh token liên tục; ẩn/khóa thao tác hoặc hiển thị thông báo không đủ quyền.
- Cột **Quyền** trong các bảng dưới đây là authority backend kiểm tra bằng `@PreAuthorize`.
- **Đã đăng nhập** nghĩa là controller hiện không khai báo permission chi tiết; backend chỉ yêu cầu admin đã xác thực. Đây là mô tả hiện trạng, không phải permission mới.

### 1.3 Success response

Mọi API trả dữ liệu (status `200` hoặc `201`) dùng envelope:

```json
{
  "success": true,
  "data": {},
  "meta": {
    "timestamp": "2026-06-28T10:30:00+07:00"
  }
}
```

API danh sách phân trang đặt `PageResponse<T>` bên trong `data`:

```json
{
  "success": true,
  "data": {
    "items": [],
    "page": 1,
    "pageSize": 20,
    "totalItems": 0,
    "totalPages": 0
  },
  "meta": {
    "timestamp": "2026-06-28T10:30:00+07:00"
  }
}
```

Quy tắc phân trang:

- `page`: mặc định `1`, nhỏ nhất `1`; response cũng đếm từ `1`.
- `page_size`: nhỏ nhất `1`, mặc định `20`; giá trị lớn hơn `100` được backend giới hạn thành `100`.
- API hiện không nhận sort từ frontend; thứ tự do service/repository quy định.

### 1.4 Error response

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Invalid request data",
    "details": [
      { "field": "email", "message": "Email must be valid" }
    ]
  },
  "meta": {
    "timestamp": "2026-06-28T10:30:00+07:00"
  }
}
```

| HTTP status | Khi nào |
|---|---|
| `400` | Body/query không hợp lệ; `code = VALIDATION_ERROR` |
| `401` | Chưa xác thực, token/credential/refresh token không hợp lệ |
| `403` | Thiếu permission; `code = ACCESS_DENIED` |
| `404` | Không tìm thấy resource hoặc endpoint |
| `409` | Business rule, trùng dữ liệu, trạng thái không hợp lệ |
| `500` | Lỗi không được xử lý; `code = INTERNAL_SERVER_ERROR` |

### 1.5 Ký hiệu trong bảng API

- `Query: —` hoặc `Body: —`: không có query/body.
- `Page<T>`: `ApiResponse<PageResponse<T>>`; `List<T>`: `ApiResponse<List<T>>`; các kiểu còn lại nằm trong `ApiResponse<T>`.
- `204`: response không có body, không cố parse JSON.
- Ngoài lỗi domain ghi trong bảng, mọi API có thể trả `VALIDATION_ERROR`, `UNAUTHORIZED`, `ACCESS_DENIED`, `ENDPOINT_NOT_FOUND`, `INTERNAL_SERVER_ERROR` theo tình huống.

## 2. Xác thực admin

Prefix: `/api/v1/auth/admin`. Các URL auth được security config cho phép truy cập, nhưng `/me` vẫn cần Bearer token để có current user.

| Method | Path | Status | Auth | Body | Response | Lỗi chính |
|---|---|---:|---|---|---|---|
| `POST` | `/login` | `200` | Public | `AdminLoginRequest` | `AuthTokenResponse` | `INVALID_CREDENTIALS`, `UNAUTHORIZED` |
| `POST` | `/refresh` | `200` | Public | `RefreshTokenRequest` | `AuthTokenResponse` | `INVALID_REFRESH_TOKEN`, `UNAUTHORIZED` |
| `POST` | `/logout` | `204` | Refresh token trong body | `LogoutRequest` | Không body | `INVALID_REFRESH_TOKEN` |
| `GET` | `/me` | `200` | Bearer admin | — | `CurrentUserResponse` | `UNAUTHORIZED` |

Access token sống mặc định 15 phút; refresh token sống mặc định 30 ngày. `tokenType` hiện là `Bearer`; dùng `expiresInSeconds` để lên lịch refresh. Refresh token là token dành riêng cho admin và bị rotate khi refresh; frontend phải lưu cặp token mới trả về.

## 3. Product Commercial

Prefix: `/api/v1/admin/commerce/products-commercial`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `PRODUCT_COMMERCIAL_CREATE` | Body: `CreateProductCommercialRequest` | `ProductCommercialResponse` | Tạo product master. `PRODUCT_CODE_ALREADY_EXISTS`, `VALIDATION_ERROR` |
| `GET` | `/` | `200` | `PRODUCT_COMMERCIAL_READ` | Query: `keyword?: string`, `brand?: string`, `categoryId?: UUID`, `status?: ProductCommercialStatus`, pagination | `Page<ProductListResponse>` | Tìm kiếm sản phẩm |
| `GET` | `/{id}` | `200` | `PRODUCT_COMMERCIAL_READ` | Path: `id: UUID` | `ProductDetailResponse` | Chi tiết kèm SKU/giá. `PRODUCT_NOT_FOUND` |
| `GET` | `/code/{productCode}` | `200` | `PRODUCT_COMMERCIAL_READ` | Path: `productCode: string` | `ProductCommercialResponse` | Lấy theo mã. `PRODUCT_NOT_FOUND` |
| `PATCH` | `/{id}` | `200` | `PRODUCT_COMMERCIAL_UPDATE` | Body: `UpdateProductCommercialRequest` | `ProductCommercialResponse` | Chỉ sửa brand/category; không sửa `productCode`. `PRODUCT_NOT_FOUND` |
| `PATCH` | `/{id}/activate` | `200` | `PRODUCT_COMMERCIAL_UPDATE` | — | `ProductCommercialResponse` | Chuyển sang `ACTIVE`. `PRODUCT_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `PATCH` | `/{id}/deactivate` | `200` | `PRODUCT_COMMERCIAL_UPDATE` | — | `ProductCommercialResponse` | Chuyển sang `INACTIVE`. `PRODUCT_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `DELETE` | `/{id}` | `204` | `PRODUCT_COMMERCIAL_DELETE` | — | Không body | Soft delete sang `DELETED`. `PRODUCT_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |

## 4. SKU

Prefix: `/api/v1/admin/commerce/skus`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `SKU_CREATE` | Body: `CreateSkuRequest` | `SkuResponse` | Tạo SKU và giá hiện tại. `PRODUCT_NOT_FOUND`, `SKU_CODE_ALREADY_EXISTS` |
| `GET` | `/{id}` | `200` | `SKU_READ` | Path: `id: UUID` | `SkuResponse` | `SKU_NOT_FOUND` |
| `GET` | `/code/{skuCode}` | `200` | `SKU_READ` | Path: `skuCode: string` | `SkuResponse` | `SKU_NOT_FOUND` |
| `GET` | `/product/{productId}` | `200` | `SKU_READ` | Path: `productId: UUID` | `List<SkuResponse>` | Danh sách SKU của product |
| `GET` | `/` | `200` | `SKU_READ` | Query: `productId?: UUID`, `keyword?: string`, `status?: SkuStatus`, pagination | `Page<SkuResponse>` | Tìm kiếm SKU |
| `PATCH` | `/{id}` | `200` | Một trong `SKU_UPDATE`, `PRICE_UPDATE` | Body: `UpdateSkuRequest` | `SkuResponse` | Cập nhật SKU/giá. `SKU_NOT_FOUND`, `PRICE_NOT_FOUND` |
| `PATCH` | `/{id}/status` | `200` | `SKU_UPDATE` | Body: `UpdateSkuStatusRequest` | `SkuResponse` | `SKU_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `DELETE` | `/{id}` | `204` | `SKU_DELETE` | — | Không body | Soft delete sang `DELETED`. `SKU_NOT_FOUND` |

`currentPrice` là giá backend tính tại thời điểm đọc: dùng `salePrice` khi giá sale đang có hiệu lực, nếu không dùng `basePrice`. Frontend không tự suy luận lại từ ngày hiệu lực.

## 5. Inventory

### 5.1 Inventory Snapshot

Prefix: `/api/v1/admin/commerce/inventory-snapshots`. Tất cả 4 API hiện chỉ yêu cầu **Đã đăng nhập**.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | Đã đăng nhập | Body: `UpsertInventorySnapshotRequest` | `InventorySnapshotResponse` | Upsert snapshot theo SKU/kho. `SKU_NOT_FOUND`, `VALIDATION_ERROR` |
| `GET` | `/{id}` | `200` | Đã đăng nhập | Path: `id: UUID` | `InventorySnapshotResponse` | `INVENTORY_NOT_FOUND` |
| `GET` | `/sku/{skuId}` | `200` | Đã đăng nhập | Path: `skuId: UUID` | `List<InventorySnapshotResponse>` | Danh sách snapshot theo SKU |
| `GET` | `/` | `200` | Đã đăng nhập | Query: `warehouseCode?: string`, `source?: InventorySource`, pagination | `Page<InventorySnapshotResponse>` | Tìm kiếm snapshot |

### 5.2 Virtual Stock Rule

Prefix: `/api/v1/admin/commerce/virtual-stock-rules`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `VIRTUAL_STOCK_RULE_CREATE` | Body: `CreateVirtualStockRuleRequest` | `VirtualStockRuleResponse` | `SKU_NOT_FOUND`, `VALIDATION_ERROR` |
| `GET` | `/{id}` | `200` | `VIRTUAL_STOCK_RULE_READ` | Path: `id: UUID` | `VirtualStockRuleResponse` | `VIRTUAL_STOCK_RULE_NOT_FOUND` |
| `GET` | `/sku/{skuId}` | `200` | `VIRTUAL_STOCK_RULE_READ` | Path: `skuId: UUID` | `List<VirtualStockRuleResponse>` | Danh sách rule theo SKU |
| `GET` | `/` | `200` | `VIRTUAL_STOCK_RULE_READ` | Query: `skuId?: UUID`, `ruleName?: string`, `status?: VirtualStockRuleStatus`, pagination | `Page<VirtualStockRuleResponse>` | Tìm kiếm rule |
| `PATCH` | `/{id}` | `200` | `VIRTUAL_STOCK_RULE_UPDATE` | Body: `UpdateVirtualStockRuleRequest` | `VirtualStockRuleResponse` | `VIRTUAL_STOCK_RULE_NOT_FOUND`, `SKU_NOT_FOUND` |
| `PATCH` | `/{id}/status` | `200` | `VIRTUAL_STOCK_RULE_UPDATE` | Body: `UpdateVirtualStockRuleStatusRequest` | `VirtualStockRuleResponse` | `VIRTUAL_STOCK_RULE_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `DELETE` | `/{id}` | `204` | `VIRTUAL_STOCK_RULE_DELETE` | — | Không body | `VIRTUAL_STOCK_RULE_NOT_FOUND` |

## 6. Customer và Address

### 6.1 Customer

Prefix: `/api/v1/admin/commerce/customers`. Tất cả 8 API hiện chỉ yêu cầu **Đã đăng nhập**.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | Đã đăng nhập | Body: `CreateCustomerRequest` | `CustomerResponse` | `CUSTOMER_ALREADY_EXISTS`, `INVALID_CONTACT` |
| `GET` | `/{id}` | `200` | Đã đăng nhập | Path: `id: UUID` | `CustomerResponse` | `CUSTOMER_NOT_FOUND` |
| `GET` | `/phone/{phone}` | `200` | Đã đăng nhập | Path: `phone: string` (URL encode) | `CustomerResponse` | `CUSTOMER_NOT_FOUND`, `INVALID_CONTACT` |
| `GET` | `/email/{email}` | `200` | Đã đăng nhập | Path: `email: string` (URL encode) | `CustomerResponse` | `CUSTOMER_NOT_FOUND` |
| `GET` | `/` | `200` | Đã đăng nhập | Query: `keyword?: string`, `status?: CustomerStatus`, pagination | `Page<CustomerResponse>` | Tìm theo keyword/status |
| `PATCH` | `/{id}` | `200` | Đã đăng nhập | Body: `UpdateCustomerRequest` | `CustomerResponse` | `CUSTOMER_NOT_FOUND`, `CUSTOMER_ALREADY_EXISTS`, `INVALID_CONTACT` |
| `PATCH` | `/{id}/status` | `200` | Đã đăng nhập | Body: `UpdateCustomerStatusRequest` | `CustomerResponse` | `CUSTOMER_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `DELETE` | `/{id}` | `204` | Đã đăng nhập | — | Không body | Soft delete. `CUSTOMER_NOT_FOUND` |

Ít nhất một trong `phone` hoặc `email` phải hợp lệ theo business validation dù DTO không đánh dấu `@NotBlank`.

### 6.2 Customer Address

Prefix: `/api/v1/admin/commerce/customer-addresses`. Tất cả 7 API hiện chỉ yêu cầu **Đã đăng nhập**.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | Đã đăng nhập | Body: `CreateCustomerAddressRequest` | `CustomerAddressResponse` | `CUSTOMER_NOT_FOUND`, `INVALID_CONTACT` |
| `GET` | `/{id}` | `200` | Đã đăng nhập | Path: `id: UUID` | `CustomerAddressResponse` | `CUSTOMER_ADDRESS_NOT_FOUND` |
| `GET` | `/customer/{customerId}` | `200` | Đã đăng nhập | Path: `customerId: UUID` | `List<CustomerAddressResponse>` | Danh sách address của customer |
| `GET` | `/` | `200` | Đã đăng nhập | Query: `customerId?: UUID`, `receiverPhone?: string`, pagination | `Page<CustomerAddressResponse>` | Tìm kiếm address |
| `PATCH` | `/{id}` | `200` | Đã đăng nhập | Body: `UpdateCustomerAddressRequest` | `CustomerAddressResponse` | `CUSTOMER_ADDRESS_NOT_FOUND`, `CUSTOMER_NOT_FOUND` |
| `PATCH` | `/{id}/default` | `200` | Đã đăng nhập | — | `CustomerAddressResponse` | Đặt default và bỏ default của address khác. `CUSTOMER_ADDRESS_NOT_FOUND` |
| `DELETE` | `/{id}` | `204` | Đã đăng nhập | — | Không body | `CUSTOMER_ADDRESS_NOT_FOUND` |

## 7. Cart

Prefix: `/api/v1/admin/commerce/carts`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `GET` | `/{id}` | `200` | `CART_READ` | Path: `id: UUID` | `CartResponse` | `CART_NOT_FOUND` |
| `GET` | `/` | `200` | `CART_READ` | Query: `status?: CartStatus`, pagination | `Page<CartResponse>` | Tìm kiếm cart |
| `PATCH` | `/{id}/expire` | `200` | `CART_UPDATE` | — | `CartResponse` | Chuyển `ACTIVE -> EXPIRED`. `CART_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `PATCH` | `/{id}/checked-out` | `200` | `CART_UPDATE` | — | `CartResponse` | Chuyển `ACTIVE -> CHECKED_OUT`. `CART_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |

Các amount trong `CartResponse` đã được backend tính; frontend dùng `totalAmount` làm tổng cuối cùng.

## 8. Checkout Session

Prefix: `/api/v1/admin/commerce/checkout-sessions`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `CHECKOUT_SESSION_UPDATE` | Body: `CreateCheckoutSessionRequest` | `CheckoutSessionResponse` | Tạo trực tiếp. `CART_NOT_FOUND`, `ACTIVE_CHECKOUT_SESSION_EXISTS`, `INVALID_CART` |
| `POST` | `/prepare` | `201` | `CHECKOUT_SESSION_UPDATE` | Body: `PrepareCheckoutRequest` | `CheckoutSessionResponse` | Tạo idempotent. `IDEMPOTENCY_KEY_REUSED`, `ACTIVE_CHECKOUT_SESSION_EXISTS`, `INVALID_CART` |
| `GET` | `/{id}` | `200` | `CHECKOUT_SESSION_READ` | Path: `id: UUID` | `CheckoutSessionResponse` | `CHECKOUT_SESSION_NOT_FOUND` |
| `GET` | `/code/{sessionCode}` | `200` | `CHECKOUT_SESSION_READ` | Path: `sessionCode: string` | `CheckoutSessionResponse` | `CHECKOUT_SESSION_NOT_FOUND` |
| `GET` | `/` | `200` | `CHECKOUT_SESSION_READ` | Query: `cartId?: UUID`, `customerId?: UUID`, `status?: CheckoutSessionStatus`, pagination | `Page<CheckoutSessionResponse>` | Tìm kiếm session |
| `PATCH` | `/{id}/reserve` | `200` | `CHECKOUT_SESSION_UPDATE` | Body: `ReserveCheckoutSessionRequest` | `CheckoutSessionResponse` | Reserve stock đến `reservedUntil`. `CHECKOUT_SESSION_NOT_FOUND`, `INSUFFICIENT_STOCK`, `INVALID_STATUS_TRANSITION` |
| `PATCH` | `/{id}/complete` | `200` | `CHECKOUT_SESSION_UPDATE` | — | `CheckoutSessionResponse` | Chuyển sang `COMPLETED` |
| `PATCH` | `/{id}/cancel` | `200` | `CHECKOUT_SESSION_UPDATE` | — | `CheckoutSessionResponse` | Chuyển sang `CANCELLED` |
| `PATCH` | `/{id}/expire` | `200` | `CHECKOUT_SESSION_UPDATE` | — | `CheckoutSessionResponse` | Chuyển sang `EXPIRED` |

Với `/prepare`, cùng `idempotencyKey` và cùng payload có thể nhận lại kết quả cũ; tái sử dụng key với payload khác trả `IDEMPOTENCY_KEY_REUSED`.

## 9. Booking

Prefix: `/api/v1/admin/commerce/bookings`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `BOOKING_UPDATE` | Body: `CreateBookingRequest` | `BookingResponse` | Tạo booking. `INVALID_CONTACT`, `BOOKING_SLOT_UNAVAILABLE` |
| `GET` | `/{id}` | `200` | `BOOKING_READ` | Path: `id: UUID` | `BookingResponse` | `BOOKING_NOT_FOUND` |
| `GET` | `/` | `200` | `BOOKING_READ` | Query: `customerId?: UUID`, `status?: BookingStatus`, `phone?: string`, `email?: string`, `showroomCode?: string`, pagination | `Page<BookingResponse>` | Tìm kiếm booking |
| `PATCH` | `/{id}` | `200` | `BOOKING_UPDATE` | Body: `UpdateBookingRequest` | `BookingResponse` | Cập nhật toàn bộ thông tin chính. `BOOKING_NOT_FOUND`, `INVALID_CONTACT`, `BOOKING_SLOT_UNAVAILABLE` |
| `PATCH` | `/{id}/status` | `200` | `BOOKING_STATUS_UPDATE` | Body: `UpdateBookingStatusRequest` | `BookingResponse` | `BOOKING_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |

## 10. Lead

Prefix: `/api/v1/admin/commerce/leads`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `LEAD_UPDATE` | Body: `CreateLeadRequest` | `LeadResponse` | Tạo lead admin (không áp rate limit public). `INVALID_CONTACT` |
| `GET` | `/{id}` | `200` | `LEAD_READ` | Path: `id: UUID` | `LeadResponse` | `LEAD_NOT_FOUND` |
| `GET` | `/` | `200` | `LEAD_READ` | Query: `customerId?: UUID`, `status?: LeadStatus`, `phone?: string`, `email?: string`, `productCode?: string`, pagination | `Page<LeadResponse>` | Tìm kiếm lead |
| `PATCH` | `/{id}` | `200` | `LEAD_UPDATE` | Body: `UpdateLeadRequest` | `LeadResponse` | `LEAD_NOT_FOUND`, `INVALID_CONTACT` |
| `PATCH` | `/{id}/status` | `200` | `LEAD_STATUS_UPDATE` | Body: `UpdateLeadStatusRequest` | `LeadResponse` | `LEAD_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |

## 11. Promotion, Coupon và Usage

### 11.1 Promotion

Prefix: `/api/v1/admin/commerce/promotions`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `PROMOTION_CREATE` | Body: `CreatePromotionRequest` | `PromotionResponse` | `PROMOTION_ALREADY_EXISTS` |
| `GET` | `/{id}` | `200` | `PROMOTION_READ` | Path: `id: UUID` | `PromotionResponse` | `PROMOTION_NOT_FOUND` |
| `GET` | `/code/{promotionCode}` | `200` | `PROMOTION_READ` | Path: `promotionCode: string` | `PromotionResponse` | `PROMOTION_NOT_FOUND` |
| `GET` | `/` | `200` | `PROMOTION_READ` | Query: `keyword?: string`, `status?: PromotionStatus`, pagination | `Page<PromotionResponse>` | Tìm kiếm promotion |
| `PATCH` | `/{id}` | `200` | `PROMOTION_UPDATE` | Body: `UpdatePromotionRequest` | `PromotionResponse` | Không sửa `promotionCode`. `PROMOTION_NOT_FOUND` |
| `PATCH` | `/{id}/status` | `200` | `PROMOTION_UPDATE` | Body: `UpdatePromotionStatusRequest` | `PromotionResponse` | `PROMOTION_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `DELETE` | `/{id}` | `204` | `PROMOTION_DELETE` | — | Không body | `PROMOTION_NOT_FOUND` |

### 11.2 Coupon

Prefix: `/api/v1/admin/commerce/coupons`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `COUPON_CREATE` | Body: `CreateCouponRequest` | `CouponResponse` | `PROMOTION_NOT_FOUND`, `COUPON_ALREADY_EXISTS` |
| `GET` | `/{id}` | `200` | `COUPON_READ` | Path: `id: UUID` | `CouponResponse` | `COUPON_NOT_FOUND` |
| `GET` | `/code/{couponCode}` | `200` | `COUPON_READ` | Path: `couponCode: string` | `CouponResponse` | `COUPON_NOT_FOUND` |
| `GET` | `/promotion/{promotionId}` | `200` | `COUPON_READ` | Path: `promotionId: UUID` | `List<CouponResponse>` | Danh sách coupon theo promotion |
| `GET` | `/` | `200` | `COUPON_READ` | Query: `promotionId?: UUID`, `status?: CouponStatus`, pagination | `Page<CouponResponse>` | Tìm kiếm coupon |
| `PATCH` | `/{id}` | `200` | `COUPON_UPDATE` | Body: `UpdateCouponRequest` | `CouponResponse` | Không sửa `couponCode`. `COUPON_NOT_FOUND`, `PROMOTION_NOT_FOUND` |
| `PATCH` | `/{id}/status` | `200` | `COUPON_UPDATE` | Body: `UpdateCouponStatusRequest` | `CouponResponse` | `COUPON_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `PATCH` | `/{id}/used-count` | `200` | `COUPON_UPDATE` | — | `CouponResponse` | Tăng `usedCount` thêm 1. `COUPON_NOT_FOUND`, `INVALID_COUPON` |
| `DELETE` | `/{id}` | `204` | `COUPON_DELETE` | — | Không body | `COUPON_NOT_FOUND` |

### 11.3 Coupon Usage

Prefix: `/api/v1/admin/commerce/coupon-usages`. Tất cả 4 API hiện chỉ yêu cầu **Đã đăng nhập**.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | Đã đăng nhập | Body: `RecordCouponUsageRequest` | `CouponUsageResponse` | Ghi nhận lượt dùng. `COUPON_NOT_FOUND`, `INVALID_COUPON` |
| `GET` | `/{id}` | `200` | Đã đăng nhập | Path: `id: UUID` | `CouponUsageResponse` | `COUPON_USAGE_NOT_FOUND` |
| `GET` | `/coupon/{couponId}` | `200` | Đã đăng nhập | Path: `couponId: UUID` | `List<CouponUsageResponse>` | Danh sách usage theo coupon |
| `GET` | `/` | `200` | Đã đăng nhập | Query: `couponId?: UUID`, `customerId?: UUID`, `cartId?: UUID`, `checkoutSessionId?: UUID`, pagination | `Page<CouponUsageResponse>` | Tìm kiếm usage |

### 11.4 Promotion Target

Prefix: `/api/v1/admin/commerce/promotion-targets`. Tất cả 5 API hiện chỉ yêu cầu **Đã đăng nhập**.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | Đã đăng nhập | Body: `CreatePromotionTargetRequest` | `PromotionTargetResponse` | `PROMOTION_NOT_FOUND`, `PROMOTION_TARGET_ALREADY_EXISTS` |
| `GET` | `/{id}` | `200` | Đã đăng nhập | Path: `id: UUID` | `PromotionTargetResponse` | `PROMOTION_TARGET_NOT_FOUND` |
| `GET` | `/promotion/{promotionId}` | `200` | Đã đăng nhập | Path: `promotionId: UUID` | `List<PromotionTargetResponse>` | Target của promotion |
| `GET` | `/target` | `200` | Đã đăng nhập | Query: `targetScope: PromotionTargetScope` (bắt buộc), `targetId?: UUID` | `List<PromotionTargetResponse>` | Tìm promotion theo scope và target ID |
| `GET` | `/` | `200` | Đã đăng nhập | Query: `promotionId?: UUID`, pagination | `Page<PromotionTargetResponse>` | Tìm kiếm target |

## 12. RBAC

### 12.1 Admin User

Prefix: `/api/v1/admin/commerce/admin-users`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `ADMIN_USER_CREATE` | Body: `CreateAdminUserRequest` | `AdminUserResponse` | `ADMIN_USER_ALREADY_EXISTS`, `ROLE_NOT_FOUND` |
| `GET` | `/{id}` | `200` | `ADMIN_USER_READ` | Path: `id: UUID` | `AdminUserResponse` | `ADMIN_USER_NOT_FOUND` |
| `GET` | `/` | `200` | `ADMIN_USER_READ` | Query: `keyword?: string`, `status?: AdminUserStatus`, pagination | `Page<AdminUserResponse>` | Tìm kiếm admin |
| `PATCH` | `/{id}/status` | `200` | `ADMIN_USER_UPDATE` | Body: `UpdateAdminUserStatusRequest` | `AdminUserResponse` | `ADMIN_USER_NOT_FOUND`, `INVALID_STATUS_TRANSITION` |
| `PATCH` | `/{id}/roles/{roleId}` | `200` | `ADMIN_USER_UPDATE` | Path: `id`, `roleId: UUID` | `AdminUserResponse` | Gán role. `ADMIN_USER_NOT_FOUND`, `ROLE_NOT_FOUND` |
| `DELETE` | `/{id}/roles/{roleId}` | `200` | `ADMIN_USER_UPDATE` | Path: `id`, `roleId: UUID` | `AdminUserResponse` | Gỡ role. `ADMIN_USER_NOT_FOUND`, `ROLE_NOT_FOUND` |
| `DELETE` | `/{id}` | `204` | `ADMIN_USER_DELETE` | Path: `id: UUID` | Không body | Soft delete. `ADMIN_USER_NOT_FOUND` |

### 12.2 Role

Prefix: `/api/v1/admin/commerce/roles`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `ROLE_CREATE` | Body: `CreateRoleRequest` | `RoleResponse` | `ROLE_ALREADY_EXISTS`, `PERMISSION_NOT_FOUND` |
| `GET` | `/{id}` | `200` | `ROLE_READ` | Path: `id: UUID` | `RoleResponse` | `ROLE_NOT_FOUND` |
| `GET` | `/` | `200` | `ROLE_READ` | Query: `keyword?: string`, pagination | `Page<RoleResponse>` | Tìm kiếm role |
| `POST` | `/{id}/permissions/{permissionId}` | `200` | `ROLE_UPDATE` | Path: `id`, `permissionId: UUID` | `RoleResponse` | Gán permission. `ROLE_NOT_FOUND`, `PERMISSION_NOT_FOUND` |
| `DELETE` | `/{id}/permissions/{permissionId}` | `200` | `ROLE_UPDATE` | Path: `id`, `permissionId: UUID` | `RoleResponse` | Gỡ permission |
| `DELETE` | `/{id}` | `204` | `ROLE_DELETE` | Path: `id: UUID` | Không body | `ROLE_NOT_FOUND` |

### 12.3 Permission

Prefix: `/api/v1/admin/commerce/permissions`.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `POST` | `/` | `201` | `PERMISSION_CREATE` | Body: `CreatePermissionRequest` | `PermissionResponse` | `PERMISSION_ALREADY_EXISTS` |
| `GET` | `/{id}` | `200` | `PERMISSION_READ` | Path: `id: UUID` | `PermissionResponse` | `PERMISSION_NOT_FOUND` |
| `GET` | `/` | `200` | `PERMISSION_READ` | Query: `keyword?: string`, pagination | `Page<PermissionResponse>` | Tìm kiếm permission |
| `DELETE` | `/{id}` | `204` | `PERMISSION_DELETE` | Path: `id: UUID` | Không body | `PERMISSION_NOT_FOUND` |

## 13. Audit Log

Prefix: `/api/v1/admin/commerce/audit-logs`. Audit log chỉ đọc qua admin API.

| Method | Path | Status | Quyền | Query / Body | Response | Mục đích và lỗi domain |
|---|---|---:|---|---|---|---|
| `GET` | `/{id}` | `200` | `AUDIT_LOG_READ` | Path: `id: UUID` | `AuditLogResponse` | `AUDIT_LOG_NOT_FOUND` |
| `GET` | `/` | `200` | `AUDIT_LOG_READ` | Query: `actorId?: UUID`, `actorType?: AuditActorType`, `action?: string`, `resourceType?: string`, `resourceId?: UUID`, pagination | `Page<AuditLogResponse>` | Tìm kiếm audit log |

`beforeData` và `afterData` là JSON object động (`Map<string, unknown>`); frontend không nên ép thành một schema cố định.

## 14. Request schemas

Quy ước: `*` là bắt buộc; `?` là tùy chọn/nullable. `positive` là `> 0`; `non-negative` là `>= 0`. Validation business có thể chặt hơn annotation DTO.

### 14.1 Auth

| Schema | Fields |
|---|---|
| `AdminLoginRequest` | `email*: string` (email hợp lệ), `password*: string` |
| `RefreshTokenRequest` | `refreshToken*: string` |
| `LogoutRequest` | `refreshToken*: string` |

### 14.2 Product và SKU

| Schema | Fields |
|---|---|
| `CreateProductCommercialRequest` | `productCode*: string` (1..100), `brand?: string` (tối đa 100), `categoryId?: UUID` |
| `UpdateProductCommercialRequest` | `brand?: string` (tối đa 100), `categoryId?: UUID` |
| `CreateSkuRequest` | `productId*: UUID`, `skuCode*: string` (tối đa 100), `barcode?: string`, `name*: string`, `color?: string`, `size?: string`, `sellable?: boolean`, `currency?: CurrencyCode`, `basePrice*: decimal` (positive), `salePrice?: decimal` (non-negative), `effectiveFrom?: OffsetDateTime`, `effectiveTo?: OffsetDateTime`, `source?: PriceSource` |
| `UpdateSkuRequest` | `barcode?: string`, `name*: string`, `color?: string`, `size?: string`, `sellable?: boolean`, `currency?: CurrencyCode`, `basePrice?: decimal` (positive), `salePrice?: decimal` (non-negative), `effectiveFrom?: OffsetDateTime`, `effectiveTo?: OffsetDateTime`, `source?: PriceSource` |
| `UpdateSkuStatusRequest` | `status*: SkuStatus` |

### 14.3 Inventory

| Schema | Fields |
|---|---|
| `UpsertInventorySnapshotRequest` | `skuId*: UUID`, `warehouseCode?: string`, `d365Stock?: integer` (non-negative), `reservedStock?: integer` (non-negative), `safetyStock?: integer` (non-negative), `source?: InventorySource` |
| `CreateVirtualStockRuleRequest` | `skuId*: UUID`, `ruleName*: string`, `safetyStock?: integer` (non-negative), `campaignReservedStock?: integer` (non-negative), `maxSellableStock?: integer` (non-negative), `startsAt?: OffsetDateTime`, `endsAt?: OffsetDateTime` |
| `UpdateVirtualStockRuleRequest` | Giống create; `skuId` và `ruleName` vẫn bắt buộc |
| `UpdateVirtualStockRuleStatusRequest` | `status*: VirtualStockRuleStatus` |

### 14.4 Customer và Address

| Schema | Fields |
|---|---|
| `CreateCustomerRequest` | `phone?: string` (tối đa 30), `email?: string`, `fullName?: string`; business rule yêu cầu contact hợp lệ |
| `UpdateCustomerRequest` | `phone?: string` (tối đa 30), `email?: string`, `fullName?: string` |
| `UpdateCustomerStatusRequest` | `status*: CustomerStatus` |
| `CreateCustomerAddressRequest` | `customerId*: UUID`, `receiverName*: string`, `receiverPhone*: string` (tối đa 30), `province?: string`, `district?: string`, `ward?: string`, `addressLine*: string`, `defaultAddress?: boolean` |
| `UpdateCustomerAddressRequest` | Giống create; `customerId`, receiver và address line vẫn bắt buộc |

### 14.5 Checkout, Booking và Lead

| Schema | Fields |
|---|---|
| `CreateCheckoutSessionRequest` | `cartId*: UUID`, `customerId?: UUID`, `shippingFee?: decimal` (non-negative), `installFee?: decimal` (non-negative), `expiresAt?: OffsetDateTime` |
| `PrepareCheckoutRequest` | `idempotencyKey*: string` (tối đa 100), `cartId*: UUID`, `customerId?: UUID`, `shippingFee?: decimal` (non-negative), `installFee?: decimal` (non-negative), `expiresAt?: OffsetDateTime` |
| `ReserveCheckoutSessionRequest` | `reservedUntil*: OffsetDateTime` |
| `CreateBookingRequest` | `customerId?: UUID`, `fullName*: string`, `phone*: string` (tối đa 30), `email?: string`, `showroomCode?: string`, `preferredTime?: OffsetDateTime`, `note?: string`, `utmSource?: string`, `utmMedium?: string`, `utmCampaign?: string` |
| `UpdateBookingRequest` | Giống create; `fullName` và `phone` vẫn bắt buộc |
| `UpdateBookingStatusRequest` | `status*: BookingStatus` |
| `CreateLeadRequest` | `customerId?: UUID`, `fullName*: string`, `phone*: string` (tối đa 30), `email?: string`, `productCode?: string`, `message?: string`, `utmSource?: string`, `utmMedium?: string`, `utmCampaign?: string` |
| `UpdateLeadRequest` | Giống create; `fullName` và `phone` vẫn bắt buộc |
| `UpdateLeadStatusRequest` | `status*: LeadStatus` |

### 14.6 Promotion và Coupon

| Schema | Fields |
|---|---|
| `CreatePromotionRequest` | `promotionCode*: string`, `name*: string`, `description?: string`, `discountType*: DiscountType`, `discountValue*: decimal` (positive), `maxDiscountAmount?: decimal` (non-negative), `minOrderAmount?: decimal` (non-negative), `startsAt?: OffsetDateTime`, `endsAt?: OffsetDateTime` |
| `UpdatePromotionRequest` | `name*: string`, `description?: string`, `discountType*: DiscountType`, `discountValue*: decimal` (positive), `maxDiscountAmount?: decimal` (non-negative), `minOrderAmount?: decimal` (non-negative), `startsAt?: OffsetDateTime`, `endsAt?: OffsetDateTime` |
| `UpdatePromotionStatusRequest` | `status*: PromotionStatus` |
| `CreateCouponRequest` | `promotionId?: UUID`, `couponCode*: string`, `totalQuota?: integer` (non-negative), `perCustomerLimit?: integer` (non-negative), `startsAt?: OffsetDateTime`, `endsAt?: OffsetDateTime` |
| `UpdateCouponRequest` | `promotionId?: UUID`, `totalQuota?: integer` (non-negative), `perCustomerLimit?: integer` (non-negative), `startsAt?: OffsetDateTime`, `endsAt?: OffsetDateTime` |
| `UpdateCouponStatusRequest` | `status*: CouponStatus` |
| `RecordCouponUsageRequest` | `couponCode*: string`, `customerId?: UUID`, `cartId?: UUID`, `checkoutSessionId?: UUID`, `usedAmount?: decimal` (non-negative) |
| `CreatePromotionTargetRequest` | `promotionId*: UUID`, `targetScope*: PromotionTargetScope`, `targetId?: UUID` |

### 14.7 RBAC

| Schema | Fields |
|---|---|
| `CreateAdminUserRequest` | `email*: string` (email hợp lệ), `fullName*: string`, `password*: string`, `roleIds?: UUID[]` |
| `UpdateAdminUserStatusRequest` | `status*: AdminUserStatus` |
| `CreateRoleRequest` | `roleCode*: string` (tối đa 100), `name*: string`, `description?: string`, `permissionIds?: UUID[]` |
| `CreatePermissionRequest` | `permissionCode*: string` (tối đa 100), `name*: string`, `description?: string` |

## 15. Response schemas

Tất cả field bên dưới nằm trong `data` của `ApiResponse`. Field có thể là `null` nếu dữ liệu tương ứng không có.

### 15.1 Auth và RBAC

| Schema | Fields |
|---|---|
| `AuthTokenResponse` | `accessToken: string`, `refreshToken: string`, `tokenType: string`, `expiresInSeconds: integer`, `subjectType: ADMIN`, `subjectId: UUID`, `email: string`, `fullName: string`, `authorities: string[]` |
| `CurrentUserResponse` | `subjectType`, `subjectId`, `email`, `fullName`, `status: string`, `authorities: string[]` |
| `AdminUserResponse` | `id`, `email`, `fullName`, `status: AdminUserStatus`, `roles: RoleSummaryResponse[]`, `createdAt`, `updatedAt` |
| `RoleSummaryResponse` | `id`, `roleCode`, `name` |
| `RoleResponse` | `id`, `roleCode`, `name`, `description`, `permissions: PermissionSummaryResponse[]`, `createdAt`, `updatedAt` |
| `PermissionSummaryResponse` | `id`, `permissionCode`, `name` |
| `PermissionResponse` | `id`, `permissionCode`, `name`, `description`, `createdAt`, `updatedAt` |

### 15.2 Product, SKU và Inventory

| Schema | Fields |
|---|---|
| `ProductCommercialResponse` | `id`, `productCode`, `brand`, `categoryId`, `status`, `source`, `externalProductId`, `createdAt`, `updatedAt` |
| `ProductListResponse` | Các field của product + `currentPrice: PriceSummaryResponse` |
| `ProductDetailResponse` | Các field của product + `currentPrice: PriceSummaryResponse`, `skus: SkuWithPriceResponse[]` |
| `PriceSummaryResponse` | `currency`, `basePrice`, `salePrice`, `currentPrice`, `effectiveFrom`, `effectiveTo`, `source` |
| `SkuResponse` | `id`, `productId`, `skuCode`, `barcode`, `name`, `color`, `size`, `status`, `sellable`, `currency`, `basePrice`, `salePrice`, `currentPrice`, `effectiveFrom`, `effectiveTo`, `source`, `createdAt`, `updatedAt` |
| `SkuWithPriceResponse` | `id`, `productId`, `skuCode`, `barcode`, `name`, `color`, `size`, `status`, `sellable`, `price: PriceSummaryResponse`, `createdAt`, `updatedAt` |
| `InventorySnapshotResponse` | `id`, `skuId`, `warehouseCode`, `d365Stock`, `reservedStock`, `safetyStock`, `availableStock`, `source`, `syncedAt`, `createdAt`, `updatedAt` |
| `VirtualStockRuleResponse` | `id`, `skuId`, `ruleName`, `safetyStock`, `campaignReservedStock`, `maxSellableStock`, `startsAt`, `endsAt`, `status`, `createdAt`, `updatedAt` |

### 15.3 Customer, Cart và Checkout

| Schema | Fields |
|---|---|
| `CustomerResponse` | `id`, `phone`, `email`, `fullName`, `status`, `createdAt`, `updatedAt` |
| `CustomerAddressResponse` | `id`, `customerId`, `receiverName`, `receiverPhone`, `province`, `district`, `ward`, `addressLine`, `defaultAddress`, `createdAt`, `updatedAt` |
| `CartItemResponse` | `id`, `cartId`, `skuId`, `quantity`, `unitPrice`, `lineTotal`, `createdAt`, `updatedAt` |
| `CartResponse` | `id`, `customerId`, `guestToken`, `status`, `couponCode`, `subtotalAmount`, `itemDiscountAmount`, `cartDiscountAmount`, `totalDiscountAmount`, `totalAmount`, `expiresAt`, `items: CartItemResponse[]`, `createdAt`, `updatedAt` |
| `CheckoutSessionItemResponse` | `id`, `checkoutSessionId`, `skuId`, `quantity`, `unitPrice`, `lineTotal`, `createdAt`, `updatedAt` |
| `CheckoutSessionResponse` | `id`, `cartId`, `customerId`, `sessionCode`, `status`, `subtotalAmount`, `discountAmount`, `shippingFee`, `installFee`, `totalAmount`, `couponCode`, `reservedUntil`, `expiresAt`, `items: CheckoutSessionItemResponse[]`, `createdAt`, `updatedAt` |

### 15.4 Booking, Lead và Promotion

| Schema | Fields |
|---|---|
| `BookingResponse` | `id`, `customerId`, `fullName`, `phone`, `email`, `showroomCode`, `preferredTime`, `note`, `status`, `utmSource`, `utmMedium`, `utmCampaign`, `createdAt`, `updatedAt` |
| `LeadResponse` | `id`, `customerId`, `fullName`, `phone`, `email`, `productCode`, `message`, `status`, `assignedSalesCode`, `utmSource`, `utmMedium`, `utmCampaign`, `createdAt`, `updatedAt` |
| `PromotionResponse` | `id`, `promotionCode`, `name`, `description`, `discountType`, `discountValue`, `maxDiscountAmount`, `minOrderAmount`, `startsAt`, `endsAt`, `status`, `createdAt`, `updatedAt` |
| `CouponResponse` | `id`, `promotionId`, `couponCode`, `totalQuota`, `usedCount`, `perCustomerLimit`, `startsAt`, `endsAt`, `status`, `createdAt`, `updatedAt` |
| `CouponUsageResponse` | `id`, `couponId`, `customerId`, `cartId`, `checkoutSessionId`, `usedAmount`, `usedAt`, `createdAt`, `updatedAt` |
| `PromotionTargetResponse` | `id`, `promotionId`, `targetScope`, `targetId`, `createdAt`, `updatedAt` |
| `AuditLogResponse` | `id`, `actorId`, `actorEmail`, `actorType`, `action`, `resourceType`, `resourceId`, `beforeData: object`, `afterData: object`, `ipAddress`, `userAgent`, `createdAt`, `updatedAt` |

## 16. Enum và chuyển trạng thái

### 16.1 Enum values

| Enum | Values |
|---|---|
| `AuthenticatedSubjectType` | `ADMIN`, `CUSTOMER` |
| `ProductCommercialStatus` | `ACTIVE`, `INACTIVE`, `DELETED` |
| `ProductCommercialSource` | `MANUAL`, `D365` |
| `SkuStatus` | `ACTIVE`, `INACTIVE`, `DISCONTINUED`, `DELETED` |
| `CurrencyCode` | `VND` |
| `PriceSource` | `MANUAL`, `D365` |
| `InventorySource` | `D365`, `MANUAL`, `SYSTEM` |
| `VirtualStockRuleStatus` | `ACTIVE`, `INACTIVE`, `EXPIRED` |
| `CustomerStatus` | `ACTIVE`, `INACTIVE`, `BLOCKED` |
| `CartStatus` | `ACTIVE`, `CHECKED_OUT`, `EXPIRED` |
| `CheckoutSessionStatus` | `PREPARED`, `RESERVED`, `COMPLETED`, `EXPIRED`, `CANCELLED` |
| `BookingStatus` | `PENDING_CONFIRMATION`, `CONFIRMED`, `COMPLETED`, `CANCELLED`, `NO_SHOW` |
| `LeadStatus` | `NEW`, `ASSIGNED`, `CONTACTED`, `QUALIFIED`, `CLOSED`, `CANCELLED` |
| `DiscountType` | `PERCENTAGE`, `FIXED_AMOUNT` |
| `PromotionStatus` | `ACTIVE`, `INACTIVE`, `EXPIRED` |
| `CouponStatus` | `ACTIVE`, `INACTIVE`, `EXHAUSTED`, `EXPIRED` |
| `PromotionTargetScope` | `CART`, `SKU`, `PRODUCT`, `CATEGORY` |
| `AdminUserStatus` | `ACTIVE`, `INACTIVE`, `LOCKED` |
| `AuditActorType` | `ADMIN`, `CUSTOMER`, `SYSTEM` |

### 16.2 Chuyển trạng thái hợp lệ

Backend trả `409 INVALID_STATUS_TRANSITION` nếu chuyển ngoài bảng sau.

| Resource | Từ | Có thể chuyển đến |
|---|---|---|
| Product | `ACTIVE` | `INACTIVE`, `DELETED` |
| Product | `INACTIVE` | `ACTIVE`, `DELETED` |
| SKU | `ACTIVE` | `INACTIVE`, `DISCONTINUED`, `DELETED` |
| SKU | `INACTIVE` | `ACTIVE`, `DISCONTINUED`, `DELETED` |
| SKU | `DISCONTINUED` | `ACTIVE`, `INACTIVE`, `DELETED` |
| Virtual stock rule | `ACTIVE` | `INACTIVE`, `EXPIRED` |
| Virtual stock rule | `INACTIVE` | `ACTIVE`, `EXPIRED` |
| Customer | `ACTIVE` | `INACTIVE`, `BLOCKED` |
| Customer | `INACTIVE` | `ACTIVE`, `BLOCKED` |
| Customer | `BLOCKED` | `ACTIVE`, `INACTIVE` |
| Cart | `ACTIVE` | `CHECKED_OUT`, `EXPIRED` |
| Checkout | `PREPARED` | `RESERVED`, `COMPLETED`, `CANCELLED`, `EXPIRED` |
| Checkout | `RESERVED` | `COMPLETED`, `CANCELLED`, `EXPIRED` |
| Booking | `PENDING_CONFIRMATION` | `CONFIRMED`, `CANCELLED` |
| Booking | `CONFIRMED` | `COMPLETED`, `CANCELLED`, `NO_SHOW` |
| Lead | `NEW` | `ASSIGNED`, `CONTACTED`, `CLOSED`, `CANCELLED` |
| Lead | `ASSIGNED` | `CONTACTED`, `QUALIFIED`, `CLOSED`, `CANCELLED` |
| Lead | `CONTACTED` | `QUALIFIED`, `CLOSED`, `CANCELLED` |
| Lead | `QUALIFIED` | `CLOSED`, `CANCELLED` |
| Promotion | `ACTIVE` | `INACTIVE`, `EXPIRED` |
| Promotion | `INACTIVE` | `ACTIVE`, `EXPIRED` |
| Coupon | `ACTIVE` | `INACTIVE`, `EXPIRED`, `EXHAUSTED` |
| Coupon | `INACTIVE` | `ACTIVE`, `EXPIRED` |
| Coupon | `EXHAUSTED` | `ACTIVE`, `INACTIVE` |
| Admin user | `ACTIVE` | `INACTIVE`, `LOCKED` |
| Admin user | `INACTIVE` | `ACTIVE`, `LOCKED` |
| Admin user | `LOCKED` | `ACTIVE`, `INACTIVE` |

Các trạng thái terminal như `DELETED`, `EXPIRED`, `COMPLETED`, `CANCELLED`, `NO_SHOW`, `CLOSED` không có transition tiếp theo, trừ khi bảng nêu rõ.

## 17. Error codes

| Domain | Codes có thể gặp |
|---|---|
| Chung/auth | `VALIDATION_ERROR`, `INVALID_CREDENTIALS`, `INVALID_REFRESH_TOKEN`, `UNAUTHORIZED`, `ACCESS_DENIED`, `ENDPOINT_NOT_FOUND`, `INTERNAL_SERVER_ERROR`, `INVALID_STATUS_TRANSITION` |
| Product/SKU | `PRODUCT_NOT_FOUND`, `PRODUCT_CODE_ALREADY_EXISTS`, `SKU_NOT_FOUND`, `SKU_CODE_ALREADY_EXISTS`, `PRICE_NOT_FOUND` |
| Inventory | `INVENTORY_NOT_FOUND`, `VIRTUAL_STOCK_RULE_NOT_FOUND`, `INSUFFICIENT_STOCK` |
| Customer | `CUSTOMER_NOT_FOUND`, `CUSTOMER_ALREADY_EXISTS`, `CUSTOMER_ADDRESS_NOT_FOUND`, `INVALID_CONTACT` |
| Cart/checkout | `CART_NOT_FOUND`, `CART_ITEM_NOT_FOUND`, `CHECKOUT_SESSION_NOT_FOUND`, `CHECKOUT_SESSION_ALREADY_EXISTS`, `IDEMPOTENCY_KEY_REUSED`, `ACTIVE_CHECKOUT_SESSION_EXISTS`, `INVALID_CART`, `INVALID_COUPON`, `INSUFFICIENT_STOCK` |
| Booking/lead | `BOOKING_NOT_FOUND`, `BOOKING_SLOT_UNAVAILABLE`, `SHOWROOM_UNAVAILABLE`, `LEAD_NOT_FOUND`, `RATE_LIMIT_EXCEEDED` |
| Promotion | `PROMOTION_NOT_FOUND`, `PROMOTION_ALREADY_EXISTS`, `COUPON_NOT_FOUND`, `COUPON_ALREADY_EXISTS`, `COUPON_USAGE_NOT_FOUND`, `PROMOTION_TARGET_NOT_FOUND`, `PROMOTION_TARGET_ALREADY_EXISTS`, `INVALID_COUPON` |
| RBAC/audit | `ADMIN_USER_NOT_FOUND`, `ADMIN_USER_ALREADY_EXISTS`, `ROLE_NOT_FOUND`, `ROLE_ALREADY_EXISTS`, `PERMISSION_NOT_FOUND`, `PERMISSION_ALREADY_EXISTS`, `AUDIT_LOG_NOT_FOUND` |

Lưu ý: `BusinessException` hiện được map chung thành HTTP `409`; frontend nên ưu tiên `error.code` thay vì phân nhánh chỉ bằng status.

## 18. Ví dụ tích hợp

### 18.1 Login và lưu token mới

```bash
curl -sS -X POST 'http://localhost:8081/api/v1/auth/admin/login' \
  -H 'Content-Type: application/json' \
  -d '{
    "email": "admin@example.com",
    "password": "your-password"
  }'
```

```json
{
  "success": true,
  "data": {
    "accessToken": "eyJ...",
    "refreshToken": "eyJ...",
    "tokenType": "Bearer",
    "expiresInSeconds": 900,
    "subjectType": "ADMIN",
    "subjectId": "2c059573-9ba9-4b7d-a8cc-83e5a5ace881",
    "email": "admin@example.com",
    "fullName": "Admin",
    "authorities": ["PRODUCT_COMMERCIAL_READ", "SKU_READ"]
  },
  "meta": { "timestamp": "2026-06-28T10:30:00+07:00" }
}
```

Refresh và thay thế **cả hai token** đang lưu:

```bash
curl -sS -X POST 'http://localhost:8081/api/v1/auth/admin/refresh' \
  -H 'Content-Type: application/json' \
  -d '{"refreshToken":"<refresh-token>"}'
```

### 18.2 Danh sách phân trang

```bash
curl -sS 'http://localhost:8081/api/v1/admin/commerce/products-commercial?status=ACTIVE&page=1&page_size=20' \
  -H 'Authorization: Bearer <access-token>' \
  -H 'Accept: application/json'
```

Frontend lấy danh sách từ `response.data.items`, không phải trực tiếp từ `response.data`.

### 18.3 Tạo SKU

```bash
curl -sS -X POST 'http://localhost:8081/api/v1/admin/commerce/skus' \
  -H 'Authorization: Bearer <access-token>' \
  -H 'Content-Type: application/json' \
  -d '{
    "productId": "42e94e35-51f6-4837-a606-33c54fd54d6d",
    "skuCode": "CHAIR-BLACK-L",
    "name": "Massage Chair Black L",
    "color": "Black",
    "size": "L",
    "sellable": true,
    "currency": "VND",
    "basePrice": 45000000,
    "salePrice": 39900000,
    "source": "MANUAL"
  }'
```

### 18.4 Partial update product và full-field update SKU

Product update cho phép gửi field muốn đổi:

```json
{ "brand": "Fitness" }
```

SKU update là `PATCH` nhưng `name` vẫn bắt buộc theo DTO:

```json
{
  "name": "Massage Chair Black L - 2026",
  "sellable": true,
  "currency": "VND",
  "basePrice": 45000000,
  "salePrice": 38900000,
  "source": "MANUAL"
}
```

### 18.5 Đổi trạng thái

```bash
curl -sS -X PATCH 'http://localhost:8081/api/v1/admin/commerce/bookings/<booking-id>/status' \
  -H 'Authorization: Bearer <access-token>' \
  -H 'Content-Type: application/json' \
  -d '{"status":"CONFIRMED"}'
```

Nếu transition không hợp lệ:

```json
{
  "success": false,
  "error": {
    "code": "INVALID_STATUS_TRANSITION",
    "message": "Invalid status transition",
    "details": []
  },
  "meta": { "timestamp": "2026-06-28T10:30:00+07:00" }
}
```

### 18.6 Xóa resource trả 204

```bash
curl -i -X DELETE 'http://localhost:8081/api/v1/admin/commerce/skus/<sku-id>' \
  -H 'Authorization: Bearer <access-token>'
```

Khi nhận `204 No Content`, frontend kết thúc xử lý thành công mà không gọi `response.json()`.

### 18.7 TypeScript fetch helper tối thiểu

```ts
type ApiResponse<T> = {
  success: true;
  data: T;
  meta: { timestamp: string };
};

type ApiError = {
  success: false;
  error: {
    code: string;
    message: string;
    details: Array<{ field: string; message: string }>;
  };
  meta: { timestamp: string };
};

type PageResponse<T> = {
  items: T[];
  page: number;
  pageSize: number;
  totalItems: number;
  totalPages: number;
};

async function adminFetch<T>(path: string, init: RequestInit = {}): Promise<T | undefined> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers: {
      Accept: "application/json",
      Authorization: `Bearer ${accessToken}`,
      ...(init.body ? { "Content-Type": "application/json" } : {}),
      ...init.headers,
    },
  });

  if (response.status === 204) return undefined;
  const payload = (await response.json()) as ApiResponse<T> | ApiError;
  if (!response.ok || !payload.success) throw payload;
  return payload.data;
}
```
