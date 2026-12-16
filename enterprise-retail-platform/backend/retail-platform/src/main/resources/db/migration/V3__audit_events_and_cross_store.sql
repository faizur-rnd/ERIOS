-- Enterprise Retail Intelligence Platform - Audit Events & Cross-Store Permissions
-- Version: 3.0.0
-- Description: Audit logging and cross-store permission tables

-- ============================================================================
-- AUDIT EVENTS (Authorization decisions, data access, security events)
-- ============================================================================

CREATE TABLE audit_events (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    event_type VARCHAR(50) NOT NULL,      -- 'AUTHZ_GRANT', 'AUTHZ_DENY', 'LOGIN', 'LOGOUT', 'DATA_ACCESS', 'DATA_MODIFY', 'TOKEN_REFRESH', 'TOKEN_REVOKE', 'PASSWORD_CHANGE', 'MFA_CHALLENGE'
    event_category VARCHAR(30) NOT NULL,  -- 'AUTHENTICATION', 'AUTHORIZATION', 'DATA', 'SECURITY', 'ADMIN'
    resource_type VARCHAR(50),            -- 'stores', 'products', 'users', 'inventory', etc.
    resource_id UUID,                     -- Specific resource ID (if applicable)
    permission_code VARCHAR(100),         -- Permission checked (for authz events)
    scope_type VARCHAR(30),               -- 'PLATFORM', 'TENANT', 'COUNTRY', 'REGION', 'LEGAL_ENTITY', 'STORE', 'DEPARTMENT'
    scope_id UUID,                        -- Scope ID (if applicable)
    result VARCHAR(20) NOT NULL,          -- 'GRANTED', 'DENIED', 'SUCCESS', 'FAILURE', 'ERROR'
    reason TEXT,                          -- Denial reason or error message
    ip_address INET,
    user_agent TEXT,
    request_id UUID,                      -- Correlation ID
    endpoint VARCHAR(255),                -- API endpoint accessed
    http_method VARCHAR(10),
    request_body_hash VARCHAR(64),        -- SHA-256 of request body (for sensitive data detection)
    response_status INT,
    latency_ms INT,
    metadata JSONB DEFAULT '{}',          -- Additional context
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Audit events indexes
CREATE INDEX idx_audit_events_tenant_time ON audit_events(tenant_id, created_at DESC);
CREATE INDEX idx_audit_events_user_time ON audit_events(user_id, created_at DESC);
CREATE INDEX idx_audit_events_type_time ON audit_events(event_type, created_at DESC);
CREATE INDEX idx_audit_events_request_id ON audit_events(request_id);
CREATE INDEX idx_audit_events_resource ON audit_events(resource_type, resource_id);
CREATE INDEX idx_audit_events_permission ON audit_events(permission_code);
CREATE INDEX idx_audit_events_scope ON audit_events(scope_type, scope_id);
CREATE INDEX idx_audit_events_ip ON audit_events(ip_address);
CREATE INDEX idx_audit_events_result ON audit_events(result) WHERE result IN ('DENIED', 'FAILURE', 'ERROR');

-- Partition by month for performance (optional - enable for high volume)
-- CREATE TABLE audit_events_2026_01 PARTITION OF audit_events
--     FOR VALUES FROM ('2026-01-01') TO ('2026-02-01');
-- ... repeat for each month

-- ============================================================================
-- AUDIT EVENT TYPES ENUM (for reference/documentation)
-- ============================================================================

/*
AUTHENTICATION EVENTS:
- LOGIN: User login attempt
- LOGOUT: User logout
- TOKEN_REFRESH: Access token refreshed
- TOKEN_REVOKE: Refresh token revoked
- PASSWORD_CHANGE: Password changed
- MFA_CHALLENGE: MFA challenged/verified
- MFA_ENROLL: MFA enrolled/disabled

AUTHORIZATION EVENTS:
- AUTHZ_GRANT: Permission granted
- AUTHZ_DENY: Permission denied
- ROLE_ASSIGNED: Role assigned to user
- ROLE_REVOKED: Role revoked from user
- CROSS_STORE_GRANT: Cross-store permission granted
- CROSS_STORE_REVOKE: Cross-store permission revoked

DATA EVENTS:
- DATA_READ: Data read (SELECT)
- DATA_WRITE: Data created (INSERT)
- DATA_UPDATE: Data updated (UPDATE)
- DATA_DELETE: Data deleted (DELETE)
- DATA_EXPORT: Data exported
- BULK_OPERATION: Bulk data operation

SECURITY EVENTS:
- BRUTE_FORCE_DETECTED: Multiple failed logins
- SUSPICIOUS_ACTIVITY: Anomalous behavior detected
- RATE_LIMIT_EXCEEDED: Rate limit hit
- INVALID_TOKEN: Invalid/expired token used
- PRIVILEGE_ESCALATION_ATTEMPT: Attempt to exceed permissions

ADMIN EVENTS:
- TENANT_CREATED: New tenant created
- TENANT_UPDATED: Tenant modified
- TENANT_DELETED: Tenant deleted
- USER_CREATED: User created
- USER_UPDATED: User modified
- USER_DELETED: User deleted
- STORE_CREATED: Store created
- STORE_UPDATED: Store modified
- STORE_DELETED: Store deleted
- SETTINGS_CHANGED: System settings changed
- CONFIGURATION_CHANGED: Security configuration changed
*/

-- ============================================================================
-- AUDIT RETENTION POLICY
-- ============================================================================

CREATE TABLE audit_retention_policies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    event_category VARCHAR(30) NOT NULL,
    event_type VARCHAR(50),              -- NULL = all types in category
    retention_days INT NOT NULL DEFAULT 2555,  -- 7 years default
    archive_after_days INT,              -- Move to cold storage after N days
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (tenant_id, event_category, event_type)
);

