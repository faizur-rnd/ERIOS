-- V38: Add correlation_id to audit_events for request tracing

ALTER TABLE audit_events ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);

CREATE INDEX IF NOT EXISTS idx_audit_events_correlation ON audit_events(correlation_id);

-- Backfill existing records with generated UUIDs (optional - for existing data)
-- UPDATE audit_events SET correlation_id = uuid_generate_v4() WHERE correlation_id IS NULL;

ALTER TABLE audit_events ENABLE ROW LEVEL SECURITY;

-- Ensure RLS policies still work
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON audit_events TO retail_app_user;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON audit_events TO retail_auditor;
    END IF;
END $$;