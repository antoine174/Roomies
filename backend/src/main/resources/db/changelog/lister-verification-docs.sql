-- liquibase formatted sql
-- changeset team:15

ALTER TABLE users
    ADD COLUMN gov_id_image TEXT;

CREATE TABLE lister_gesture_image (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    gesture_type VARCHAR(50) NOT NULL,
    public_id TEXT NOT NULL UNIQUE,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_lister_gesture_user_type UNIQUE (user_id, gesture_type)
);
