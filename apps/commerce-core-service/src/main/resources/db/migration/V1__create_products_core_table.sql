CREATE TABLE products_commercial (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    product_code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    brand VARCHAR(100),
    category_id UUID,
    product_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    source VARCHAR(50) NOT NULL,
    external_product_id VARCHAR(100),
    is_sellable BOOLEAN NOT NULL,
    CONSTRAINT pk_products_commercial PRIMARY KEY (id),
    CONSTRAINT uq_products_commercial_product_code UNIQUE (product_code)
);

CREATE TABLE skus (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    product_id UUID NOT NULL,
    sku_code VARCHAR(100) NOT NULL,
    barcode VARCHAR(255),
    name VARCHAR(255) NOT NULL,
    color VARCHAR(255),
    size VARCHAR(255),
    status VARCHAR(50) NOT NULL,
    is_sellable BOOLEAN NOT NULL,
    CONSTRAINT pk_skus PRIMARY KEY (id),
    CONSTRAINT uq_skus_sku_code UNIQUE (sku_code),
    CONSTRAINT fk_skus_product FOREIGN KEY (product_id) REFERENCES products_commercial (id)
);

CREATE TABLE prices (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    sku_id UUID NOT NULL,
    currency VARCHAR(10) NOT NULL,
    base_price NUMERIC(18, 2) NOT NULL,
    sale_price NUMERIC(18, 2),
    effective_from TIMESTAMPTZ NOT NULL,
    effective_to TIMESTAMPTZ,
    source VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    CONSTRAINT pk_prices PRIMARY KEY (id),
    CONSTRAINT fk_prices_sku FOREIGN KEY (sku_id) REFERENCES skus (id)
);

CREATE TABLE inventory_snapshots (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    sku_id UUID NOT NULL,
    warehouse_code VARCHAR(100),
    d365_stock INTEGER NOT NULL,
    reserved_stock INTEGER NOT NULL,
    safety_stock INTEGER NOT NULL,
    available_stock INTEGER NOT NULL,
    source VARCHAR(50) NOT NULL,
    synced_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_inventory_snapshots PRIMARY KEY (id),
    CONSTRAINT fk_inventory_snapshots_sku FOREIGN KEY (sku_id) REFERENCES skus (id)
);

CREATE TABLE virtual_stock_rules (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    sku_id UUID NOT NULL,
    rule_name VARCHAR(255) NOT NULL,
    safety_stock INTEGER NOT NULL,
    campaign_reserved_stock INTEGER NOT NULL,
    max_sellable_stock INTEGER,
    starts_at TIMESTAMPTZ,
    ends_at TIMESTAMPTZ,
    status VARCHAR(50) NOT NULL,
    CONSTRAINT pk_virtual_stock_rules PRIMARY KEY (id),
    CONSTRAINT fk_virtual_stock_rules_sku FOREIGN KEY (sku_id) REFERENCES skus (id)
);

CREATE TABLE customers (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    phone VARCHAR(30),
    email VARCHAR(255),
    full_name VARCHAR(255),
    status VARCHAR(50) NOT NULL,
    CONSTRAINT pk_customers PRIMARY KEY (id),
    CONSTRAINT uq_customers_phone UNIQUE (phone),
    CONSTRAINT uq_customers_email UNIQUE (email)
);

CREATE TABLE customer_addresses (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    customer_id UUID NOT NULL,
    receiver_name VARCHAR(255) NOT NULL,
    receiver_phone VARCHAR(30) NOT NULL,
    province VARCHAR(255),
    district VARCHAR(255),
    ward VARCHAR(255),
    address_line TEXT NOT NULL,
    is_default BOOLEAN NOT NULL,
    CONSTRAINT pk_customer_addresses PRIMARY KEY (id),
    CONSTRAINT fk_customer_addresses_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
);

