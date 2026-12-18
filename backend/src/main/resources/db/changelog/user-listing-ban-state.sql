-- liquibase formatted sql
-- changeset team:13

ALTER TABLE users
    ADD COLUMN account_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE'
        CHECK (account_status IN ('ACTIVE', 'BANNED_SPAM', 'BANNED_SCAMMER')),
    ADD COLUMN banned_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN banned_by BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    ADD COLUMN ban_reason TEXT,
    ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0
        CHECK (token_version >= 0);

CREATE INDEX idx_users_account_status
    ON users (account_status);

ALTER TABLE listing
    ADD COLUMN is_hidden_by_ban BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN hidden_reason TEXT,
    ADD COLUMN hidden_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_listing_owner_status
    ON listing (list_user_id, status);
