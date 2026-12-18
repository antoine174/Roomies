-- liquibase formatted sql
-- changeset team:14

ALTER TABLE users
    ADD COLUMN is_verified BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX idx_users_role_is_verified
    ON users (role, is_verified);
