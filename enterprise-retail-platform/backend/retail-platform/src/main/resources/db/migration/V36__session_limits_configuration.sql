-- V36: Session limits configuration

CREATE TABLE IF NOT EXISTS session_limits (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    max_concurrent_sessions INTEGER NOT NULL DEFAULT 5,
    max_session_duration_hours INTEGER NOT NULL DEFAULT 720, -- 30 days
    max_idle_duration_hours INTEGER NOT NULL DEFAULT 168, -- 7 days
    require_mfa_for_new_devices BOOLEAN NOT NULL DEFAULT false,
    allowed_countries TEXT[], -- ISO country codes, empty = all
    blocked_countries TEXT[], -- ISO country codes
    device_trust_required BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id)
);

CREATE INDEX IF NOT EXISTS idx_session_limits_tenant ON session_limits(tenant_id);

-- Device trust scoring table
CREATE TABLE IF NOT EXISTS device_trust (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_fingerprint VARCHAR(255) NOT NULL,
    device_name VARCHAR(255),
    trust_score DECIMAL(3,2) NOT NULL DEFAULT 0.50, -- 0.00 to 1.00
    is_trusted BOOLEAN NOT NULL DEFAULT false,
    first_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_location VARCHAR(255),
    user_agent TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, user_id, device_fingerprint)
);

CREATE INDEX IF NOT EXISTS idx_device_trust_tenant_user ON device_trust(tenant_id, user_id);
CREATE INDEX IF NOT EXISTS idx_device_trust_fingerprint ON device_trust(device_fingerprint);

-- Session tracking for concurrent session limits
CREATE TABLE IF NOT EXISTS active_sessions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_trust_id UUID REFERENCES device_trust(id) ON DELETE SET NULL,
    refresh_token_hash VARCHAR(255) NOT NULL,
    ip_address VARCHAR(45),
    user_agent TEXT,
    location VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_accessed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    revoked_reason VARCHAR(100)
);

CREATE INDEX IF NOT EXISTS idx_active_sessions_user ON active_sessions(user_id);
CREATE INDEX IF NOT EXISTS idx_active_sessions_tenant ON active_sessions(tenant_id);
CREATE INDEX IF NOT EXISTS idx_active_sessions_token ON active_sessions(refresh_token_hash);
CREATE INDEX IF NOT EXISTS idx_active_sessions_expires ON active_sessions(expires_at);

-- Default session limits for existing tenants
INSERT INTO session_limits (tenant_id, max_concurrent_sessions, max_session_duration_hours, max_idle_duration_hours)
SELECT t.id, 5, 720, 168
FROM tenants t
WHERE NOT EXISTS (
    SELECT 1 FROM session_limits WHERE session_limits.tenant_id = t.id
);

ALTER TABLE session_limits ENABLE ROW LEVEL SECURITY;
ALTER TABLE device_trust ENABLE ROW LEVEL SECURITY;
ALTER TABLE active_sessions ENABLE ROW LEVEL SECURITY;

CREATE POLICY session_limits_tenant ON session_limits
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
CREATE POLICY device_trust_tenant ON device_trust
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
CREATE POLICY active_sessions_tenant ON active_sessions
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

ALTER TABLE session_limits FORCE ROW LEVEL SECURITY;
ALTER TABLE device_trust FORCE ROW LEVEL SECURITY;
ALTER TABLE active_sessions FORCE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON session_limits, device_trust, active_sessions TO retail_app_user;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON session_limits, device_trust, active_sessions TO retail_auditor;
    END IF;
END $$;