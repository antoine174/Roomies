-- liquibase formatted sql
-- changeset team:6

CREATE TABLE reports (
    id BIGSERIAL PRIMARY KEY,
    reporter_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    target_type VARCHAR(20) NOT NULL
        CHECK (target_type IN ('LISTING', 'ACCOUNT', 'COMMENT')),
    target_id BIGINT NOT NULL,
    target_owner_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    reason_category VARCHAR(30) NOT NULL
        CHECK (reason_category IN ('SCAM_SUSPECTED', 'SPAM', 'HARASSMENT', 'MISLEADING_CONTENT', 'OTHER')),
    details TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'LINKED_TO_ALERT', 'RESOLVED', 'DISMISSED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_reports_other_requires_details
        CHECK (reason_category <> 'OTHER' OR NULLIF(BTRIM(details), '') IS NOT NULL)
);

CREATE UNIQUE INDEX uq_reports_active_reporter_target
    ON reports (reporter_id, target_type, target_id)
    WHERE status = 'PENDING';
