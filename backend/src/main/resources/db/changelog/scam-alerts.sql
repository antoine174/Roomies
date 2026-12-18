-- liquibase formatted sql
-- changeset team:10

CREATE TABLE scam_alerts (
    id BIGSERIAL PRIMARY KEY,
    target_type VARCHAR(20) NOT NULL
        CHECK (target_type IN ('LISTING', 'ACCOUNT', 'COMMENT')),
    target_id BIGINT NOT NULL,
    target_owner_id BIGINT NOT NULL REFERENCES users(user_id),
    severity VARCHAR(20) NOT NULL
        CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    trigger_reason VARCHAR(50) NOT NULL,
    report_count INTEGER NOT NULL DEFAULT 1 CHECK (report_count >= 1),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'UNDER_REVIEW', 'REJECTED', 'ACTION_TAKEN')),
    reviewed_by BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    review_note TEXT,
    resolved_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_scam_alerts_status_severity_created_at
    ON scam_alerts (status, severity, created_at);

CREATE INDEX idx_scam_alerts_target_status
    ON scam_alerts (target_type, target_id, status);

CREATE UNIQUE INDEX uq_scam_alerts_active_target
    ON scam_alerts (target_type, target_id)
    WHERE status IN ('OPEN', 'UNDER_REVIEW');

CREATE TABLE scam_alert_reports (
    alert_id BIGINT NOT NULL REFERENCES scam_alerts(id) ON DELETE CASCADE,
    report_id BIGINT NOT NULL UNIQUE REFERENCES reports(id) ON DELETE CASCADE,
    PRIMARY KEY (alert_id, report_id)
);

CREATE INDEX idx_scam_alert_reports_report_id
    ON scam_alert_reports (report_id);
