-- liquibase formatted sql
-- changeset team:14

CREATE TABLE listing_ratings (
    rating_id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    listing_id BIGINT NOT NULL REFERENCES listing(list_id) ON DELETE CASCADE,
    score INT NOT NULL CHECK (score BETWEEN 1 AND 5),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_listing_ratings_user_listing UNIQUE (user_id, listing_id)
);

CREATE INDEX idx_listing_ratings_listing
    ON listing_ratings (listing_id);
