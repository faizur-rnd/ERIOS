-- Fail-closed AI scope until a product owner approves tenant-wide and cross-store
-- visibility rules. Records without a concrete store/document assignment remain hidden.

DROP POLICY IF EXISTS ai_documents_tenant_isolation ON ai_documents;
CREATE POLICY ai_documents_store_scope ON ai_documents
    FOR ALL
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    )
    WITH CHECK (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
    );

DROP POLICY IF EXISTS ai_document_chunks_tenant_isolation ON ai_document_chunks;
CREATE POLICY ai_document_chunks_parent_scope ON ai_document_chunks
    FOR ALL
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND EXISTS (
            SELECT 1
            FROM ai_documents d
            WHERE d.id = ai_document_chunks.document_id
              AND d.tenant_id = ai_document_chunks.tenant_id
              AND d.store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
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
        )
    );

DROP POLICY IF EXISTS ai_embedding_jobs_tenant_isolation ON ai_embedding_jobs;
CREATE POLICY ai_embedding_jobs_parent_scope ON ai_embedding_jobs
    FOR ALL
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND document_id IS NOT NULL
        AND EXISTS (
            SELECT 1 FROM ai_documents d
            WHERE d.id = ai_embedding_jobs.document_id
              AND d.tenant_id = ai_embedding_jobs.tenant_id
              AND d.store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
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
        )
    );

DROP POLICY IF EXISTS ai_store_tasks_tenant_isolation ON ai_store_tasks;
DROP POLICY IF EXISTS ai_store_tasks_store_access ON ai_store_tasks;
CREATE POLICY ai_store_tasks_store_scope ON ai_store_tasks
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid);

DROP POLICY IF EXISTS ai_store_shifts_tenant_isolation ON ai_store_shifts;
DROP POLICY IF EXISTS ai_store_shifts_store_access ON ai_store_shifts;
CREATE POLICY ai_store_shifts_store_scope ON ai_store_shifts
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid);

DROP POLICY IF EXISTS ai_reorder_recommendations_tenant_isolation ON ai_reorder_recommendations;
DROP POLICY IF EXISTS ai_reorder_recommendations_store_access ON ai_reorder_recommendations;
CREATE POLICY ai_reorder_recommendations_store_scope ON ai_reorder_recommendations
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid);

DROP POLICY IF EXISTS ai_transfer_recommendations_tenant_isolation ON ai_transfer_recommendations;
CREATE POLICY ai_transfer_recommendations_both_stores ON ai_transfer_recommendations
    FOR ALL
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

DROP POLICY IF EXISTS ai_forecasts_tenant_isolation ON ai_forecasts;
CREATE POLICY ai_forecasts_store_scope ON ai_forecasts
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid);

DROP POLICY IF EXISTS ai_forecast_models_tenant_isolation ON ai_forecast_models;
CREATE POLICY ai_forecast_models_store_scope ON ai_forecast_models
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid);

DROP POLICY IF EXISTS ai_search_queries_tenant_isolation ON ai_search_queries;
CREATE POLICY ai_search_queries_user_store_scope ON ai_search_queries
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
       AND user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
       AND user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid);

DROP POLICY IF EXISTS ai_kpi_snapshots_tenant_isolation ON ai_kpi_snapshots;
CREATE POLICY ai_kpi_snapshots_store_scope ON ai_kpi_snapshots
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
       AND store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid);
