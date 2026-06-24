ALTER TABLE customers
    ADD COLUMN password_hash TEXT;

ALTER TABLE audit_logs
    ADD COLUMN actor_email VARCHAR(255);

CREATE TABLE auth_refresh_tokens (
    id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    subject_type VARCHAR(50) NOT NULL,
    subject_id UUID NOT NULL,
    token_id UUID NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    CONSTRAINT pk_auth_refresh_tokens PRIMARY KEY (id),
    CONSTRAINT uq_auth_refresh_tokens_token_id UNIQUE (token_id)
);

CREATE INDEX idx_auth_refresh_tokens_subject ON auth_refresh_tokens (subject_type, subject_id);
CREATE INDEX idx_auth_refresh_tokens_expires_at ON auth_refresh_tokens (expires_at);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_id, created_at);