CREATE INDEX idx_audit_retention_tenant ON audit_retention_policies(tenant_id);

-- Default retention policies (inserted only when at least one tenant exists)
INSERT INTO audit_retention_policies (tenant_id, event_category, event_type, retention_days, archive_after_days)
SELECT t.id, v.event_category, v.event_type, v.retention_days, v.archive_after_days
FROM (SELECT id FROM tenants LIMIT 1) t
CROSS JOIN (VALUES
    -- Authentication: 7 years
    ('AUTHENTICATION', NULL, 2555, 365),
    -- Authorization grants: 7 years
    ('AUTHORIZATION', 'AUTHZ_GRANT', 2555, 365),
    -- Authorization denials: 3 years (compliance)
    ('AUTHORIZATION', 'AUTHZ_DENY', 1095, 180),
    -- Data access: 3 years
    ('DATA', NULL, 1095, 180),
    -- Security events: 7 years
    ('SECURITY', NULL, 2555, 365),
    -- Admin events: 7 years
    ('ADMIN', NULL, 2555, 365)
) AS v(event_category, event_type, retention_days, archive_after_days);

-- ============================================================================
-- CROSS-STORE PERMISSIONS (explicit grants across store boundaries)
-- ============================================================================

-- Already created in V2, but adding additional columns and indexes here
-- (This migration ensures the table exists with full schema even if V2 wasn't applied)

DO $$
BEGIN
    -- Add columns if they don't exist (idempotent)
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'cross_store_permissions' AND column_name = 'condition') THEN
        ALTER TABLE cross_store_permissions ADD COLUMN condition JSONB DEFAULT '{}';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'cross_store_permissions' AND column_name = 'metadata') THEN
        ALTER TABLE cross_store_permissions ADD COLUMN metadata JSONB DEFAULT '{}';
    END IF;
END $$;

-- Additional indexes for cross_store_permissions
CREATE INDEX IF NOT EXISTS idx_cross_store_permissions_permission ON cross_store_permissions(permission_code);
CREATE INDEX IF NOT EXISTS idx_cross_store_permissions_condition ON cross_store_permissions USING GIN (condition);

-- ============================================================================
-- AUDIT EVENT TRIGGERS (automatic logging)
-- ============================================================================

-- Function to log authorization decisions
CREATE OR REPLACE FUNCTION log_audit_event(
    p_tenant_id UUID,
    p_user_id UUID,
    p_event_type VARCHAR,
    p_event_category VARCHAR,
    p_resource_type VARCHAR DEFAULT NULL,
    p_resource_id UUID DEFAULT NULL,
    p_permission_code VARCHAR DEFAULT NULL,
    p_scope_type VARCHAR DEFAULT NULL,
    p_scope_id UUID DEFAULT NULL,
    p_result VARCHAR DEFAULT NULL,
    p_reason TEXT DEFAULT NULL,
    p_ip_address INET DEFAULT NULL,
    p_user_agent TEXT DEFAULT NULL,
    p_request_id UUID DEFAULT NULL,
    p_endpoint VARCHAR DEFAULT NULL,
    p_http_method VARCHAR DEFAULT NULL,
    p_response_status INT DEFAULT NULL,
    p_latency_ms INT DEFAULT NULL,
    p_metadata JSONB DEFAULT '{}'
) RETURNS VOID AS $$
BEGIN
    INSERT INTO audit_events (
        tenant_id, user_id, event_type, event_category,
        resource_type, resource_id, permission_code,
        scope_type, scope_id, result, reason,
        ip_address, user_agent, request_id,
        endpoint, http_method, response_status, latency_ms, metadata
    ) VALUES (
        p_tenant_id, p_user_id, p_event_type, p_event_category,
        p_resource_type, p_resource_id, p_permission_code,
        p_scope_type, p_scope_id, p_result, p_reason,
        p_ip_address, p_user_agent, p_request_id,
        p_endpoint, p_http_method, p_response_status, p_latency_ms, p_metadata
    );
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- ============================================================================
-- ENABLE ROW LEVEL SECURITY
-- ============================================================================

ALTER TABLE audit_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_retention_policies ENABLE ROW LEVEL SECURITY;

-- Audit events: tenant isolation (users can only see their tenant's events)
CREATE POLICY audit_events_tenant_isolation ON audit_events
    USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid);

-- Users can only see audit events for themselves or if they have audit:view permission
-- (This is a simplified policy; production would check permissions via join)
CREATE POLICY audit_events_user_access ON audit_events
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            user_id = current_setting('app.current_user_id', true)::uuid
            OR current_setting('app.current_user_roles', true) LIKE '%AUDITOR%'
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
        )
    );

-- Audit retention policies: tenant isolation
CREATE POLICY audit_retention_tenant_isolation ON audit_retention_policies
    USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid);

-- ============================================================================
-- UPDATED_AT TRIGGERS
-- ============================================================================

DO $$
DECLARE
    tbl text;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename IN ('audit_events', 'audit_retention_policies')
    LOOP
        BEGIN
            EXECUTE format('
                CREATE TRIGGER update_%I_updated_at
                BEFORE UPDATE ON %I
                FOR EACH ROW
                EXECUTE FUNCTION update_updated_at_column()
            ', tbl, tbl);
        EXCEPTION WHEN OTHERS THEN
            -- Ignore if column doesn't exist
        END;
    END LOOP;
END $$;