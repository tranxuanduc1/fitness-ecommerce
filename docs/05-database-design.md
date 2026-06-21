Dưới đây là bản `docs/05-database-design.md`. Mình thiết kế theo nguyên tắc đã chốt: **mỗi service sở hữu dữ liệu riêng**, không ghi chéo database, Search chỉ là read model, Order lưu snapshot, còn D365 sync nằm ở Integration Service. 

# 05. Database Design — Fitness E-commerce Rebuild

## 1. Purpose

Tài liệu này mô tả thiết kế database cho hệ thống **Fitness E-commerce Rebuild**.

Mục tiêu:

```txt id="ad0b7x"
- Xác định database ownership theo từng service.
- Xác định các bảng chính của từng service.
- Xác định quan hệ dữ liệu quan trọng.
- Xác định index cần có.
- Xác định transaction boundary.
- Tránh service ghi trực tiếp database của service khác.
```

Các service chính:

```txt id="npzlse"
1. Catalog & CMS Service
2. Commerce Core Service
3. Order & Payment Service
4. Integration Service
5. Notification & Tracking Service
6. Search Indexer Service
```

---

## 2. Database Design Principles

### 2.1 Database Ownership

Mỗi service sở hữu database/schema riêng về mặt logic.

```txt id="x1o8qj"
Catalog & CMS DB
Commerce Core DB
Order & Payment DB
Integration DB
Notification & Tracking DB
Search Index / Meilisearch
```

Trong local/dev có thể dùng chung một PostgreSQL instance nhưng nên tách schema:

```txt id="p0dcux"
catalog_cms.*
commerce_core.*
order_payment.*
integration.*
notification_tracking.*
```

Trong production có thể chọn:

```txt id="s0qblq"
Option 1: One PostgreSQL cluster, multiple databases/schemas
Option 2: Separate database per service
Option 3: Managed database per critical service
```

Phase 1 có thể bắt đầu với:

```txt id="gmkxiq"
One PostgreSQL cluster + schema per service
```

Sau này nếu traffic lớn hoặc cần isolation mạnh hơn thì tách database riêng.

---

### 2.2 No Cross-service Database Write

Rule quan trọng:

```txt id="lm8hxt"
Service khác không được ghi trực tiếp vào database của service còn lại.
```

Ví dụ:

```txt id="v6glvz"
- Commerce Core không insert trực tiếp vào orders table.
- Order & Payment không update trực tiếp carts table.
- Integration Service không update trực tiếp payment_transactions table.
- Search Indexer không phải source of truth cho product/price/stock.
```

Service giao tiếp qua:

```txt id="iq3jvb"
- HTTP API
- RabbitMQ event
```

---

### 2.3 Source of Truth

Mỗi loại dữ liệu chỉ có một source of truth.

```txt id="wd1yk9"
Product content       → Catalog & CMS
SKU/price/stock       → Commerce Core
Cart/checkout session → Commerce Core
Order/payment         → Order & Payment
D365 sync job         → Integration Service
Notification log      → Notification & Tracking
Search document       → Meilisearch, but not source of truth
```

---

### 2.4 Snapshot Data

Một số service cần lưu snapshot để đảm bảo lịch sử không thay đổi.

Ví dụ Order & Payment lưu snapshot:

```txt id="rznb7k"
- product name tại thời điểm mua
- sku
- unit price
- discount
- customer name
- phone
- shipping address
```

Lý do:

```txt id="uhmclq"
Nếu sau này product đổi tên hoặc customer đổi địa chỉ, order cũ vẫn phải giữ dữ liệu tại thời điểm mua.
```

---

### 2.5 Auditability

Các thao tác admin quan trọng phải có audit log:

```txt id="wq6e6u"
- Sửa giá
- Sửa promotion
- Sửa coupon
- Sửa virtual stock
- Cập nhật order status thủ công
- Retry integration job
- Sửa role/permission
```

---

## 3. Common Database Conventions

### 3.1 ID Format

Có thể dùng UUID hoặc ULID.

Recommendation:

```txt id="d87ie4"
- UUID v7 hoặc ULID cho primary key.
- order_code dùng format business-readable.
```

Ví dụ:

```txt id="rrp1rf"
id: 018fdc2a-...
order_code: KS202606200001
```

---

### 3.2 Common Columns

Hầu hết bảng nên có:

```sql id="vugxdt"
id UUID PRIMARY KEY,
created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
```

Bảng cần soft delete:

```sql id="rln9eh"
deleted_at TIMESTAMPTZ NULL
```

Bảng cần audit actor:

```sql id="k3nwcy"
created_by UUID NULL,
updated_by UUID NULL
```

---

### 3.3 Money Type

Không nên dùng floating point cho tiền.

Dùng:

```sql id="quvwn0"
NUMERIC(18, 2)
```

Hoặc nếu chỉ dùng VND không có decimal:

```sql id="f9wzic"
BIGINT
```

Recommendation Phase 1:

```txt id="g4uwgy"
Dùng BIGINT cho amount VND để tránh lỗi decimal.
```

Ví dụ:

```sql id="j5r8eg"
sale_price BIGINT NOT NULL
```

---

### 3.4 Status Columns

Status nên dùng enum string hoặc varchar có constraint.

Ví dụ:

```sql id="v48mx6"
status VARCHAR(50) NOT NULL
```

Không nên dùng số kiểu:

```txt id="qfa0ib"
1 = PAID
2 = CANCELLED
```

Lý do:

```txt id="d1fawf"
Dễ đọc log, dễ debug, dễ query.
```

---

### 3.5 JSONB Usage

JSONB dùng cho dữ liệu flexible hoặc external payload.

Phù hợp:

```txt id="tv8931"
- payment webhook raw summary
- D365 payload
- notification variables
- tracking event data
- audit before/after
```

Không nên lạm dụng JSONB cho dữ liệu cần query thường xuyên.

---

# 4. Catalog & CMS Database

## 4.1 Ownership

Catalog & CMS sở hữu dữ liệu:

