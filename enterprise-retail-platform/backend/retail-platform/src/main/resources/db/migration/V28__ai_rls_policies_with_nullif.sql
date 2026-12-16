-- AI Tables RLS Policies with NULLIF pattern and FORCE RLS enforcement
-- This migration adds proper RLS policies for all AI tables using the NULLIF pattern
-- for empty-string safety, consistent with V27 core table policies

-- ============================================================================
-- AI DOCUMENTS - Store-scoped with assignment validation
-- ============================================================================

DROP POLICY IF EXISTS ai_documents_tenant_isolation ON ai_documents;
DROP POLICY IF EXISTS ai_documents_store_scope ON ai_documents;
CREATE POLICY ai_documents_store_scope ON ai_documents FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_documents.tenant_id AND usa.store_id = ai_documents.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_documents.tenant_id AND usa.store_id = ai_documents.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
);

-- ============================================================================
-- AI DOCUMENT CHUNKS - Inherits document store scope
-- ============================================================================

DROP POLICY IF EXISTS ai_document_chunks_tenant_isolation ON ai_document_chunks;
DROP POLICY IF EXISTS ai_document_chunks_parent_scope ON ai_document_chunks;
CREATE POLICY ai_document_chunks_parent_scope ON ai_document_chunks FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND EXISTS (
        SELECT 1
        FROM ai_documents d
        WHERE d.id = ai_document_chunks.document_id
          AND d.tenant_id = ai_document_chunks.tenant_id
          AND d.store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
          AND EXISTS (SELECT 1 FROM user_store_assignments usa
              WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                AND usa.tenant_id = d.tenant_id AND usa.store_id = d.store_id
                AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND EXISTS (
        SELECT 1
        FROM ai_documents d
        WHERE d.id = ai_document_chunks.document_id
          AND d.tenant_id = ai_document_chunks.tenant_id
          AND d.store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
          AND EXISTS (SELECT 1 FROM user_store_assignments usa
              WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                AND usa.tenant_id = d.tenant_id AND usa.store_id = d.store_id
                AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
    )
);

-- ============================================================================
-- AI EMBEDDING JOBS - Inherits document store scope
-- ============================================================================

DROP POLICY IF EXISTS ai_embedding_jobs_tenant_isolation ON ai_embedding_jobs;
DROP POLICY IF EXISTS ai_embedding_jobs_parent_scope ON ai_embedding_jobs;
CREATE POLICY ai_embedding_jobs_parent_scope ON ai_embedding_jobs FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND document_id IS NOT NULL
    AND EXISTS (
        SELECT 1 FROM ai_documents d
        WHERE d.id = ai_embedding_jobs.document_id
          AND d.tenant_id = ai_embedding_jobs.tenant_id
          AND d.store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
          AND EXISTS (SELECT 1 FROM user_store_assignments usa
              WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                AND usa.tenant_id = d.tenant_id AND usa.store_id = d.store_id
                AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND document_id IS NOT NULL
    AND EXISTS (
        SELECT 1 FROM ai_documents d
        WHERE d.id = ai_embedding_jobs.document_id
          AND d.tenant_id = ai_embedding_jobs.tenant_id
          AND d.store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
          AND EXISTS (SELECT 1 FROM user_store_assignments usa
              WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                AND usa.tenant_id = d.tenant_id AND usa.store_id = d.store_id
                AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
    )
);

-- ============================================================================
-- AI SEARCH QUERIES - User + store scoped with assignment
-- ============================================================================

DROP POLICY IF EXISTS ai_search_queries_tenant_isolation ON ai_search_queries;
DROP POLICY IF EXISTS ai_search_queries_user_store_scope ON ai_search_queries;
CREATE POLICY ai_search_queries_user_store_scope ON ai_search_queries FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = ai_search_queries.user_id AND usa.tenant_id = ai_search_queries.tenant_id
          AND usa.store_id = ai_search_queries.store_id AND usa.is_active = true
          AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = ai_search_queries.user_id AND usa.tenant_id = ai_search_queries.tenant_id
          AND usa.store_id = ai_search_queries.store_id AND usa.is_active = true
          AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
);

-- ============================================================================
-- AI FORECASTS - Store-scoped with assignment
-- ============================================================================

DROP POLICY IF EXISTS ai_forecasts_tenant_isolation ON ai_forecasts;
DROP POLICY IF EXISTS ai_forecasts_store_scope ON ai_forecasts;
CREATE POLICY ai_forecasts_store_scope ON ai_forecasts FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_forecasts.tenant_id AND usa.store_id = ai_forecasts.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_forecasts.tenant_id AND usa.store_id = ai_forecasts.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
);

-- ============================================================================
-- AI FORECAST MODELS - Store-scoped with assignment
-- ============================================================================

DROP POLICY IF EXISTS ai_forecast_models_tenant_isolation ON ai_forecast_models;
DROP POLICY IF EXISTS ai_forecast_models_store_scope ON ai_forecast_models;
CREATE POLICY ai_forecast_models_store_scope ON ai_forecast_models FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_forecast_models.tenant_id AND usa.store_id = ai_forecast_models.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_forecast_models.tenant_id AND usa.store_id = ai_forecast_models.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
);

-- ============================================================================
-- AI REORDER RECOMMENDATIONS - Store-scoped with assignment
-- ============================================================================

DROP POLICY IF EXISTS ai_reorder_recommendations_tenant_isolation ON ai_reorder_recommendations;
DROP POLICY IF EXISTS ai_reorder_recommendations_store_scope ON ai_reorder_recommendations;
CREATE POLICY ai_reorder_recommendations_store_scope ON ai_reorder_recommendations FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_reorder_recommendations.tenant_id AND usa.store_id = ai_reorder_recommendations.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_reorder_recommendations.tenant_id AND usa.store_id = ai_reorder_recommendations.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
);

