ALTER TABLE carts
    DROP CONSTRAINT IF EXISTS uq_carts_customer_id;

ALTER TABLE carts
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX IF NOT EXISTS uq_carts_active_customer
    ON carts (customer_id)
    WHERE customer_id IS NOT NULL AND status = 'ACTIVE';

CREATE INDEX IF NOT EXISTS idx_carts_customer_status
    ON carts (customer_id, status);

CREATE INDEX IF NOT EXISTS idx_carts_guest_token_status
    ON carts (guest_token, status);
