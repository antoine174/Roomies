-- liquibase formatted sql
-- changeset team:11

CREATE TABLE moderation_audit_logs (
    id BIGSERIAL PRIMARY KEY,
    admin_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    action_type VARCHAR(50) NOT NULL,
    target_entity_type VARCHAR(30) NOT NULL,
    target_entity_id BIGINT NOT NULL,
    alert_id BIGINT REFERENCES scam_alerts(id) ON DELETE RESTRICT,
    reason TEXT NOT NULL,
    metadata_json JSONB,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_moderation_audit_logs_admin_id
    ON moderation_audit_logs (admin_id);

CREATE INDEX idx_moderation_audit_logs_alert_id
    ON moderation_audit_logs (alert_id);

CREATE INDEX idx_moderation_audit_logs_created_at
    ON moderation_audit_logs (created_at);

-- changeset team:12 splitStatements:false
CREATE FUNCTION prevent_moderation_audit_log_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'moderation_audit_logs is append-only';
END;
$$;

CREATE TRIGGER trg_moderation_audit_logs_append_only
BEFORE UPDATE OR DELETE ON moderation_audit_logs
FOR EACH ROW
EXECUTE FUNCTION prevent_moderation_audit_log_mutation();
