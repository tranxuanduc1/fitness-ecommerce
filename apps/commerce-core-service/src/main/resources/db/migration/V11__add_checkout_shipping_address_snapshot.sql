ALTER TABLE checkout_sessions
    ADD COLUMN shipping_address_id UUID,
    ADD COLUMN receiver_name VARCHAR(255),
    ADD COLUMN receiver_phone VARCHAR(30),
    ADD COLUMN province VARCHAR(255),
    ADD COLUMN district VARCHAR(255),
    ADD COLUMN ward VARCHAR(255),
    ADD COLUMN address_line TEXT;

CREATE INDEX idx_checkout_sessions_shipping_address_id ON checkout_sessions(shipping_address_id);