CREATE TABLE carts (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    customer_id UUID,
    guest_token VARCHAR(255),
    status VARCHAR(50) NOT NULL,
    coupon_code VARCHAR(100),
    subtotal_amount NUMERIC(18, 2) NOT NULL,
    item_discount_amount NUMERIC(18, 2) NOT NULL,
    cart_discount_amount NUMERIC(18, 2) NOT NULL,
    total_discount_amount NUMERIC(18, 2) NOT NULL,
    total_amount NUMERIC(18, 2) NOT NULL,
    expires_at TIMESTAMPTZ,
    CONSTRAINT pk_carts PRIMARY KEY (id),
    CONSTRAINT uq_carts_customer_id UNIQUE (customer_id),
    CONSTRAINT fk_carts_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
);

CREATE TABLE cart_items (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    cart_id UUID NOT NULL,
    sku_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(18, 2) NOT NULL,
    promotion_discount_amount NUMERIC(18, 2) NOT NULL,
    line_total NUMERIC(18, 2) NOT NULL,
    CONSTRAINT pk_cart_items PRIMARY KEY (id),
    CONSTRAINT uq_cart_items_cart_sku UNIQUE (cart_id, sku_id),
    CONSTRAINT fk_cart_items_cart FOREIGN KEY (cart_id) REFERENCES carts (id),
    CONSTRAINT fk_cart_items_sku FOREIGN KEY (sku_id) REFERENCES skus (id)
);

CREATE TABLE checkout_sessions (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    cart_id UUID NOT NULL,
    customer_id UUID,
    session_code VARCHAR(100) NOT NULL,
    status VARCHAR(50) NOT NULL,
    subtotal_amount NUMERIC(18, 2) NOT NULL,
    discount_amount NUMERIC(18, 2) NOT NULL,
    shipping_fee NUMERIC(18, 2) NOT NULL,
    total_amount NUMERIC(18, 2) NOT NULL,
    coupon_code VARCHAR(100),
    reserved_until TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    CONSTRAINT pk_checkout_sessions PRIMARY KEY (id),
    CONSTRAINT uq_checkout_sessions_session_code UNIQUE (session_code),
    CONSTRAINT fk_checkout_sessions_cart FOREIGN KEY (cart_id) REFERENCES carts (id),
    CONSTRAINT fk_checkout_sessions_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
);

CREATE TABLE promotions (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    promotion_code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    discount_type VARCHAR(50) NOT NULL,
    discount_value NUMERIC(18, 2) NOT NULL,
    max_discount_amount NUMERIC(18, 2),
    min_order_amount NUMERIC(18, 2),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ,
    status VARCHAR(50) NOT NULL,
    CONSTRAINT pk_promotions PRIMARY KEY (id),
    CONSTRAINT uq_promotions_promotion_code UNIQUE (promotion_code)
);

CREATE TABLE coupons (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    promotion_id UUID,
    coupon_code VARCHAR(100) NOT NULL,
    total_quota INTEGER,
    used_count INTEGER NOT NULL,
    per_customer_limit INTEGER,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ,
    status VARCHAR(50) NOT NULL,
    CONSTRAINT pk_coupons PRIMARY KEY (id),
    CONSTRAINT uq_coupons_coupon_code UNIQUE (coupon_code),
    CONSTRAINT fk_coupons_promotion FOREIGN KEY (promotion_id) REFERENCES promotions (id)
);

CREATE TABLE coupon_usages (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    coupon_id UUID NOT NULL,
    customer_id UUID,
    cart_id UUID,
    checkout_session_id UUID,
    used_amount NUMERIC(18, 2) NOT NULL,
    used_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_coupon_usages PRIMARY KEY (id),
    CONSTRAINT fk_coupon_usages_coupon FOREIGN KEY (coupon_id) REFERENCES coupons (id)
);

CREATE TABLE promotion_targets (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    promotion_id UUID NOT NULL,
    target_scope VARCHAR(50) NOT NULL,
    target_id UUID,
    CONSTRAINT pk_promotion_targets PRIMARY KEY (id),
    CONSTRAINT uq_promotion_targets_promotion_scope_target UNIQUE (promotion_id, target_scope, target_id),
    CONSTRAINT fk_promotion_targets_promotion FOREIGN KEY (promotion_id) REFERENCES promotions (id)
);

