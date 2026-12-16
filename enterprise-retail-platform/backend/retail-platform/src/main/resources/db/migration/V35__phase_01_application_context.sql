-- Phase 01 - Application Context: OAuth2 client registration and scopes
-- Version: 1.0.0
-- Description: Application/client registration tables for OAuth2 scoped access,
-- plus tenant-isolated scope catalog and client-scope grants.

-- ============================================================================
-- OAUTH2 CLIENTS (application registrations)
-- ============================================================================

CREATE TABLE oauth_clients (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    client_id VARCHAR(100) NOT NULL UNIQUE,
    client_secret VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'REVOKED')),
    is_system BOOLEAN NOT NULL DEFAULT false,
    redirect_uris JSONB NOT NULL DEFAULT '[]',
    grant_types JSONB NOT NULL DEFAULT '["client_credentials"]',
    scopes JSONB NOT NULL DEFAULT '[]',
    access_token_validity_seconds INTEGER NOT NULL DEFAULT 3600,
    refresh_token_validity_seconds INTEGER NOT NULL DEFAULT 604800,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX idx_oauth_clients_tenant ON oauth_clients(tenant_id);
CREATE INDEX idx_oauth_clients_client_id ON oauth_clients(client_id);
CREATE INDEX idx_oauth_clients_status ON oauth_clients(status);

-- ============================================================================
-- OAUTH2 SCOPES (scoped access catalog, platform-wide or tenant-scoped)
-- ============================================================================

CREATE TABLE oauth_scopes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID REFERENCES tenants(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_system BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_oauth_scopes_tenant ON oauth_scopes(tenant_id);
CREATE INDEX idx_oauth_scopes_code ON oauth_scopes(code);

-- ============================================================================
-- CLIENT -> SCOPE GRANTS (many-to-many)
-- ============================================================================

CREATE TABLE oauth_client_scopes (
    client_id UUID NOT NULL REFERENCES oauth_clients(id) ON DELETE CASCADE,
    scope_id UUID NOT NULL REFERENCES oauth_scopes(id) ON DELETE CASCADE,
    granted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (client_id, scope_id)
);

CREATE INDEX idx_oauth_client_scopes_scope ON oauth_client_scopes(scope_id);

-- ============================================================================
-- ROW LEVEL SECURITY
-- ============================================================================

ALTER TABLE oauth_clients ENABLE ROW LEVEL SECURITY;
ALTER TABLE oauth_scopes ENABLE ROW LEVEL SECURITY;
ALTER TABLE oauth_client_scopes ENABLE ROW LEVEL SECURITY;

CREATE POLICY oauth_clients_tenant ON oauth_clients
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

CREATE POLICY oauth_scopes_tenant ON oauth_scopes
    USING (tenant_id IS NULL OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

CREATE POLICY oauth_client_scopes_tenant ON oauth_client_scopes
    USING (client_id IN (
        SELECT id FROM oauth_clients
        WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    ));

-- ============================================================================
-- SEED DEFAULT SCOPES
-- ============================================================================

INSERT INTO oauth_scopes (code, name, description, is_system) VALUES
    ('openid', 'OpenID Connect', 'OpenID Connect authentication scope', true),
    ('profile', 'Profile', 'Access to user profile information', true),
    ('email', 'Email', 'Access to user email address', true),
    ('offline_access', 'Offline Access', 'Request refresh tokens', true),
    ('retail:read', 'Retail Read', 'Read access to retail platform resources', true),
    ('retail:write', 'Retail Write', 'Write access to retail platform resources', true)
ON CONFLICT (code) DO NOTHING;

-- ============================================================================
-- GRANTS
-- ============================================================================

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON oauth_clients, oauth_scopes, oauth_client_scopes TO retail_app_user;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON oauth_clients, oauth_scopes, oauth_client_scopes TO retail_auditor;
    END IF;
END $$;
