-- Phase 19: AI Tenant Model Settings, LangGraph Approval Workflows, and Hybrid Full-Text Index

CREATE TABLE IF NOT EXISTS ai_tenant_settings (
    tenant_id VARCHAR(100) PRIMARY KEY,
    chat_model VARCHAR(100) NOT NULL DEFAULT 'gpt-4o-mini',
    embedding_model VARCHAR(100) NOT NULL DEFAULT 'text-embedding-3-small',
    temperature DOUBLE PRECISION NOT NULL DEFAULT 0.2 CHECK (temperature >= 0.0 AND temperature <= 2.0),
    max_tokens INTEGER NOT NULL DEFAULT 2048 CHECK (max_tokens >= 128 AND max_tokens <= 32768),
    hybrid_search_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    hnsw_ef_search INTEGER NOT NULL DEFAULT 100 CHECK (hnsw_ef_search >= 10 AND hnsw_ef_search <= 400),
    require_human_approval BOOLEAN NOT NULL DEFAULT TRUE,
    monthly_token_budget INTEGER NOT NULL DEFAULT 2000000 CHECK (monthly_token_budget >= 1000),
    system_prompt TEXT,
    updated_by VARCHAR(100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS ai_workflow_executions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id VARCHAR(100) NOT NULL,
    user_id VARCHAR(100) NOT NULL,
    workflow_type VARCHAR(100) NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'PENDING_APPROVAL',
    requires_approval BOOLEAN NOT NULL DEFAULT TRUE,
    input_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    analysis_summary TEXT,
    proposed_actions JSONB NOT NULL DEFAULT '[]'::jsonb,
    execution_result JSONB NOT NULL DEFAULT '{}'::jsonb,
    approved_by VARCHAR(100),
    decision_comment VARCHAR(1000),
    decided_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_workflow_executions_tenant_status
    ON ai_workflow_executions(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_ai_workflow_executions_created
    ON ai_workflow_executions(created_at DESC);

ALTER TABLE ai_tenant_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_tenant_settings FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS ai_tenant_settings_access ON ai_tenant_settings;
CREATE POLICY ai_tenant_settings_access ON ai_tenant_settings
    FOR ALL
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')
    )
    WITH CHECK (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')
    );

ALTER TABLE ai_workflow_executions ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_workflow_executions FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS ai_workflow_executions_access ON ai_workflow_executions;
CREATE POLICY ai_workflow_executions_access ON ai_workflow_executions
    FOR ALL
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')
    )
    WITH CHECK (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')
    );

DO $$
BEGIN
    IF to_regclass('public.document_chunks') IS NOT NULL THEN
        EXECUTE 'CREATE INDEX IF NOT EXISTS ix_chunks_text_tsvector ON document_chunks USING GIN (to_tsvector(''english'', text))';
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON ai_tenant_settings, ai_workflow_executions TO retail_app_user;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON ai_tenant_settings, ai_workflow_executions TO retail_auditor;
    END IF;
END $$;