-- ============================================================================
-- AI TRANSFER RECOMMENDATIONS - Both source and target store access required
-- ============================================================================

DROP POLICY IF EXISTS ai_transfer_recommendations_tenant_isolation ON ai_transfer_recommendations;
DROP POLICY IF EXISTS ai_transfer_recommendations_both_stores ON ai_transfer_recommendations;
CREATE POLICY ai_transfer_recommendations_both_stores ON ai_transfer_recommendations FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND EXISTS (
        SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_transfer_recommendations.tenant_id
          AND usa.store_id = ai_transfer_recommendations.source_store_id
          AND usa.is_active = true
          AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)
    )
    AND EXISTS (
        SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_transfer_recommendations.tenant_id
          AND usa.store_id = ai_transfer_recommendations.target_store_id
          AND usa.is_active = true
          AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND EXISTS (
        SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_transfer_recommendations.tenant_id
          AND usa.store_id = ai_transfer_recommendations.source_store_id
          AND usa.is_active = true
          AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)
    )
    AND EXISTS (
        SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_transfer_recommendations.tenant_id
          AND usa.store_id = ai_transfer_recommendations.target_store_id
          AND usa.is_active = true
          AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)
    )
);

-- ============================================================================
-- AI SUPPLIER RISK SCORES - Tenant-scoped (suppliers are tenant-level)
-- ============================================================================

DROP POLICY IF EXISTS ai_supplier_risk_scores_tenant_isolation ON ai_supplier_risk_scores;
CREATE POLICY ai_supplier_risk_scores_tenant_scope ON ai_supplier_risk_scores FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PROCUREMENT%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%FINANCE%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%AUDITOR%'
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PROCUREMENT%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%FINANCE%'
    )
);

-- ============================================================================
-- AI PRICE PREDICTIONS - Tenant-scoped (procurement/admin roles)
-- ============================================================================

DROP POLICY IF EXISTS ai_price_predictions_tenant_isolation ON ai_price_predictions;
CREATE POLICY ai_price_predictions_tenant_scope ON ai_price_predictions FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PROCUREMENT%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%FINANCE%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%AUDITOR%'
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PROCUREMENT%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%FINANCE%'
    )
);

-- ============================================================================
-- AI KPI SNAPSHOTS - Store/region/country/legal_entity scoped with assignment
-- ============================================================================

DROP POLICY IF EXISTS ai_kpi_snapshots_tenant_isolation ON ai_kpi_snapshots;
DROP POLICY IF EXISTS ai_kpi_snapshots_store_scope ON ai_kpi_snapshots;
CREATE POLICY ai_kpi_snapshots_multi_scope ON ai_kpi_snapshots FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        -- Store-scoped access
        (store_id IS NOT NULL AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
            AND EXISTS (SELECT 1 FROM user_store_assignments usa
                WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                  AND usa.tenant_id = ai_kpi_snapshots.tenant_id AND usa.store_id = ai_kpi_snapshots.store_id
                  AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)))
        -- Region-scoped access
        OR (region_id IS NOT NULL AND region_id = NULLIF(current_setting('app.current_region_id', true), '')::uuid
            AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%')
        -- Country-scoped access
        OR (country_id IS NOT NULL AND country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
            AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%')
        -- Legal entity-scoped access
        OR (legal_entity_id IS NOT NULL AND legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
            AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%')
        -- Tenant-wide admin access
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%AUDITOR%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ANALYST%'
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        (store_id IS NOT NULL AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
            AND EXISTS (SELECT 1 FROM user_store_assignments usa
                WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                  AND usa.tenant_id = ai_kpi_snapshots.tenant_id AND usa.store_id = ai_kpi_snapshots.store_id
                  AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)))
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
    )
);

-- ============================================================================
-- AI EXECUTIVE ALERTS - Tenant-scoped with role-based access
-- ============================================================================

DROP POLICY IF EXISTS ai_executive_alerts_tenant_isolation ON ai_executive_alerts;
CREATE POLICY ai_executive_alerts_tenant_scope ON ai_executive_alerts FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        -- Users see alerts for their assigned store
        (store_id IS NOT NULL AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
            AND EXISTS (SELECT 1 FROM user_store_assignments usa
                WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                  AND usa.tenant_id = ai_executive_alerts.tenant_id AND usa.store_id = ai_executive_alerts.store_id
                  AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)))
        -- Assigned user sees their alerts
        OR assigned_to = NULLIF(current_setting('app.current_user_id', true), '')::uuid
        -- Admin/Auditor/Analyst see all
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%AUDITOR%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ANALYST%'
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
);

