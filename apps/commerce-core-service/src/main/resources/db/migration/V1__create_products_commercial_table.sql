CREATE SCHEMA IF NOT EXISTS commerce_core;

CREATE TABLE commerce_core.products_commercial (
    id UUID PRIMARY KEY,
    product_code VARCHAR(100) NOT NULL UNIQUE,
    brand VARCHAR(100) NULL,
    category_id UUID NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    source VARCHAR(50) NOT NULL DEFAULT 'MANUAL',
    external_product_id VARCHAR(100) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ NULL
);

CREATE UNIQUE INDEX idx_products_commercial_code
ON commerce_core.products_commercial(product_code);

CREATE INDEX idx_products_commercial_status
ON commerce_core.products_commercial(status);

CREATE INDEX idx_products_commercial_category
ON commerce_core.products_commercial(category_id);

CREATE INDEX idx_products_commercial_created_at
ON commerce_core.products_commercial(created_at DESC);