-- Phase 14: Multi-Tenant Feature Flag Infrastructure
-- Server-side default-off feature flags with per-tenant overrides and strict RLS.

CREATE TABLE IF NOT EXISTS feature_flags (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    flag_key VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    category VARCHAR(50) NOT NULL DEFAULT 'PLATFORM',
    default_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    rollout_percentage INTEGER NOT NULL DEFAULT 0 CHECK (rollout_percentage >= 0 AND rollout_percentage <= 100),
    environment_scope VARCHAR(50) NOT NULL DEFAULT 'ALL',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tenant_feature_flags (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    flag_id UUID NOT NULL REFERENCES feature_flags(id) ON DELETE CASCADE,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    rollout_percentage INTEGER CHECK (rollout_percentage IS NULL OR (rollout_percentage >= 0 AND rollout_percentage <= 100)),
    updated_by UUID REFERENCES users(id) ON DELETE SET NULL,
    reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_tenant_feature_flags_tenant_flag UNIQUE (tenant_id, flag_id)
);

CREATE INDEX IF NOT EXISTS idx_feature_flags_key ON feature_flags(flag_key);
CREATE INDEX IF NOT EXISTS idx_feature_flags_category ON feature_flags(category);
CREATE INDEX IF NOT EXISTS idx_tenant_feature_flags_tenant ON tenant_feature_flags(tenant_id);
CREATE INDEX IF NOT EXISTS idx_tenant_feature_flags_flag ON tenant_feature_flags(flag_id);

ALTER TABLE feature_flags ENABLE ROW LEVEL SECURITY;
ALTER TABLE feature_flags FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS feature_flags_read ON feature_flags;
CREATE POLICY feature_flags_read ON feature_flags
    FOR SELECT
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR NULLIF(current_setting('app.current_tenant_id', true), '') IS NOT NULL
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
    );

DROP POLICY IF EXISTS feature_flags_manage ON feature_flags;
CREATE POLICY feature_flags_manage ON feature_flags
    FOR ALL
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
    )
    WITH CHECK (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
    );

ALTER TABLE tenant_feature_flags ENABLE ROW LEVEL SECURITY;
ALTER TABLE tenant_feature_flags FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_feature_flags_access ON tenant_feature_flags;
CREATE POLICY tenant_feature_flags_access ON tenant_feature_flags
    FOR ALL
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    )
    WITH CHECK (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- Default-off global feature flags
INSERT INTO feature_flags (flag_key, name, description, category, default_enabled, rollout_percentage, environment_scope) VALUES
    ('ai.langgraph.workflows', 'LangGraph Multi-Step Workflows', 'Enable stateful multi-step AI agent workflows with human approval gates', 'AI', FALSE, 0, 'ALL'),
    ('ai.hybrid.retrieval', 'Hybrid Vector + Full-Text Retrieval', 'Enable reciprocal rank fusion across pgvector HNSW and PostgreSQL full-text search', 'AI', FALSE, 0, 'ALL'),
    ('analytics.org_hierarchy_drilldown', 'Org-Scoped Executive Drilldown', 'Enable multi-store hierarchy analytics across country, region, legal entity, and store scopes', 'ANALYTICS', FALSE, 0, 'ALL'),
    ('billing.auto_dunning', 'Automated Subscription Dunning', 'Enable scheduled grace-period and dunning retry enforcement for past-due subscriptions', 'BILLING', FALSE, 0, 'ALL'),
    ('storefront.live_inventory_sync', 'Storefront Real-Time Inventory', 'Enable live store-scoped inventory availability checks during Shopmart checkout', 'COMMERCE', FALSE, 0, 'ALL'),
    ('security.strict_waf_mode', 'Strict Edge Rate Limit & Payload Shield', 'Enable strict edge pattern inspection and zero-tolerance request quotas', 'SECURITY', FALSE, 0, 'ALL'),
    ('rollout.canary_ui_shell', 'Canary Admin Shell', 'Enable canary administrative navigation enhancements per tenant', 'PLATFORM', FALSE, 0, 'ALL')
ON CONFLICT (flag_key) DO NOTHING;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON feature_flags, tenant_feature_flags TO retail_app_user;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON feature_flags, tenant_feature_flags TO retail_auditor;
    END IF;
END $$;
