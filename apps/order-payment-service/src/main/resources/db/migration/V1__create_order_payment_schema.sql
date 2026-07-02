CREATE TABLE orders (
    id UUID PRIMARY KEY,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    order_code VARCHAR(50) NOT NULL UNIQUE,
    checkout_session_id UUID NOT NULL,
    customer_id UUID NULL,
    customer_name VARCHAR(255) NOT NULL,
    customer_phone VARCHAR(30) NOT NULL,
    customer_email VARCHAR(255) NULL,
    shipping_address JSONB NOT NULL,
    status VARCHAR(100) NOT NULL,
    payment_status VARCHAR(50) NOT NULL,
    subtotal BIGINT NOT NULL,
    discount_total BIGINT NOT NULL DEFAULT 0,
    shipping_fee BIGINT NOT NULL DEFAULT 0,
    grand_total BIGINT NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    customer_note TEXT NULL,
    d365_status VARCHAR(50) NULL,
    d365_sales_order_id VARCHAR(100) NULL,
    cancelled_at TIMESTAMPTZ NULL,
    completed_at TIMESTAMPTZ NULL
);

CREATE INDEX idx_orders_customer_id ON orders(customer_id);
CREATE INDEX idx_orders_checkout_session_id ON orders(checkout_session_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_orders_payment_status ON orders(payment_status);

CREATE TABLE order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    sku VARCHAR(100) NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    product_slug VARCHAR(255) NULL,
    thumbnail_url TEXT NULL,
    quantity INTEGER NOT NULL,
    unit_price BIGINT NOT NULL,
    discount_amount BIGINT NOT NULL DEFAULT 0,
    line_total BIGINT NOT NULL,
    metadata JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_order_items_order_id ON order_items(order_id);
CREATE INDEX idx_order_items_sku ON order_items(sku);

CREATE TABLE payment_transactions (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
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
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_payment_transactions_order_id ON payment_transactions(order_id);
CREATE INDEX idx_payment_transactions_transaction_ref ON payment_transactions(transaction_ref);
CREATE INDEX idx_payment_transactions_status ON payment_transactions(status);

CREATE TABLE payment_webhook_logs (
    id UUID PRIMARY KEY,
    provider VARCHAR(50) NOT NULL,
    order_code VARCHAR(50) NULL,
    transaction_ref VARCHAR(255) NULL,
    signature_valid BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(50) NOT NULL,
    raw_payload JSONB NOT NULL,
    normalized_payload JSONB NULL,
    error_message TEXT NULL,
    received_at TIMESTAMPTZ NOT NULL,
    processed_at TIMESTAMPTZ NULL
);

CREATE INDEX idx_payment_webhook_logs_provider_txn ON payment_webhook_logs(provider, transaction_ref);
CREATE INDEX idx_payment_webhook_logs_received_at ON payment_webhook_logs(received_at);

CREATE TABLE order_timelines (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    status VARCHAR(50) NOT NULL,
    message TEXT NOT NULL,
    actor_type VARCHAR(50) NOT NULL DEFAULT 'SYSTEM',
    actor_id UUID NULL,
    metadata JSONB NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_order_timelines_order_id_created_at ON order_timelines(order_id, created_at);

CREATE TABLE idempotency_keys (
    id UUID PRIMARY KEY,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    request_hash VARCHAR(255) NOT NULL,
    response_body JSONB NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PROCESSING',
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_idempotency_keys_expires_at ON idempotency_keys(expires_at);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    event_type VARCHAR(100) NOT NULL,
    routing_key VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    retry_count INTEGER NOT NULL DEFAULT 0,
    last_error TEXT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ NULL
);

CREATE INDEX idx_outbox_events_status_created_at ON outbox_events(status, created_at);
