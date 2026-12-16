-- Enterprise Retail Intelligence Platform - Role Assignment Provenance Tracking
-- Version: 29.0.0
-- Description: Adds provenance tracking to user_roles to distinguish between
-- manual grants (preserved) and Keycloak-managed roles (synced/revoked).
-- This is the R8 Roles workstream - Manual Grant Preservation.

-- ============================================================================
-- USER_ROLES PROVENANCE TRACKING
-- ============================================================================

-- Add provenance column to track role assignment source
ALTER TABLE user_roles
    ADD COLUMN IF NOT EXISTS assignment_source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    ADD COLUMN IF NOT EXISTS last_synced_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS keycloak_role_code VARCHAR(100);

-- Add check constraint for valid assignment sources
ALTER TABLE user_roles
    ADD CONSTRAINT chk_user_roles_assignment_source
    CHECK (assignment_source IN ('MANUAL', 'KEYCLOAK', 'SYSTEM'));

-- Index for efficient sync operations
CREATE INDEX IF NOT EXISTS idx_user_roles_provenance
    ON user_roles(assignment_source, keycloak_role_code, user_id);

-- ============================================================================
-- ROLE ASSIGNMENT AUDIT LOG
-- ============================================================================

-- Table to audit role/permission changes for compliance
CREATE TABLE IF NOT EXISTS role_assignment_audit (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID REFERENCES roles(id) ON DELETE SET NULL,
    role_code VARCHAR(100), -- Store role code for audit even if role deleted
    scope_type VARCHAR(30) NOT NULL,
    scope_id UUID,
    action VARCHAR(20) NOT NULL, -- 'GRANTED', 'REVOKED', 'SYNCED', 'EXPIRED'
    assignment_source VARCHAR(20) NOT NULL, -- 'MANUAL', 'KEYCLOAK', 'SYSTEM'
    performed_by UUID REFERENCES users(id), -- NULL for system actions
    performed_at TIMESTAMPTZ DEFAULT NOW(),
    reason TEXT,
    previous_state JSONB,
    new_state JSONB
);

CREATE INDEX IF NOT EXISTS idx_role_assignment_audit_user
    ON role_assignment_audit(user_id, performed_at DESC);

CREATE INDEX IF NOT EXISTS idx_role_assignment_audit_role
    ON role_assignment_audit(role_id, performed_at DESC);

CREATE INDEX IF NOT EXISTS idx_role_assignment_audit_source
    ON role_assignment_audit(assignment_source, performed_at DESC);

-- ============================================================================
-- KEYCLOAK ROLE MAPPING CONFIGURATION
-- ============================================================================

-- Configuration table for Keycloak role -> Local role mapping
CREATE TABLE IF NOT EXISTS keycloak_role_mappings (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    keycloak_role_code VARCHAR(100) NOT NULL,
    keycloak_client_id VARCHAR(100), -- NULL for realm roles, client ID for client roles
    local_role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    scope_type VARCHAR(30) NOT NULL DEFAULT 'TENANT', -- PLATFORM, TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT
    is_active BOOLEAN DEFAULT true,
    priority INTEGER DEFAULT 100, -- Lower priority wins for conflicts
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (tenant_id, keycloak_role_code, keycloak_client_id)
);

CREATE INDEX IF NOT EXISTS idx_keycloak_role_mappings_tenant
    ON keycloak_role_mappings(tenant_id);

CREATE INDEX IF NOT EXISTS idx_keycloak_role_mappings_keycloak
    ON keycloak_role_mappings(keycloak_role_code, keycloak_client_id);

-- Trigger for updated_at
CREATE TRIGGER update_keycloak_role_mappings_updated_at
    BEFORE UPDATE ON keycloak_role_mappings
    FOR EACH ROW
    EXECUTE FUNCTION update_updated_at_column();

-- ============================================================================
-- UPDATE EXISTING USER_ROLES TO DEFAULT TO MANUAL
-- ============================================================================

-- All existing assignments are considered manual unless they match Keycloak mappings
-- This preserves existing grants during first sync
UPDATE user_roles
SET assignment_source = 'MANUAL'
WHERE assignment_source IS NULL OR assignment_source = '';

-- ============================================================================
-- RLS POLICIES FOR NEW TABLES
-- ============================================================================

-- role_assignment_audit: tenant isolation via user
ALTER TABLE role_assignment_audit ENABLE ROW LEVEL SECURITY;

CREATE POLICY role_assignment_audit_tenant_isolation ON role_assignment_audit
    USING (user_id IN (
        SELECT user_id FROM tenant_memberships
        WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    ));

-- keycloak_role_mappings: tenant isolation
ALTER TABLE keycloak_role_mappings ENABLE ROW LEVEL SECURITY;

CREATE POLICY keycloak_role_mappings_tenant_isolation ON keycloak_role_mappings
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- ============================================================================
-- FORCE RLS ON NEW TABLES
-- ============================================================================

ALTER TABLE role_assignment_audit FORCE ROW LEVEL SECURITY;
ALTER TABLE keycloak_role_mappings FORCE ROW LEVEL SECURITY;

-- ============================================================================
-- GRANTS FOR APPLICATION ROLES
-- ============================================================================

-- retail_app_user: Full DML on role_assignment_audit (read/write for audit trail)
GRANT SELECT, INSERT ON role_assignment_audit TO retail_app_user;

-- retail_app_user: Read/Write on keycloak_role_mappings (admin manages mappings)
GRANT SELECT, INSERT, UPDATE, DELETE ON keycloak_role_mappings TO retail_app_user;

-- retail_auditor: Read-only on both tables
GRANT SELECT ON role_assignment_audit TO retail_auditor;
GRANT SELECT ON keycloak_role_mappings TO retail_auditor;

-- ============================================================================
-- DEFAULT KEYCLOAK ROLE MAPPINGS (system-level templates)
-- ============================================================================

-- These are templates; actual mappings created per tenant with tenant_id
-- Insert sample mappings for common Keycloak roles
-- INSERT INTO keycloak_role_mappings (tenant_id, keycloak_role_code, keycloak_client_id, local_role_id, scope_type)
-- SELECT t.id, 'platform-admin', NULL, r.id, 'PLATFORM'
-- FROM tenants t, roles r
-- WHERE t.code = 'system' AND r.code = 'PLATFORM_SUPER_ADMIN' AND r.tenant_id = t.id
-- ON CONFLICT DO NOTHING;

-- ============================================================================
-- COMMENTS
-- ============================================================================

COMMENT ON COLUMN user_roles.assignment_source IS 'Provenance of role assignment: MANUAL (admin-granted, preserved), KEYCLOAK (synced from Keycloak, revocable), SYSTEM (system-created)';
COMMENT ON COLUMN user_roles.last_synced_at IS 'Timestamp of last successful Keycloak sync for this assignment';
COMMENT ON COLUMN user_roles.keycloak_role_code IS 'Keycloak role code this assignment was synced from (for revocation tracking)';

COMMENT ON TABLE role_assignment_audit IS 'Audit trail for all role assignment changes (grants, revocations, syncs)';
COMMENT ON TABLE keycloak_role_mappings IS 'Configuration mapping Keycloak realm/client roles to local roles with scope';