CREATE TABLE bookings (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    customer_id UUID,
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(255),
    showroom_code VARCHAR(100),
    preferred_time TIMESTAMPTZ,
    note TEXT,
    status VARCHAR(50) NOT NULL,
    utm_source VARCHAR(255),
    utm_medium VARCHAR(255),
    utm_campaign VARCHAR(255),
    CONSTRAINT pk_bookings PRIMARY KEY (id),
    CONSTRAINT fk_bookings_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
);

CREATE TABLE leads (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    customer_id UUID,
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(255),
    product_code VARCHAR(100),
    message TEXT,
    status VARCHAR(50) NOT NULL,
    utm_source VARCHAR(255),
    utm_medium VARCHAR(255),
    utm_campaign VARCHAR(255),
    CONSTRAINT pk_leads PRIMARY KEY (id),
    CONSTRAINT fk_leads_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
);

CREATE TABLE permissions (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    permission_code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    CONSTRAINT pk_permissions PRIMARY KEY (id),
    CONSTRAINT uq_permissions_permission_code UNIQUE (permission_code)
);

CREATE TABLE roles (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    role_code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    CONSTRAINT pk_roles PRIMARY KEY (id),
    CONSTRAINT uq_roles_role_code UNIQUE (role_code)
);

CREATE TABLE role_permissions (
    role_id UUID NOT NULL,
    permission_id UUID NOT NULL,
    CONSTRAINT pk_role_permissions PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES roles (id),
    CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_id) REFERENCES permissions (id)
);

CREATE TABLE admin_users (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ,
    email VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    password_hash TEXT NOT NULL,
    status VARCHAR(50) NOT NULL,
    CONSTRAINT pk_admin_users PRIMARY KEY (id),
    CONSTRAINT uq_admin_users_email UNIQUE (email)
);

CREATE TABLE admin_user_roles (
    admin_user_id UUID NOT NULL,
    role_id UUID NOT NULL,
    CONSTRAINT pk_admin_user_roles PRIMARY KEY (admin_user_id, role_id),
    CONSTRAINT fk_admin_user_roles_admin_user FOREIGN KEY (admin_user_id) REFERENCES admin_users (id),
    CONSTRAINT fk_admin_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
);

CREATE TABLE audit_logs (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    actor_id UUID,
    actor_type VARCHAR(50) NOT NULL,
    action VARCHAR(100) NOT NULL,
    resource_type VARCHAR(100) NOT NULL,
    resource_id UUID,
    before_data JSONB,
    after_data JSONB,
    ip_address VARCHAR(100),
    user_agent TEXT,
    CONSTRAINT pk_audit_logs PRIMARY KEY (id)
);

CREATE INDEX idx_skus_product_id ON skus (product_id);
CREATE INDEX idx_prices_sku_id ON prices (sku_id);
CREATE INDEX idx_inventory_snapshots_sku_id ON inventory_snapshots (sku_id);
CREATE INDEX idx_virtual_stock_rules_sku_id ON virtual_stock_rules (sku_id);
CREATE INDEX idx_customer_addresses_customer_id ON customer_addresses (customer_id);
CREATE INDEX idx_cart_items_cart_id ON cart_items (cart_id);
CREATE INDEX idx_cart_items_sku_id ON cart_items (sku_id);
CREATE INDEX idx_checkout_sessions_cart_id ON checkout_sessions (cart_id);
CREATE INDEX idx_checkout_sessions_customer_id ON checkout_sessions (customer_id);
CREATE INDEX idx_coupons_promotion_id ON coupons (promotion_id);
CREATE INDEX idx_coupon_usages_coupon_id ON coupon_usages (coupon_id);
CREATE INDEX idx_promotion_targets_promotion_id ON promotion_targets (promotion_id);
CREATE INDEX idx_bookings_customer_id ON bookings (customer_id);
CREATE INDEX idx_leads_customer_id ON leads (customer_id);
CREATE INDEX idx_audit_logs_resource ON audit_logs (resource_type, resource_id);