-- ============================================================================
-- AI STORE TASKS - Store-scoped with assignment
-- ============================================================================

DROP POLICY IF EXISTS ai_store_tasks_tenant_isolation ON ai_store_tasks;
DROP POLICY IF EXISTS ai_store_tasks_store_scope ON ai_store_tasks;
CREATE POLICY ai_store_tasks_store_scope ON ai_store_tasks FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_store_tasks.tenant_id AND usa.store_id = ai_store_tasks.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_store_tasks.tenant_id AND usa.store_id = ai_store_tasks.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
);

-- ============================================================================
-- AI STORE SHIFTS - Store-scoped with assignment
-- ============================================================================

DROP POLICY IF EXISTS ai_store_shifts_tenant_isolation ON ai_store_shifts;
DROP POLICY IF EXISTS ai_store_shifts_store_scope ON ai_store_shifts;
CREATE POLICY ai_store_shifts_store_scope ON ai_store_shifts FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_store_shifts.tenant_id AND usa.store_id = ai_store_shifts.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_store_shifts.tenant_id AND usa.store_id = ai_store_shifts.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
);

-- ============================================================================
-- AI AGENTS - Tenant-scoped, optionally store-scoped
-- ============================================================================

DROP POLICY IF EXISTS ai_agents_tenant_isolation ON ai_agents;
CREATE POLICY ai_agents_tenant_scope ON ai_agents FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        -- If agent is store-scoped, user must have assignment
        (store_id IS NULL)
        OR (store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
            AND EXISTS (SELECT 1 FROM user_store_assignments usa
                WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                  AND usa.tenant_id = ai_agents.tenant_id AND usa.store_id = ai_agents.store_id
                  AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)))
        -- Admin can see all agents
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
);

-- ============================================================================
-- AI AGENT RUNS - Tenant-scoped, optionally store-scoped
-- ============================================================================

DROP POLICY IF EXISTS ai_agent_runs_tenant_isolation ON ai_agent_runs;
CREATE POLICY ai_agent_runs_tenant_scope ON ai_agent_runs FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        -- If run is store-scoped, user must have assignment
        (store_id IS NULL)
        OR (store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
            AND EXISTS (SELECT 1 FROM user_store_assignments usa
                WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                  AND usa.tenant_id = ai_agent_runs.tenant_id AND usa.store_id = ai_agent_runs.store_id
                  AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)))
        -- Admin can see all runs
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
);

-- ============================================================================
-- AI INTEGRATIONS - Tenant-scoped, optionally store-scoped
-- ============================================================================

DROP POLICY IF EXISTS ai_integrations_tenant_isolation ON ai_integrations;
CREATE POLICY ai_integrations_tenant_scope ON ai_integrations FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND (
        -- If integration is store-scoped, user must have assignment
        (store_id IS NULL)
        OR (store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
            AND EXISTS (SELECT 1 FROM user_store_assignments usa
                WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                  AND usa.tenant_id = ai_integrations.tenant_id AND usa.store_id = ai_integrations.store_id
                  AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP)))
        -- Admin can see all integrations
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%INTEGRATION%'
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
);

-- ============================================================================
-- AI INTEGRATION SYNC LOGS - Tenant-scoped, inherits integration scope
-- ============================================================================

DROP POLICY IF EXISTS ai_integration_sync_logs_tenant_isolation ON ai_integration_sync_logs;
CREATE POLICY ai_integration_sync_logs_tenant_scope ON ai_integration_sync_logs FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND EXISTS (
        SELECT 1 FROM ai_integrations i
        WHERE i.id = ai_integration_sync_logs.integration_id
          AND i.tenant_id = ai_integration_sync_logs.tenant_id
          AND (
              i.store_id IS NULL
              OR i.store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
              OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
          )
    )
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
);

-- ============================================================================
-- FORCE ROW LEVEL SECURITY ON ALL AI TABLES
-- ============================================================================

ALTER TABLE ai_documents FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_document_chunks FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_embedding_jobs FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_search_queries FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_forecasts FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_forecast_models FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_reorder_recommendations FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_transfer_recommendations FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_supplier_risk_scores FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_price_predictions FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_kpi_snapshots FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_executive_alerts FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_store_tasks FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_store_shifts FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_agents FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_agent_runs FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_integrations FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_integration_sync_logs FORCE ROW LEVEL SECURITY;

-- ============================================================================
-- VERIFICATION QUERIES (for test evidence)
-- ============================================================================

-- SELECT schemaname, tablename, rowsecurity, forcerowsecurity
-- FROM pg_tables WHERE schemaname = 'public' AND tablename LIKE 'ai_%'
-- ORDER BY tablename;

-- SELECT polname, polrelid::regclass, polcmd, polqual, polwithcheck
-- FROM pg_policy WHERE polrelid IN (
--     SELECT oid FROM pg_class WHERE relname LIKE 'ai_%'
-- ) ORDER BY polrelid::regclass, polname;
