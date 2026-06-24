ALTER TABLE skus
    DROP COLUMN IF EXISTS currency,
    DROP COLUMN IF EXISTS base_price,
    DROP COLUMN IF EXISTS sale_price,
    DROP COLUMN IF EXISTS effective_from,
    DROP COLUMN IF EXISTS effective_to,
    DROP COLUMN IF EXISTS price_source;
