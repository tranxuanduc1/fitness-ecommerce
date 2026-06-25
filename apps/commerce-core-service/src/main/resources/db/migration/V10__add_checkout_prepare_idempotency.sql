WITH ranked_active_sessions AS (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY cart_id
               ORDER BY created_at DESC, id DESC
           ) AS row_number
    FROM checkout_sessions
    WHERE status IN ('PREPARED', 'RESERVED')
),
duplicate_active_sessions AS (
    SELECT id
    FROM ranked_active_sessions
    WHERE row_number > 1
)
UPDATE stock_reservations
SET status = 'RELEASED',
    updated_at = CURRENT_TIMESTAMP
WHERE checkout_session_id IN (SELECT id FROM duplicate_active_sessions)
  AND status = 'ACTIVE';

WITH ranked_active_sessions AS (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY cart_id
               ORDER BY created_at DESC, id DESC
           ) AS row_number
    FROM checkout_sessions
    WHERE status IN ('PREPARED', 'RESERVED')
)
UPDATE checkout_sessions
SET status = 'CANCELLED',
    updated_at = CURRENT_TIMESTAMP
WHERE id IN (
    SELECT id
    FROM ranked_active_sessions
    WHERE row_number > 1
);

CREATE UNIQUE INDEX uq_checkout_sessions_active_cart
    ON checkout_sessions (cart_id)
    WHERE status IN ('PREPARED', 'RESERVED');

CREATE TABLE checkout_prepare_requests (
    idempotency_key VARCHAR(100) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    checkout_session_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_checkout_prepare_requests PRIMARY KEY (idempotency_key),
    CONSTRAINT fk_checkout_prepare_requests_session
        FOREIGN KEY (checkout_session_id) REFERENCES checkout_sessions (id)
);

CREATE INDEX idx_checkout_prepare_requests_session
    ON checkout_prepare_requests (checkout_session_id);
