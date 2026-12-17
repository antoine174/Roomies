-- liquibase formatted sql
-- changeset team:8

CREATE TABLE report_rate_limits (
    reporter_id BIGINT PRIMARY KEY REFERENCES users(user_id) ON DELETE CASCADE,
    window_started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    request_count INTEGER NOT NULL CHECK (request_count BETWEEN 1 AND 5)
);
