-- V37: Scope-to-role mapping table
-- Links OAuth2 scopes to roles for automatic scope granting

CREATE TABLE IF NOT EXISTS oauth_scope_role_mappings (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    client_id UUID NOT NULL REFERENCES oauth_clients(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    scope_code VARCHAR(100) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (client_id, role_id, scope_code)
);

CREATE INDEX IF NOT EXISTS idx_scope_role_mappings_client ON oauth_scope_role_mappings(client_id);
CREATE INDEX IF NOT EXISTS idx_scope_role_mappings_role ON oauth_scope_role_mappings(role_id);
CREATE INDEX IF NOT EXISTS idx_scope_role_mappings_tenant ON oauth_scope_role_mappings(tenant_id);

-- PKCE enforcement configuration
CREATE TABLE IF NOT EXISTS oauth_pkce_config (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    client_id UUID NOT NULL REFERENCES oauth_clients(id) ON DELETE CASCADE,
    enforce_pkce BOOLEAN NOT NULL DEFAULT true,
    allowed_code_challenge_methods TEXT[] NOT NULL DEFAULT ARRAY['S256'],
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (client_id)
);

CREATE INDEX IF NOT EXISTS idx_pkce_config_client ON oauth_pkce_config(client_id);
CREATE INDEX IF NOT EXISTS idx_pkce_config_tenant ON oauth_pkce_config(tenant_id);

-- Device authorization grant support (RFC 8628)
CREATE TABLE IF NOT EXISTS oauth_device_codes (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    client_id UUID NOT NULL REFERENCES oauth_clients(id) ON DELETE CASCADE,
    device_code VARCHAR(255) NOT NULL UNIQUE,
    user_code VARCHAR(10) NOT NULL UNIQUE,
    scope_codes TEXT[] NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, AUTHORIZED, DENIED, EXPIRED, USED
    expires_at TIMESTAMPTZ NOT NULL,
    interval_seconds INTEGER NOT NULL DEFAULT 5,
    authorized_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_device_codes_client ON oauth_device_codes(client_id);
CREATE INDEX IF NOT EXISTS idx_device_codes_device_code ON oauth_device_codes(device_code);
CREATE INDEX IF NOT EXISTS idx_device_codes_user_code ON oauth_device_codes(user_code);
CREATE INDEX IF NOT EXISTS idx_device_codes_expires ON oauth_device_codes(expires_at);

ALTER TABLE oauth_scope_role_mappings ENABLE ROW LEVEL SECURITY;
ALTER TABLE oauth_pkce_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE oauth_device_codes ENABLE ROW LEVEL SECURITY;

CREATE POLICY scope_role_mappings_tenant ON oauth_scope_role_mappings
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
CREATE POLICY pkce_config_tenant ON oauth_pkce_config
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
CREATE POLICY device_codes_tenant ON oauth_device_codes
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

ALTER TABLE oauth_scope_role_mappings FORCE ROW LEVEL SECURITY;
ALTER TABLE oauth_pkce_config FORCE ROW LEVEL SECURITY;
ALTER TABLE oauth_device_codes FORCE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON oauth_scope_role_mappings, oauth_pkce_config, oauth_device_codes TO retail_app_user;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON oauth_scope_role_mappings, oauth_pkce_config, oauth_device_codes TO retail_auditor;
    END IF;
END $$;