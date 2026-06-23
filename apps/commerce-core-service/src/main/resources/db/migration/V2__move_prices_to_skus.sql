ALTER TABLE skus
    ADD COLUMN currency VARCHAR(10),
    ADD COLUMN base_price NUMERIC(18, 2),
    ADD COLUMN sale_price NUMERIC(18, 2),
    ADD COLUMN effective_from TIMESTAMPTZ,
    ADD COLUMN effective_to TIMESTAMPTZ,
    ADD COLUMN price_source VARCHAR(50);

WITH active_prices AS (
    SELECT
        p.*,
        ROW_NUMBER() OVER (
            PARTITION BY p.sku_id
            ORDER BY p.effective_from DESC, p.updated_at DESC, p.created_at DESC
        ) AS rn
    FROM prices p
    WHERE p.status = 'ACTIVE'
)
UPDATE skus s
SET
    currency = p.currency,
    base_price = p.base_price,
    sale_price = p.sale_price,
    effective_from = p.effective_from,
    effective_to = p.effective_to,
    price_source = p.source
FROM active_prices p
WHERE p.rn = 1
  AND p.sku_id = s.id;

DROP TABLE prices;
