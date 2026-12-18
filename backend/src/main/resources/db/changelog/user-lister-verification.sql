-- liquibase formatted sql
-- changeset team:14

ALTER TABLE users
    ADD COLUMN is_verified BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_users_role_is_verified
    ON users (role, is_verified);

-- Preserve seeded host (user_id = 2, owns approved seed listings 1-3) for local smoke testing.
-- New signups and seeded user_id = 4 remain is_verified = FALSE (Pending).
UPDATE users
SET is_verified = TRUE
WHERE user_id = 2 AND role = 'LISTER';
