-- A selected store context is not itself an assignment grant. Bind store-scoped
-- AI rows to the authenticated user's active assignment as a second DB boundary.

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

DROP POLICY IF EXISTS ai_kpi_snapshots_store_scope ON ai_kpi_snapshots;
CREATE POLICY ai_kpi_snapshots_store_scope ON ai_kpi_snapshots FOR ALL
USING (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_kpi_snapshots.tenant_id AND usa.store_id = ai_kpi_snapshots.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
)
WITH CHECK (
    tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    AND EXISTS (SELECT 1 FROM user_store_assignments usa
        WHERE usa.user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
          AND usa.tenant_id = ai_kpi_snapshots.tenant_id AND usa.store_id = ai_kpi_snapshots.store_id
          AND usa.is_active = true AND (usa.valid_to IS NULL OR usa.valid_to > CURRENT_TIMESTAMP))
);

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