```txt id="ejjgbv"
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

Service này quản lý content, SEO, media và page builder.

Không sở hữu:

```txt id="qen8tz"
- price
- promotion
- coupon
- stock
- cart
- checkout
- order
- payment
```

---

## 4.2 pages

Lưu landing page, static page, campaign page.

```sql id="d8sm7y"
CREATE TABLE catalog_cms.pages (
    id UUID PRIMARY KEY,
    slug VARCHAR(255) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    page_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    published_at TIMESTAMPTZ NULL,
    created_by UUID NULL,
    updated_by UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ NULL
);
```

Status:

```txt id="sx5c9z"
DRAFT
PUBLISHED
ARCHIVED
```

Index:

```sql id="f1gxi7"
CREATE UNIQUE INDEX idx_pages_slug ON catalog_cms.pages(slug);
CREATE INDEX idx_pages_status ON catalog_cms.pages(status);
CREATE INDEX idx_pages_page_type ON catalog_cms.pages(page_type);
```

---

## 4.3 page_blocks

Lưu các block của page builder.

```sql id="vtswxl"
CREATE TABLE catalog_cms.page_blocks (
    id UUID PRIMARY KEY,
    page_id UUID NOT NULL REFERENCES catalog_cms.pages(id),
    block_type VARCHAR(100) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    data JSONB NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Ví dụ block type:

```txt id="vjxhdg"
hero_banner
product_carousel
category_grid
text_image
faq
html_section
```

Index:

```sql id="qh5qnf"
CREATE INDEX idx_page_blocks_page_id ON catalog_cms.page_blocks(page_id);
CREATE INDEX idx_page_blocks_type ON catalog_cms.page_blocks(block_type);
```

---

## 4.4 media

Lưu metadata file media.

```sql id="gwnivq"
CREATE TABLE catalog_cms.media (
    id UUID PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    storage_key VARCHAR(500) NOT NULL,
    public_url TEXT NOT NULL,
    alt_text VARCHAR(255) NULL,
    width INT NULL,
    height INT NULL,
    uploaded_by UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="y5jrko"
CREATE INDEX idx_media_mime_type ON catalog_cms.media(mime_type);
CREATE INDEX idx_media_created_at ON catalog_cms.media(created_at DESC);
```

---

## 4.5 banners

```sql id="gsm9o7"
CREATE TABLE catalog_cms.banners (
    id UUID PRIMARY KEY,
    position VARCHAR(100) NOT NULL,
    title VARCHAR(255) NOT NULL,
    image_media_id UUID NULL REFERENCES catalog_cms.media(id),
    image_url TEXT NULL,
    link_url TEXT NULL,
    start_at TIMESTAMPTZ NULL,
    end_at TIMESTAMPTZ NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="keo3xw"
CREATE INDEX idx_banners_position ON catalog_cms.banners(position);
CREATE INDEX idx_banners_active_time ON catalog_cms.banners(is_active, start_at, end_at);
```

---

## 4.6 menus

```sql id="xg7dwj"
CREATE TABLE catalog_cms.menus (
    id UUID PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    items JSONB NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Ví dụ:

```txt id="n319pl"
code = main
code = footer
```

---

## 4.7 product_content

Lưu content hiển thị cho sản phẩm.

```sql id="b4dgbz"
CREATE TABLE catalog_cms.product_content (
    id UUID PRIMARY KEY,
    product_id UUID NULL,
    sku VARCHAR(100) NULL,
    slug VARCHAR(255) NOT NULL UNIQUE,
    display_name VARCHAR(255) NOT NULL,
    short_description TEXT NULL,
    description TEXT NULL,
    specification JSONB NULL,
    faq JSONB NULL,
    media_gallery JSONB NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    published_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ NULL
);
```

Ghi chú:

```txt id="gf4b2d"
product_id/sku dùng để mapping với Commerce Core.
CMS không sở hữu price/stock.
```

Index:

```sql id="nv305b"
CREATE UNIQUE INDEX idx_product_content_slug ON catalog_cms.product_content(slug);
CREATE INDEX idx_product_content_sku ON catalog_cms.product_content(sku);
CREATE INDEX idx_product_content_status ON catalog_cms.product_content(status);
```

---

## 4.8 seo_metadata

```sql id="vzih7u"
CREATE TABLE catalog_cms.seo_metadata (
    id UUID PRIMARY KEY,
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    title VARCHAR(255) NULL,
    description TEXT NULL,
    canonical_url TEXT NULL,
    robots VARCHAR(100) NULL,
    og_title VARCHAR(255) NULL,
    og_description TEXT NULL,
    og_image_url TEXT NULL,
    schema_json JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Entity type:

```txt id="b12k6l"
PAGE
PRODUCT
CATEGORY
ARTICLE
LANDING
```

Index:

```sql id="qt53fl"
CREATE UNIQUE INDEX idx_seo_entity ON catalog_cms.seo_metadata(entity_type, entity_id);
```

---

## 4.9 seo_redirects

```sql id="qqcl9o"
CREATE TABLE catalog_cms.seo_redirects (
    id UUID PRIMARY KEY,
    old_url TEXT NOT NULL,
    new_url TEXT NOT NULL,
    status_code INT NOT NULL DEFAULT 301,
    is_active BOOLEAN NOT NULL DEFAULT true,
    hit_count BIGINT NOT NULL DEFAULT 0,
    last_hit_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="rs87e6"
CREATE UNIQUE INDEX idx_redirect_old_url ON catalog_cms.seo_redirects(old_url);
CREATE INDEX idx_redirect_active ON catalog_cms.seo_redirects(is_active);
```

---

## 4.10 articles

```sql id="p3prqr"
CREATE TABLE catalog_cms.articles (
    id UUID PRIMARY KEY,
    slug VARCHAR(255) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    excerpt TEXT NULL,
    content TEXT NULL,
    status VARCHAR(50) NOT NULL,
    published_at TIMESTAMPTZ NULL,
    author_id UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ NULL
);
```

---

# 5. Commerce Core Database

## 5.1 Ownership

Commerce Core sở hữu:

```txt id="zhmv4k"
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

Commerce Core là source of truth cho:

```txt id="dqgwsh"
- SKU commercial data
- Price
- Promotion
- Coupon
- Virtual stock
- Cart
- Checkout preparation
- Customer
- Lead
- Booking
```

---

## 5.2 customers

```sql id="shk1cx"
CREATE TABLE commerce_core.customers (
    id UUID PRIMARY KEY,
    phone VARCHAR(30) NOT NULL UNIQUE,
    email VARCHAR(255) NULL UNIQUE,
    full_name VARCHAR(255) NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    last_login_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ NULL
);
```

Index:

```sql id="d8aaxf"
CREATE UNIQUE INDEX idx_customers_phone ON commerce_core.customers(phone);
CREATE UNIQUE INDEX idx_customers_email ON commerce_core.customers(email) WHERE email IS NOT NULL;
```

---

## 5.3 customer_addresses

```sql id="iepowm"
CREATE TABLE commerce_core.customer_addresses (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES commerce_core.customers(id),
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    province VARCHAR(100) NOT NULL,
    district VARCHAR(100) NOT NULL,
    ward VARCHAR(100) NULL,
    address_line TEXT NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ NULL
);
```

Index:

```sql id="uq6okm"
CREATE INDEX idx_customer_addresses_customer_id ON commerce_core.customer_addresses(customer_id);
```

---

## 5.4 products_commercial

Lưu product commercial master.

```sql id="xkmb26"
CREATE TABLE commerce_core.products_commercial (
    id UUID PRIMARY KEY,
    product_code VARCHAR(100) NOT NULL UNIQUE,
    brand VARCHAR(100) NULL,
    category_id UUID NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    source VARCHAR(50) NOT NULL DEFAULT 'D365',
    external_product_id VARCHAR(100) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ NULL
);
```

Ghi chú:

```txt id="kydg68"
Tên hiển thị, mô tả, media, SEO không nằm ở bảng này.
```

Index:

```sql id="htzy1f"
CREATE UNIQUE INDEX idx_products_commercial_code ON commerce_core.products_commercial(product_code);
CREATE INDEX idx_products_commercial_category ON commerce_core.products_commercial(category_id);
CREATE INDEX idx_products_commercial_status ON commerce_core.products_commercial(status);
```

---

## 5.5 skus

```sql id="ikg149"
CREATE TABLE commerce_core.skus (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES commerce_core.products_commercial(id),
    sku VARCHAR(100) NOT NULL UNIQUE,
    external_sku_id VARCHAR(100) NULL,
    barcode VARCHAR(100) NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    attributes JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ NULL
);
```

Index:

```sql id="i19vyz"
CREATE UNIQUE INDEX idx_skus_sku ON commerce_core.skus(sku);
CREATE INDEX idx_skus_product_id ON commerce_core.skus(product_id);
CREATE INDEX idx_skus_status ON commerce_core.skus(status);
```

---

## 5.6 prices

Lưu giá base sync từ D365 hoặc giá master.

```sql id="x59k6f"
CREATE TABLE commerce_core.prices (
    id UUID PRIMARY KEY,
    sku_id UUID NOT NULL REFERENCES commerce_core.skus(id),
    base_price BIGINT NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    source VARCHAR(50) NOT NULL DEFAULT 'D365',
    effective_from TIMESTAMPTZ NULL,
    effective_to TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="c0d10z"
CREATE INDEX idx_prices_sku_id ON commerce_core.prices(sku_id);
CREATE INDEX idx_prices_effective ON commerce_core.prices(sku_id, effective_from, effective_to);
```

---

## 5.7 price_overrides

Lưu giá web override/campaign.

```sql id="onyd6e"
CREATE TABLE commerce_core.price_overrides (
    id UUID PRIMARY KEY,
    sku_id UUID NOT NULL REFERENCES commerce_core.skus(id),
    web_price BIGINT NULL,
    sale_price BIGINT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    valid_from TIMESTAMPTZ NOT NULL,
    valid_to TIMESTAMPTZ NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    reason TEXT NULL,
    created_by UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="yyklm1"
CREATE INDEX idx_price_overrides_sku_time ON commerce_core.price_overrides(sku_id, valid_from, valid_to);
CREATE INDEX idx_price_overrides_status ON commerce_core.price_overrides(status);
```

Rule:

```txt id="hpd0br"
Khi tạo/sửa price_override phải ghi audit log và publish price.updated event.
```

---

## 5.8 promotions

```sql id="oc0nq7"
CREATE TABLE commerce_core.promotions (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    promotion_type VARCHAR(50) NOT NULL,
    value BIGINT NOT NULL,
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NULL,
    conditions JSONB NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_by UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

promotion_type:

```txt id="z6kfn6"
PERCENTAGE
FIXED_AMOUNT
FREE_SHIPPING
BUNDLE
```

Index:

```sql id="fa2zhk"
CREATE INDEX idx_promotions_status_time ON commerce_core.promotions(status, start_at, end_at);
```

---

## 5.9 coupons

```sql id="w24m7d"
CREATE TABLE commerce_core.coupons (
    id UUID PRIMARY KEY,
    promotion_id UUID NULL REFERENCES commerce_core.promotions(id),
    code VARCHAR(100) NOT NULL UNIQUE,
    discount_type VARCHAR(50) NOT NULL,
    discount_value BIGINT NOT NULL,
    min_spend BIGINT NULL,
    usage_limit_total INT NULL,
    usage_limit_per_customer INT NULL,
    used_count INT NOT NULL DEFAULT 0,
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="mrd07y"
CREATE UNIQUE INDEX idx_coupons_code ON commerce_core.coupons(code);
CREATE INDEX idx_coupons_status_time ON commerce_core.coupons(status, start_at, end_at);
```

---

## 5.10 coupon_usages

```sql id="tzg1da"
CREATE TABLE commerce_core.coupon_usages (
    id UUID PRIMARY KEY,
    coupon_id UUID NOT NULL REFERENCES commerce_core.coupons(id),
    customer_id UUID NULL REFERENCES commerce_core.customers(id),
    phone VARCHAR(30) NULL,
    order_id UUID NULL,
    used_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="kh02wx"
CREATE INDEX idx_coupon_usages_coupon_id ON commerce_core.coupon_usages(coupon_id);
CREATE INDEX idx_coupon_usages_customer_id ON commerce_core.coupon_usages(customer_id);
CREATE INDEX idx_coupon_usages_phone ON commerce_core.coupon_usages(phone);
```

---

## 5.11 inventory_snapshots

Lưu tồn kho từ D365.

```sql id="sjpk4j"
CREATE TABLE commerce_core.inventory_snapshots (
    id UUID PRIMARY KEY,
    sku_id UUID NOT NULL REFERENCES commerce_core.skus(id),
    warehouse_code VARCHAR(100) NULL,
    total_stock INT NOT NULL DEFAULT 0,
    source VARCHAR(50) NOT NULL DEFAULT 'D365',
    synced_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="ozk8aj"
CREATE INDEX idx_inventory_snapshots_sku_time ON commerce_core.inventory_snapshots(sku_id, synced_at DESC);
CREATE INDEX idx_inventory_snapshots_warehouse ON commerce_core.inventory_snapshots(warehouse_code);
```

---

## 5.12 virtual_stock_rules

```sql id="hkpjvz"
CREATE TABLE commerce_core.virtual_stock_rules (
    id UUID PRIMARY KEY,
    sku_id UUID NOT NULL REFERENCES commerce_core.skus(id),
    safety_stock INT NOT NULL DEFAULT 0,
    campaign_reserved_stock INT NOT NULL DEFAULT 0,
    allow_backorder BOOLEAN NOT NULL DEFAULT false,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    updated_by UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="ktzga4"
CREATE UNIQUE INDEX idx_virtual_stock_rules_sku ON commerce_core.virtual_stock_rules(sku_id);
```

Available stock formula:

```txt id="pj7t11"
available_stock = d365_stock - safety_stock - campaign_reserved_stock - pending_reserved_stock
```

---

## 5.13 carts

```sql id="g5flz8"
CREATE TABLE commerce_core.carts (
    id UUID PRIMARY KEY,
    customer_id UUID NULL REFERENCES commerce_core.customers(id),
    session_id VARCHAR(255) NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NULL
);
```

Status:

```txt id="uvlwsn"
ACTIVE
CHECKED_OUT
EXPIRED
ABANDONED
```

Index:

```sql id="k8l6ov"
CREATE INDEX idx_carts_customer_id ON commerce_core.carts(customer_id);
CREATE INDEX idx_carts_session_id ON commerce_core.carts(session_id);
CREATE INDEX idx_carts_status ON commerce_core.carts(status);
```

---

## 5.14 cart_items

```sql id="iw9ga8"
CREATE TABLE commerce_core.cart_items (
    id UUID PRIMARY KEY,
    cart_id UUID NOT NULL REFERENCES commerce_core.carts(id),
    sku_id UUID NOT NULL REFERENCES commerce_core.skus(id),
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    line_total BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="p56ehd"
CREATE INDEX idx_cart_items_cart_id ON commerce_core.cart_items(cart_id);
CREATE UNIQUE INDEX idx_cart_items_cart_sku ON commerce_core.cart_items(cart_id, sku_id);
```

Rule:

```txt id="lx97vt"
unit_price trong cart chỉ là snapshot tạm thời, checkout vẫn phải validate lại giá.
```

---

## 5.15 checkout_sessions

```sql id="clp4zk"
CREATE TABLE commerce_core.checkout_sessions (
    id UUID PRIMARY KEY,
    cart_id UUID NOT NULL REFERENCES commerce_core.carts(id),
    customer_id UUID NULL REFERENCES commerce_core.customers(id),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    payment_method VARCHAR(50) NULL,
    shipping_address JSONB NOT NULL,
    coupon_code VARCHAR(100) NULL,
    subtotal BIGINT NOT NULL,
    discount_total BIGINT NOT NULL DEFAULT 0,
    shipping_fee BIGINT NOT NULL DEFAULT 0,
    grand_total BIGINT NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Status:

```txt id="ffqe3p"
ACTIVE
ORDER_CREATED
EXPIRED
CANCELLED
```

Index:

```sql id="ojvwta"
CREATE INDEX idx_checkout_sessions_cart_id ON commerce_core.checkout_sessions(cart_id);
CREATE INDEX idx_checkout_sessions_customer_id ON commerce_core.checkout_sessions(customer_id);
CREATE INDEX idx_checkout_sessions_status_expires ON commerce_core.checkout_sessions(status, expires_at);
```

---

## 5.16 checkout_session_items

Nên lưu snapshot item trong checkout session.

```sql id="sibq12"
CREATE TABLE commerce_core.checkout_session_items (
    id UUID PRIMARY KEY,
    checkout_session_id UUID NOT NULL REFERENCES commerce_core.checkout_sessions(id),
    sku_id UUID NOT NULL REFERENCES commerce_core.skus(id),
    sku VARCHAR(100) NOT NULL,
    product_name VARCHAR(255) NULL,
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    discount_amount BIGINT NOT NULL DEFAULT 0,
    line_total BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="qed5c4"
CREATE INDEX idx_checkout_session_items_session ON commerce_core.checkout_session_items(checkout_session_id);
```

---

## 5.17 stock_reservations

```sql id="sv8x9z"
CREATE TABLE commerce_core.stock_reservations (
    id UUID PRIMARY KEY,
    checkout_session_id UUID NOT NULL REFERENCES commerce_core.checkout_sessions(id),
    sku_id UUID NOT NULL REFERENCES commerce_core.skus(id),
    quantity INT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'RESERVED',
    reserved_until TIMESTAMPTZ NOT NULL,
    order_id UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Status:

```txt id="drneaf"
RESERVED
COMMITTED
RELEASED
EXPIRED
```

Index:

```sql id="gre2gt"
CREATE INDEX idx_stock_reservations_session ON commerce_core.stock_reservations(checkout_session_id);
CREATE INDEX idx_stock_reservations_sku_status ON commerce_core.stock_reservations(sku_id, status);
CREATE INDEX idx_stock_reservations_expiry ON commerce_core.stock_reservations(status, reserved_until);
```

---

## 5.18 leads

```sql id="h9ofzl"
CREATE TABLE commerce_core.leads (
    id UUID PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(255) NULL,
    product_sku VARCHAR(100) NULL,
    message TEXT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'NEW',
    utm JSONB NULL,
    assigned_to UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="cz7uxd"
CREATE INDEX idx_leads_phone ON commerce_core.leads(phone);
CREATE INDEX idx_leads_status ON commerce_core.leads(status);
CREATE INDEX idx_leads_created_at ON commerce_core.leads(created_at DESC);
```

---

## 5.19 bookings

```sql id="u6eamu"
CREATE TABLE commerce_core.bookings (
    id UUID PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    product_sku VARCHAR(100) NULL,
    showroom_id UUID NULL,
    booking_date DATE NOT NULL,
    booking_time TIME NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING_CONFIRMATION',
    note TEXT NULL,
    utm JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="ll5qif"
CREATE INDEX idx_bookings_phone ON commerce_core.bookings(phone);
CREATE INDEX idx_bookings_status ON commerce_core.bookings(status);
CREATE INDEX idx_bookings_date ON commerce_core.bookings(booking_date);
```

---

## 5.20 audit_logs

```sql id="znax2r"
CREATE TABLE commerce_core.audit_logs (
    id UUID PRIMARY KEY,
    actor_id UUID NULL,
    actor_email VARCHAR(255) NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id UUID NULL,
    before_data JSONB NULL,
    after_data JSONB NULL,
    ip_address VARCHAR(100) NULL,
    user_agent TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="kyfiu1"
CREATE INDEX idx_audit_logs_actor_id ON commerce_core.audit_logs(actor_id);
CREATE INDEX idx_audit_logs_entity ON commerce_core.audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_created_at ON commerce_core.audit_logs(created_at DESC);
```

---

# 6. Order & Payment Database

## 6.1 Ownership

Order & Payment sở hữu:

```txt id="s2wjw4"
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

Service này là source of truth cho:

```txt id="jxrh3s"
- Order
- Payment
- Payment webhook
- Order timeline
```

---

## 6.2 orders

```sql id="bqjprs"
CREATE TABLE order_payment.orders (
    id UUID PRIMARY KEY,
    order_code VARCHAR(50) NOT NULL UNIQUE,
    checkout_session_id UUID NOT NULL,
    customer_id UUID NULL,
    customer_name VARCHAR(255) NOT NULL,
    customer_phone VARCHAR(30) NOT NULL,
    customer_email VARCHAR(255) NULL,
    shipping_address JSONB NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING_PAYMENT',
    payment_status VARCHAR(50) NOT NULL DEFAULT 'UNPAID',
    subtotal BIGINT NOT NULL,
    discount_total BIGINT NOT NULL DEFAULT 0,
    shipping_fee BIGINT NOT NULL DEFAULT 0,
    grand_total BIGINT NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    customer_note TEXT NULL,
    d365_status VARCHAR(50) NULL,
    d365_sales_order_id VARCHAR(100) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    cancelled_at TIMESTAMPTZ NULL,
    completed_at TIMESTAMPTZ NULL
);
```

Index:

```sql id="fc3jng"
CREATE UNIQUE INDEX idx_orders_order_code ON order_payment.orders(order_code);
CREATE INDEX idx_orders_customer_phone ON order_payment.orders(customer_phone);
CREATE INDEX idx_orders_customer_id ON order_payment.orders(customer_id);
CREATE INDEX idx_orders_status ON order_payment.orders(status);
CREATE INDEX idx_orders_payment_status ON order_payment.orders(payment_status);
CREATE INDEX idx_orders_created_at ON order_payment.orders(created_at DESC);
```

---

## 6.3 order_items

Order items là snapshot tại thời điểm order.

```sql id="j0h8dr"
CREATE TABLE order_payment.order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES order_payment.orders(id),
    sku VARCHAR(100) NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    product_slug VARCHAR(255) NULL,
    thumbnail_url TEXT NULL,
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    discount_amount BIGINT NOT NULL DEFAULT 0,
    line_total BIGINT NOT NULL,
    metadata JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="bjtfwx"
CREATE INDEX idx_order_items_order_id ON order_payment.order_items(order_id);
CREATE INDEX idx_order_items_sku ON order_payment.order_items(sku);
```

---

## 6.4 order_timelines

```sql id="jokwrw"
CREATE TABLE order_payment.order_timelines (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES order_payment.orders(id),
    status VARCHAR(50) NOT NULL,
    message TEXT NOT NULL,
    actor_type VARCHAR(50) NOT NULL DEFAULT 'SYSTEM',
    actor_id UUID NULL,
    metadata JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

actor_type:

```txt id="p2l9z6"
SYSTEM
CUSTOMER
ADMIN
PAYMENT_GATEWAY
D365
```

Index:

```sql id="oac0gy"
CREATE INDEX idx_order_timelines_order_id ON order_payment.order_timelines(order_id);
CREATE INDEX idx_order_timelines_created_at ON order_payment.order_timelines(created_at DESC);
```

---

## 6.5 payment_transactions

```sql id="v4g3cx"
CREATE TABLE order_payment.payment_transactions (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES order_payment.orders(id),
    payment_method VARCHAR(50) NOT NULL,
    provider VARCHAR(50) NULL,
    amount BIGINT NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    transaction_ref VARCHAR(255) NULL,
    provider_transaction_id VARCHAR(255) NULL,
    payment_url TEXT NULL,
    qr_code_url TEXT NULL,
    paid_at TIMESTAMPTZ NULL,
    expired_at TIMESTAMPTZ NULL,
    failed_reason TEXT NULL,
    metadata JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="be0oh5"
CREATE INDEX idx_payment_transactions_order_id ON order_payment.payment_transactions(order_id);
CREATE INDEX idx_payment_transactions_status ON order_payment.payment_transactions(status);
CREATE INDEX idx_payment_transactions_method ON order_payment.payment_transactions(payment_method);
CREATE INDEX idx_payment_transactions_ref ON order_payment.payment_transactions(transaction_ref);
```

---

## 6.6 payment_webhook_logs

```sql id="sxzt0y"
CREATE TABLE order_payment.payment_webhook_logs (
    id UUID PRIMARY KEY,
    provider VARCHAR(50) NOT NULL,
    order_code VARCHAR(50) NULL,
    transaction_ref VARCHAR(255) NULL,
    signature_valid BOOLEAN NOT NULL DEFAULT false,
    status VARCHAR(50) NOT NULL,
    raw_payload JSONB NOT NULL,
    normalized_payload JSONB NULL,
    error_message TEXT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    processed_at TIMESTAMPTZ NULL
);
```

Status:

```txt id="ozrk3b"
RECEIVED
PROCESSED
IGNORED_DUPLICATE
INVALID_SIGNATURE
FAILED
```

Index:

```sql id="t89001"
CREATE INDEX idx_webhook_logs_provider ON order_payment.payment_webhook_logs(provider);
CREATE INDEX idx_webhook_logs_order_code ON order_payment.payment_webhook_logs(order_code);
CREATE INDEX idx_webhook_logs_transaction_ref ON order_payment.payment_webhook_logs(transaction_ref);
CREATE INDEX idx_webhook_logs_received_at ON order_payment.payment_webhook_logs(received_at DESC);
```

---

## 6.7 idempotency_keys

```sql id="gwk04h"
CREATE TABLE order_payment.idempotency_keys (
    id UUID PRIMARY KEY,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    request_hash VARCHAR(255) NOT NULL,
    response_body JSONB NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PROCESSING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL
);
```

Status:

```txt id="tfk1e8"
PROCESSING
COMPLETED
FAILED
```

Index:

```sql id="nd272q"
CREATE UNIQUE INDEX idx_idempotency_key ON order_payment.idempotency_keys(idempotency_key);
CREATE INDEX idx_idempotency_expires ON order_payment.idempotency_keys(expires_at);
```

---

## 6.8 refunds

Phase 1 có thể để basic.

```sql id="klvlln"
CREATE TABLE order_payment.refunds (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES order_payment.orders(id),
    payment_transaction_id UUID NULL REFERENCES order_payment.payment_transactions(id),
    amount BIGINT NOT NULL,
    reason TEXT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'REQUESTED',
    provider_refund_id VARCHAR(255) NULL,
    created_by UUID NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

---

# 7. Integration Database

## 7.1 Ownership

Integration Service sở hữu:

```txt id="y8yrbu"
d365_sync_jobs
d365_sync_logs
external_mappings
external_payloads
retry_jobs
dead_letter_jobs
logistics_jobs
payment_reconciliation_jobs
```

Service này là source of truth cho:

```txt id="insd3p"
- External sync job
- Retry state
- DLQ
- D365 mapping
- Integration logs
```

---

## 7.2 external_mappings

Mapping internal ID với external ID.

```sql id="c1j06m"
CREATE TABLE integration.external_mappings (
    id UUID PRIMARY KEY,
    system_name VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    internal_id VARCHAR(100) NOT NULL,
    external_id VARCHAR(100) NOT NULL,
    metadata JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="job6cx"
CREATE UNIQUE INDEX idx_external_mapping_internal 
ON integration.external_mappings(system_name, entity_type, internal_id);

CREATE UNIQUE INDEX idx_external_mapping_external 
ON integration.external_mappings(system_name, entity_type, external_id);
```

---

## 7.3 d365_sync_jobs

```sql id="g9gziq"
CREATE TABLE integration.d365_sync_jobs (
    id UUID PRIMARY KEY,
    job_type VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(100) NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'QUEUED',
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 5,
    next_retry_at TIMESTAMPTZ NULL,
    last_error TEXT NULL,
    payload JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ NULL
);
```

job_type:

```txt id="e5u96u"
SYNC_PRODUCTS
SYNC_PRICES
SYNC_INVENTORY
PUSH_ORDER
SYNC_ORDER_STATUS
```

Status:

```txt id="w9z68q"
QUEUED
PROCESSING
SUCCESS
FAILED
RETRYING
DEAD_LETTER
```

Index:

```sql id="jb74m7"
CREATE INDEX idx_d365_jobs_status ON integration.d365_sync_jobs(status);
CREATE INDEX idx_d365_jobs_type_status ON integration.d365_sync_jobs(job_type, status);
CREATE INDEX idx_d365_jobs_next_retry ON integration.d365_sync_jobs(next_retry_at);
CREATE INDEX idx_d365_jobs_created_at ON integration.d365_sync_jobs(created_at DESC);
```

---

## 7.4 d365_sync_logs

```sql id="gx9udv"
CREATE TABLE integration.d365_sync_logs (
    id UUID PRIMARY KEY,
    job_id UUID NULL REFERENCES integration.d365_sync_jobs(id),
    direction VARCHAR(20) NOT NULL,
    endpoint TEXT NULL,
    request_payload JSONB NULL,
    response_payload JSONB NULL,
    http_status INT NULL,
    status VARCHAR(50) NOT NULL,
    error_message TEXT NULL,
    duration_ms INT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

direction:

```txt id="tmu69n"
INBOUND
OUTBOUND
```

Index:

```sql id="fir00t"
CREATE INDEX idx_d365_sync_logs_job_id ON integration.d365_sync_logs(job_id);
CREATE INDEX idx_d365_sync_logs_status ON integration.d365_sync_logs(status);
CREATE INDEX idx_d365_sync_logs_created_at ON integration.d365_sync_logs(created_at DESC);
```

---

## 7.5 dead_letter_jobs

```sql id="r69xww"
CREATE TABLE integration.dead_letter_jobs (
    id UUID PRIMARY KEY,
    original_job_id UUID NULL,
    job_type VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NULL,
    entity_id VARCHAR(100) NULL,
    payload JSONB NULL,
    error_message TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'OPEN',
    resolved_by UUID NULL,
    resolved_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Status:

```txt id="sgf0go"
OPEN
RETRY_QUEUED
RESOLVED
IGNORED
```

Index:

```sql id="chhcdl"
CREATE INDEX idx_dead_letter_jobs_status ON integration.dead_letter_jobs(status);
CREATE INDEX idx_dead_letter_jobs_type ON integration.dead_letter_jobs(job_type);
CREATE INDEX idx_dead_letter_jobs_created_at ON integration.dead_letter_jobs(created_at DESC);
```

---

## 7.6 payment_reconciliation_jobs

```sql id="o30p6m"
CREATE TABLE integration.payment_reconciliation_jobs (
    id UUID PRIMARY KEY,
    provider VARCHAR(50) NOT NULL,
    reconciliation_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'QUEUED',
    total_records INT NULL,
    matched_records INT NULL,
    unmatched_records INT NULL,
    result_summary JSONB NULL,
    error_message TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ NULL
);
```

Index:

```sql id="dvf94o"
CREATE INDEX idx_payment_recon_provider_date 
ON integration.payment_reconciliation_jobs(provider, reconciliation_date);

CREATE INDEX idx_payment_recon_status 
ON integration.payment_reconciliation_jobs(status);
```

---

## 7.7 logistics_jobs

```sql id="ftxqpc"
CREATE TABLE integration.logistics_jobs (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    order_code VARCHAR(50) NOT NULL,
    provider VARCHAR(50) NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'QUEUED',
    tracking_code VARCHAR(100) NULL,
    payload JSONB NULL,
    response_payload JSONB NULL,
    last_error TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

---

# 8. Notification & Tracking Database

## 8.1 Ownership

Notification & Tracking sở hữu:

```txt id="o630i4"
notification_templates
notification_logs
otp_sessions
tracking_events
lead_notifications
```

---

## 8.2 notification_templates

```sql id="h1w7jo"
CREATE TABLE notification_tracking.notification_templates (
    id UUID PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    channel VARCHAR(50) NOT NULL,
    subject VARCHAR(255) NULL,
    body TEXT NOT NULL,
    variables JSONB NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

channel:

```txt id="xt8x76"
EMAIL
SMS
ZNS
```

Index:

```sql id="uf8h46"
CREATE UNIQUE INDEX idx_notification_templates_code 
ON notification_tracking.notification_templates(code);
```

---

## 8.3 notification_logs

```sql id="lt30aj"
CREATE TABLE notification_tracking.notification_logs (
    id UUID PRIMARY KEY,
    template_code VARCHAR(100) NULL,
    channel VARCHAR(50) NOT NULL,
    recipient VARCHAR(255) NOT NULL,
    subject VARCHAR(255) NULL,
    rendered_body TEXT NULL,
    variables JSONB NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'QUEUED',
    provider VARCHAR(50) NULL,
    provider_message_id VARCHAR(255) NULL,
    error_message TEXT NULL,
    retry_count INT NOT NULL DEFAULT 0,
    sent_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Status:

```txt id="y3m7jw"
QUEUED
SENT
FAILED
RETRYING
```

Index:

```sql id="vbgdwu"
CREATE INDEX idx_notification_logs_status ON notification_tracking.notification_logs(status);
CREATE INDEX idx_notification_logs_channel ON notification_tracking.notification_logs(channel);
CREATE INDEX idx_notification_logs_recipient ON notification_tracking.notification_logs(recipient);
CREATE INDEX idx_notification_logs_created_at ON notification_tracking.notification_logs(created_at DESC);
```

---

## 8.4 otp_sessions

```sql id="rc6jdd"
CREATE TABLE notification_tracking.otp_sessions (
    id UUID PRIMARY KEY,
    phone VARCHAR(30) NOT NULL,
    purpose VARCHAR(100) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 5,
    expires_at TIMESTAMPTZ NOT NULL,
    verified_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Status:

```txt id="mu8j51"
PENDING
VERIFIED
EXPIRED
BLOCKED
```

Index:

```sql id="zem25s"
CREATE INDEX idx_otp_sessions_phone ON notification_tracking.otp_sessions(phone);
CREATE INDEX idx_otp_sessions_status_expires ON notification_tracking.otp_sessions(status, expires_at);
```

Security note:

```txt id="gtll5x"
Không lưu OTP plain text. Chỉ lưu otp_hash.
```

---

## 8.5 tracking_events

```sql id="hjwq7z"
CREATE TABLE notification_tracking.tracking_events (
    id UUID PRIMARY KEY,
    event_name VARCHAR(100) NOT NULL,
    anonymous_id VARCHAR(255) NULL,
    session_id VARCHAR(255) NULL,
    customer_id UUID NULL,
    order_id UUID NULL,
    page_url TEXT NULL,
    referrer TEXT NULL,
    utm JSONB NULL,
    data JSONB NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Index:

```sql id="z5lxac"
CREATE INDEX idx_tracking_events_name ON notification_tracking.tracking_events(event_name);
CREATE INDEX idx_tracking_events_session ON notification_tracking.tracking_events(session_id);
CREATE INDEX idx_tracking_events_customer ON notification_tracking.tracking_events(customer_id);
CREATE INDEX idx_tracking_events_occurred_at ON notification_tracking.tracking_events(occurred_at DESC);
```

Tracking events phase đầu:

```txt id="m7lpm0"
view_item
view_item_list
select_item
add_to_cart
remove_from_cart
begin_checkout
add_shipping_info
add_payment_info
purchase
generate_lead
booking_showroom
payment_success
payment_failed
```

---

# 9. Search Index Design

## 9.1 Ownership

Search Indexer sở hữu Meilisearch indexes.

```txt id="qg2qge"
products
categories
pages optional
```

Search không phải source of truth.

---

## 9.2 products index document

```json id="h33zrh"
{
  "id": "sku_001",
  "product_id": "product_001",
  "sku": "KS-GM-G99",
  "slug": "ghe-massage-fitness-g99",
  "name": "Ghế massage Fitness G99",
  "category_ids": ["cat_ghe_massage"],
  "category_names": ["Ghế massage"],
  "brand": "Fitness",
  "price": 29900000,
  "sale_price": 24900000,
  "currency": "VND",
  "rating": 4.8,
  "is_active": true,
  "is_in_stock": true,
  "promotion_badge": "Giảm 5 triệu",
  "features": ["zero_gravity", "heat", "bluetooth"],
  "thumbnail_url": "https://cdn.fitness.vn/products/g99.jpg",
  "created_at": "2026-06-20T00:00:00Z",
  "bestseller_score": 98
}
```

---

## 9.3 Searchable Attributes

```txt id="wm37h6"
name
sku
brand
category_names
features
```

---

## 9.4 Filterable Attributes

```txt id="ea3veh"
category_ids
brand
price
sale_price
rating
is_active
is_in_stock
features
```

---

## 9.5 Sortable Attributes

```txt id="oink8y"
price
sale_price
rating
created_at
bestseller_score
```

---

## 9.6 Search Index Job Tables

Nếu cần lưu job log:

```sql id="ehcv23"
CREATE TABLE search_indexer.search_index_jobs (
    id UUID PRIMARY KEY,
    job_type VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id VARCHAR(100) NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'QUEUED',
    error_message TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ NULL
);
```

---

# 10. Admin & RBAC Tables

Admin có thể nằm trong Commerce Core hoặc một Auth/Admin service riêng ở Phase sau. Phase 1 có thể để trong Commerce Core.

## 10.1 admin_users

```sql id="e51icb"
CREATE TABLE commerce_core.admin_users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    last_login_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

---

## 10.2 roles

```sql id="w1d1oz"
CREATE TABLE commerce_core.roles (
    id UUID PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Roles:

```txt id="f861jk"
IT_ADMIN
CONTENT_MARKETING
SALES_CSKH
FINANCE_VIEWER
ORDER_MANAGER
PROMOTION_MANAGER
```

---

## 10.3 permissions

```sql id="zq77g5"
CREATE TABLE commerce_core.permissions (
    id UUID PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    description TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

Examples:

```txt id="v8k7qo"
cms.page.manage
order.view
order.update_status
payment.view
promotion.manage
price.override
integration.job.retry
audit.view
```

---

## 10.4 role_permissions

```sql id="bjb03c"
CREATE TABLE commerce_core.role_permissions (
    role_id UUID NOT NULL REFERENCES commerce_core.roles(id),
    permission_id UUID NOT NULL REFERENCES commerce_core.permissions(id),
    PRIMARY KEY (role_id, permission_id)
);
```

---

## 10.5 admin_user_roles

```sql id="i1p6da"
CREATE TABLE commerce_core.admin_user_roles (
    admin_user_id UUID NOT NULL REFERENCES commerce_core.admin_users(id),
    role_id UUID NOT NULL REFERENCES commerce_core.roles(id),
    PRIMARY KEY (admin_user_id, role_id)
);
```

---

# 11. Important Transactions

## 11.1 Add to Cart Transaction

Within Commerce Core:

```txt id="uavx4v"
1. Validate SKU active.
2. Get current price.
3. Check virtual stock.
4. Upsert cart.
5. Upsert cart item.
6. Recalculate cart summary.
```

Transaction boundary:

```txt id="qvkwz1"
Commerce Core DB only.
```

---

## 11.2 Prepare Checkout Transaction

Within Commerce Core:

```txt id="ti3968"
1. Lock cart or validate cart version.
2. Validate item price.
3. Validate coupon.
4. Validate virtual stock.
5. Create checkout_session.
6. Create checkout_session_items.
7. Create stock_reservations.
8. Return checkout summary.
```

Transaction boundary:

```txt id="mdlu2q"
Commerce Core DB only.
```

---

## 11.3 Create Order Transaction

Within Order & Payment:

```txt id="g6hsny"
1. Check idempotency key.
2. Call Commerce Core internal API to validate checkout session.
3. Create order.
4. Create order_items snapshot.
5. Create payment_transaction.
6. Create order_timeline.
7. Commit transaction.
8. Call Commerce Core to commit stock reservation.
9. Publish order.created event.
```

Important:

```txt id="lxei8e"
Không giữ database transaction trong lúc gọi external payment gateway lâu.
```

---

## 11.4 Payment Webhook Transaction

Within Order & Payment:

```txt id="um1eqd"
1. Store webhook log.
2. Verify signature.
3. Check idempotency.
4. Find payment transaction.
5. Compare amount.
6. Update payment status.
7. Update order status.
8. Create order timeline.
9. Commit transaction.
10. Publish order.paid/payment.failed event.
```

---

## 11.5 D365 Push Order Job

Within Integration:

```txt id="r0xq45"
1. Consume order.paid event.
2. Create d365_sync_job.
3. Fetch order detail via internal API.
4. Map order payload to D365 format.
5. Call D365.
6. Save sync log.
7. If success, publish d365.order.synced.
8. If fail, retry or move to DLQ.
```

---

# 12. Indexing Strategy Summary

## 12.1 High Priority Indexes

Commerce Core:

```txt id="y8h14v"
customers.phone
skus.sku
prices.sku_id
price_overrides.sku_id + valid_from + valid_to
coupons.code
carts.customer_id
carts.session_id
cart_items.cart_id
checkout_sessions.status + expires_at
stock_reservations.sku_id + status
```

Order & Payment:

```txt id="eyt0g5"
orders.order_code
orders.customer_phone
orders.status
orders.payment_status
orders.created_at
payment_transactions.order_id
payment_transactions.transaction_ref
payment_webhook_logs.order_code
payment_webhook_logs.transaction_ref
idempotency_keys.idempotency_key
```

Integration:

```txt id="kywhb5"
d365_sync_jobs.status
d365_sync_jobs.job_type + status
d365_sync_jobs.next_retry_at
dead_letter_jobs.status
external_mappings.system_name + entity_type + internal_id
```

Notification & Tracking:

```txt id="jliky1"
otp_sessions.phone
otp_sessions.status + expires_at
notification_logs.status
tracking_events.event_name
tracking_events.session_id
tracking_events.customer_id
tracking_events.occurred_at
```

Catalog & CMS:

```txt id="b75giz"
pages.slug
product_content.slug
product_content.sku
seo_redirects.old_url
banners.position
```

---

# 13. Data Retention

## 13.1 Payment Webhook Logs

```txt id="b7g061"
Giữ ít nhất 12 tháng.
```

## 13.2 D365 Sync Logs

```txt id="npnlml"
Giữ chi tiết 3-6 tháng, archive summary lâu hơn.
```

## 13.3 Tracking Events

```txt id="wy6o0k"
Giữ raw tracking events 3-6 tháng.
Sau đó có thể aggregate sang analytics/reporting.
```

## 13.4 Audit Logs

```txt id="preiiz"
Giữ ít nhất 12-24 tháng.
```

## 13.5 OTP Sessions

```txt id="q5ls7z"
Có thể xóa sau 7-30 ngày.
```

---

# 14. Migration Strategy

Migration tools:

```txt id="odnj52"
Spring Boot services → Flyway
Go services         → golang-migrate
CMS                 → CMS migration mechanism
```

Rules:

```txt id="teaa07"
- Mỗi service quản lý migration của schema/database mình.
- Không service nào chạy migration cho schema service khác.
- Migration phải backward-compatible nếu có rolling deployment.
- Backup trước migration quan trọng.
```

---

# 15. Backup Strategy

Production cần backup:

```txt id="e0b8k7"
- PostgreSQL daily backup.
- Point-in-time recovery nếu dùng managed PostgreSQL.
- Object storage versioning nếu có.
- Meilisearch index có thể rebuild từ source of truth.
```

Priority backup:

```txt id="wofb5d"
1. Order & Payment DB
2. Commerce Core DB
3. Catalog & CMS DB
4. Integration DB
5. Notification DB
```

Search index không cần backup nghiêm ngặt bằng transactional DB vì có thể rebuild.

---

# 16. Summary

Database design của Fitness E-commerce Rebuild tuân theo nguyên tắc:

```txt id="fh4fmi"
- Mỗi service sở hữu dữ liệu riêng.
- Không ghi database chéo service.
- Product content nằm ở Catalog & CMS.
- Price/stock/cart/checkout nằm ở Commerce Core.
- Order/payment/webhook nằm ở Order & Payment.
- D365 sync/retry/DLQ nằm ở Integration.
- Notification/OTP/tracking nằm ở Notification & Tracking.
- Search index là read model, không phải source of truth.
```

Các điểm quan trọng nhất:

```txt id="b2otjy"
- Checkout phải validate lại price/stock ở backend.
- Order phải lưu snapshot product/customer/address.
- Payment webhook phải idempotent và có log.
- D365 sync phải có retry và DLQ.
- Admin action quan trọng phải có audit log.
- Search index có thể stale, không dùng để tính giá cuối cùng.
```
