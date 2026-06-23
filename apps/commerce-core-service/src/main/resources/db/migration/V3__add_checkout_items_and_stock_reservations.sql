ALTER TABLE checkout_sessions
    ADD COLUMN install_fee NUMERIC(18, 2) NOT NULL DEFAULT 0;

CREATE TABLE checkout_session_items (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    checkout_session_id UUID NOT NULL,
    sku_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(18, 2) NOT NULL,
    promotion_discount_amount NUMERIC(18, 2) NOT NULL,
    line_total NUMERIC(18, 2) NOT NULL,
    CONSTRAINT pk_checkout_session_items PRIMARY KEY (id),
    CONSTRAINT fk_checkout_session_items_session FOREIGN KEY (checkout_session_id) REFERENCES checkout_sessions (id),
    CONSTRAINT fk_checkout_session_items_sku FOREIGN KEY (sku_id) REFERENCES skus (id)
);

CREATE TABLE stock_reservations (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    checkout_session_id UUID NOT NULL,
    cart_id UUID NOT NULL,
    sku_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    status VARCHAR(50) NOT NULL,
    reserved_until TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_stock_reservations PRIMARY KEY (id),
    CONSTRAINT fk_stock_reservations_session FOREIGN KEY (checkout_session_id) REFERENCES checkout_sessions (id),
    CONSTRAINT fk_stock_reservations_cart FOREIGN KEY (cart_id) REFERENCES carts (id),
    CONSTRAINT fk_stock_reservations_sku FOREIGN KEY (sku_id) REFERENCES skus (id)
);

CREATE INDEX idx_checkout_session_items_session ON checkout_session_items (checkout_session_id);
CREATE INDEX idx_stock_reservations_sku_status_until ON stock_reservations (sku_id, status, reserved_until);
CREATE INDEX idx_stock_reservations_session ON stock_reservations (checkout_session_id);
