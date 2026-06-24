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
    synced_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_prices PRIMARY KEY (id),
    CONSTRAINT fk_prices_sku FOREIGN KEY (sku_id) REFERENCES skus (id)
);

CREATE INDEX idx_prices_sku_effective_from
    ON prices (sku_id, effective_from DESC, created_at DESC);

CREATE UNIQUE INDEX idx_prices_sync_dedupe
    ON prices (sku_id, currency, base_price, COALESCE(sale_price, -1), effective_from, COALESCE(effective_to, TIMESTAMPTZ '9999-12-31 00:00:00+00'), source);
