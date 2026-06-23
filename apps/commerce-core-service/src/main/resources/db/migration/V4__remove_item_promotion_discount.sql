ALTER TABLE cart_items
    DROP COLUMN promotion_discount_amount;

ALTER TABLE checkout_session_items
    DROP COLUMN promotion_discount_amount;
