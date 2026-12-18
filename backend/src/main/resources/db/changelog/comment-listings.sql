-- liquibase formatted sql
-- changeset team:9

ALTER TABLE comments
    ADD COLUMN listing_id BIGINT NOT NULL REFERENCES listing(list_id) ON DELETE CASCADE;

CREATE INDEX idx_comments_listing_created
    ON comments (listing_id, created_at, comment_id);
