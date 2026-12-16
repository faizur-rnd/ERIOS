-- Enterprise Retail Intelligence Platform - AI Documents & Embeddings
-- Version: 5.0.0
-- Description: AI knowledge hub documents, embeddings, and vector search tables

-- ============================================================================
-- AI KNOWLEDGE HUB - DOCUMENTS
-- ============================================================================

CREATE TABLE ai_documents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    title VARCHAR(500) NOT NULL,
    content TEXT NOT NULL,
    content_hash VARCHAR(64) NOT NULL,  -- SHA-256 for deduplication
    source_type VARCHAR(30) NOT NULL,   -- 'MANUAL', 'UPLOAD', 'SCRAPED', 'INTEGRATION', 'GENERATED'
    source_url VARCHAR(1000),
    source_reference VARCHAR(500),      -- External document ID, file name, etc.
    mime_type VARCHAR(100),
    file_size BIGINT,
    language VARCHAR(10) DEFAULT 'en',
    category VARCHAR(100),              -- 'policy', 'procedure', 'faq', 'product_info', 'training', etc.
    tags JSONB DEFAULT '[]',            -- Searchable tags
    metadata JSONB DEFAULT '{}',        -- Flexible metadata
    status VARCHAR(20) DEFAULT 'DRAFT', -- 'DRAFT', 'PENDING_REVIEW', 'PUBLISHED', 'ARCHIVED', 'DELETED'
    version INT DEFAULT 1,
    previous_version_id UUID REFERENCES ai_documents(id),
    published_at TIMESTAMPTZ,
    published_by UUID REFERENCES users(id),
    expires_at TIMESTAMPTZ,
    access_level VARCHAR(20) DEFAULT 'TENANT',  -- 'TENANT', 'STORE', 'RESTRICTED'
    restricted_to_roles JSONB DEFAULT '[]',
    restricted_to_stores JSONB DEFAULT '[]',
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_documents_tenant ON ai_documents(tenant_id);
CREATE INDEX idx_ai_documents_store ON ai_documents(store_id);
CREATE INDEX idx_ai_documents_category ON ai_documents(category);
CREATE INDEX idx_ai_documents_status ON ai_documents(status) WHERE status IN ('PUBLISHED', 'PENDING_REVIEW');
CREATE INDEX idx_ai_documents_content_hash ON ai_documents(content_hash);
CREATE INDEX idx_ai_documents_tags ON ai_documents USING GIN (tags);
CREATE INDEX idx_ai_documents_metadata ON ai_documents USING GIN (metadata);
CREATE INDEX idx_ai_documents_created ON ai_documents(created_at DESC);
CREATE INDEX idx_ai_documents_published ON ai_documents(published_at DESC) WHERE published_at IS NOT NULL;

-- ============================================================================
-- AI KNOWLEDGE HUB - DOCUMENT CHUNKS (for RAG)
-- ============================================================================

CREATE TABLE ai_document_chunks (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    document_id UUID NOT NULL REFERENCES ai_documents(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    chunk_index INT NOT NULL,
    content TEXT NOT NULL,
    content_tokens INT,
    embedding vector(1536),  -- pgvector - dimension matches embedding model
    chunk_metadata JSONB DEFAULT '{}',  -- start_char, end_char, section_title, etc.
    created_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (document_id, chunk_index)
);

CREATE INDEX idx_ai_document_chunks_document ON ai_document_chunks(document_id);
CREATE INDEX idx_ai_document_chunks_tenant ON ai_document_chunks(tenant_id);

-- Vector similarity search index (HNSW for pgvector)
-- Note: Requires pgvector >= 0.5.0
CREATE INDEX IF NOT EXISTS idx_ai_document_chunks_embedding ON ai_document_chunks
    USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64);

-- Alternative IVFFlat index for larger datasets
-- CREATE INDEX IF NOT EXISTS idx_ai_document_chunks_embedding_ivf ON ai_document_chunks
--     USING ivfflat (embedding vector_cosine_ops)
--     WITH (lists = 100);

-- ============================================================================
-- AI KNOWLEDGE HUB - EMBEDDING JOBS (async processing)
-- ============================================================================

CREATE TABLE ai_embedding_jobs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    document_id UUID REFERENCES ai_documents(id) ON DELETE SET NULL,
    job_type VARCHAR(30) NOT NULL,  -- 'EMBED_DOCUMENT', 'RE_EMBED_DOCUMENT', 'BATCH_EMBED', 'DELETE_EMBEDDINGS'
    status VARCHAR(20) DEFAULT 'PENDING',  -- 'PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'CANCELLED'
    total_chunks INT DEFAULT 0,
    processed_chunks INT DEFAULT 0,
    failed_chunks INT DEFAULT 0,
    error_message TEXT,
    embedding_model VARCHAR(100),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_embedding_jobs_tenant ON ai_embedding_jobs(tenant_id);
CREATE INDEX idx_ai_embedding_jobs_document ON ai_embedding_jobs(document_id);
CREATE INDEX idx_ai_embedding_jobs_status ON ai_embedding_jobs(status) WHERE status IN ('PENDING', 'PROCESSING');

-- ============================================================================
-- AI KNOWLEDGE HUB - SEARCH QUERIES & ANALYTICS
-- ============================================================================

CREATE TABLE ai_search_queries (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    query_text TEXT NOT NULL,
    query_embedding vector(1536),
    results_count INT DEFAULT 0,
    top_result_score DECIMAL(5,4),
    clicked_result_ids JSONB DEFAULT '[]',
    search_type VARCHAR(20) DEFAULT 'SEMANTIC',  -- 'SEMANTIC', 'KEYWORD', 'HYBRID'
    filters_applied JSONB DEFAULT '{}',
    response_time_ms INT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_search_queries_tenant ON ai_search_queries(tenant_id);
CREATE INDEX idx_ai_search_queries_user ON ai_search_queries(user_id);
CREATE INDEX idx_ai_search_queries_created ON ai_search_queries(created_at DESC);

-- ============================================================================
-- DEMAND FORECASTING - FORECASTS
-- ============================================================================

CREATE TABLE ai_forecasts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    product_id UUID REFERENCES products(id) ON DELETE SET NULL,
    forecast_type VARCHAR(30) NOT NULL,  -- 'DEMAND', 'SALES', 'INVENTORY', 'REVENUE', 'TRAFFIC'
    model_name VARCHAR(100) NOT NULL,
    model_version VARCHAR(50),
    horizon_days INT NOT NULL,
    frequency VARCHAR(20) NOT NULL,  -- 'DAILY', 'WEEKLY', 'MONTHLY'
    forecast_start_date DATE NOT NULL,
    forecast_end_date DATE NOT NULL,
    predictions JSONB NOT NULL,  -- [{"date": "2026-01-01", "value": 100, "lower": 80, "upper": 120}, ...]
    metrics JSONB,  -- {"mae": 5.2, "mape": 0.12, "rmse": 8.1}
    parameters JSONB,  -- Model hyperparameters
    training_data_range JSONB,  -- {"start": "2025-01-01", "end": "2025-12-31"}
    status VARCHAR(20) DEFAULT 'GENERATED',  -- 'GENERATED', 'VALIDATED', 'APPROVED', 'ARCHIVED'
    generated_by UUID REFERENCES users(id),
    validated_by UUID REFERENCES users(id),
    approved_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_forecasts_tenant ON ai_forecasts(tenant_id);
CREATE INDEX idx_ai_forecasts_store ON ai_forecasts(store_id);
CREATE INDEX idx_ai_forecasts_product ON ai_forecasts(product_id);
CREATE INDEX idx_ai_forecasts_type_date ON ai_forecasts(forecast_type, forecast_start_date);
CREATE INDEX idx_ai_forecasts_status ON ai_forecasts(status);
CREATE INDEX idx_ai_forecasts_model ON ai_forecasts(model_name, model_version);

-- ============================================================================
-- DEMAND FORECASTING - MODEL REGISTRY
-- ============================================================================

CREATE TABLE ai_forecast_models (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    product_id UUID REFERENCES products(id) ON DELETE SET NULL,
    model_name VARCHAR(100) NOT NULL,
    model_version VARCHAR(50) NOT NULL,
    model_type VARCHAR(50) NOT NULL,  -- 'PROPHET', 'ARIMA', 'LSTM', 'XGBOOST', 'ENSEMBLE'
    model_artifact BYTEA,  -- Serialized model
    artifact_format VARCHAR(20),  -- 'PICKLE', 'JOBLIB', 'ONNX', 'PMML', 'CUSTOM'
    training_config JSONB,
    feature_columns JSONB,
    target_column VARCHAR(100),
    training_metrics JSONB,
    validation_metrics JSONB,
    training_data_hash VARCHAR(64),
    training_start_date DATE,
    training_end_date DATE,
    is_active BOOLEAN DEFAULT true,
    is_production BOOLEAN DEFAULT false,
    deployed_at TIMESTAMPTZ,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (tenant_id, store_id, product_id, model_name, model_version)
);

CREATE INDEX idx_ai_forecast_models_tenant ON ai_forecast_models(tenant_id);
CREATE INDEX idx_ai_forecast_models_store ON ai_forecast_models(store_id);
CREATE INDEX idx_ai_forecast_models_active ON ai_forecast_models(is_active) WHERE is_active = true;
CREATE INDEX idx_ai_forecast_models_production ON ai_forecast_models(is_production) WHERE is_production = true;

-- ============================================================================
-- SUPPLIERS (referenced by reorder recommendations, supplier performance, and V6 RLS)
-- ============================================================================

CREATE TABLE IF NOT EXISTS suppliers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    legal_entity_id UUID REFERENCES legal_entities(id) ON DELETE SET NULL,
    name VARCHAR(255) NOT NULL,
    code VARCHAR(100),
    contact_email VARCHAR(255),
    lead_time_days INT DEFAULT 7,
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_suppliers_tenant ON suppliers(tenant_id);
ALTER TABLE suppliers ENABLE ROW LEVEL SECURITY;

-- ============================================================================
-- INVENTORY INTELLIGENCE - REORDER RECOMMENDATIONS
-- ============================================================================

CREATE TABLE ai_reorder_recommendations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    current_stock INT NOT NULL,
    predicted_demand INT NOT NULL,
    reorder_point INT NOT NULL,
    safety_stock INT NOT NULL,
    recommended_order_qty INT NOT NULL,
    supplier_id UUID REFERENCES suppliers(id) ON DELETE SET NULL,
    lead_time_days INT,
    confidence_score DECIMAL(3,2),
    reasoning TEXT,
    model_name VARCHAR(100),
    model_version VARCHAR(50),
    status VARCHAR(20) DEFAULT 'PENDING',  -- 'PENDING', 'APPROVED', 'REJECTED', 'ORDERED', 'EXPIRED'
    approved_by UUID REFERENCES users(id),
    approved_at TIMESTAMPTZ,
    purchase_order_id UUID,  -- Reference to created PO
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_reorder_recommendations_tenant ON ai_reorder_recommendations(tenant_id);
CREATE INDEX idx_ai_reorder_recommendations_store ON ai_reorder_recommendations(store_id);
CREATE INDEX idx_ai_reorder_recommendations_product ON ai_reorder_recommendations(product_id);
CREATE INDEX idx_ai_reorder_recommendations_status ON ai_reorder_recommendations(status);
CREATE INDEX idx_ai_reorder_recommendations_expires ON ai_reorder_recommendations(expires_at) WHERE expires_at IS NOT NULL;

-- ============================================================================
-- INVENTORY INTELLIGENCE - TRANSFER RECOMMENDATIONS
-- ============================================================================

CREATE TABLE ai_transfer_recommendations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    source_store_id UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    target_store_id UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    source_current_stock INT NOT NULL,
    target_current_stock INT NOT NULL,
    source_predicted_demand INT,
    target_predicted_demand INT,
    recommended_transfer_qty INT NOT NULL,
    transfer_reason VARCHAR(50),  -- 'BALANCE', 'DEMAND_SPIKE', 'SEASONAL', 'EXPIRY_RISK', 'OPTIMIZATION'
    confidence_score DECIMAL(3,2),
    estimated_cost DECIMAL(10,2),
    estimated_revenue_impact DECIMAL(10,2),
    model_name VARCHAR(100),
    model_version VARCHAR(50),
    status VARCHAR(20) DEFAULT 'PENDING',  -- 'PENDING', 'APPROVED', 'REJECTED', 'EXECUTED', 'EXPIRED'
    approved_by UUID REFERENCES users(id),
    approved_at TIMESTAMPTZ,
    transfer_order_id UUID,  -- Reference to created transfer order
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_transfer_recommendations_tenant ON ai_transfer_recommendations(tenant_id);
CREATE INDEX idx_ai_transfer_recommendations_source ON ai_transfer_recommendations(source_store_id);
CREATE INDEX idx_ai_transfer_recommendations_target ON ai_transfer_recommendations(target_store_id);
CREATE INDEX idx_ai_transfer_recommendations_product ON ai_transfer_recommendations(product_id);
CREATE INDEX idx_ai_transfer_recommendations_status ON ai_transfer_recommendations(status);

-- ============================================================================
-- PROCUREMENT INTELLIGENCE - SUPPLIER RISK SCORES
-- ============================================================================

CREATE TABLE ai_supplier_risk_scores (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    supplier_id UUID NOT NULL REFERENCES suppliers(id) ON DELETE CASCADE,
    risk_score DECIMAL(3,2) NOT NULL,  -- 0.00 to 1.00 (higher = riskier)
    risk_level VARCHAR(20) NOT NULL,   -- 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL'
    risk_factors JSONB,  -- {"financial": 0.3, "delivery": 0.4, "quality": 0.2, "compliance": 0.1}
    financial_health_score DECIMAL(3,2),
    delivery_performance_score DECIMAL(3,2),
    quality_score DECIMAL(3,2),
    compliance_score DECIMAL(3,2),
    news_sentiment_score DECIMAL(3,2),
    last_incident_date DATE,
    model_name VARCHAR(100),
    model_version VARCHAR(50),
    calculated_at TIMESTAMPTZ DEFAULT NOW(),
    valid_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (tenant_id, supplier_id)
);

CREATE INDEX idx_ai_supplier_risk_tenant ON ai_supplier_risk_scores(tenant_id);
CREATE INDEX idx_ai_supplier_risk_supplier ON ai_supplier_risk_scores(supplier_id);
CREATE INDEX idx_ai_supplier_risk_level ON ai_supplier_risk_scores(risk_level);
CREATE INDEX idx_ai_supplier_risk_score ON ai_supplier_risk_scores(risk_score DESC);

-- ============================================================================
-- PROCUREMENT INTELLIGENCE - PRICE PREDICTIONS
-- ============================================================================

CREATE TABLE ai_price_predictions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    supplier_id UUID REFERENCES suppliers(id) ON DELETE SET NULL,
    current_price DECIMAL(10,4) NOT NULL,
    predicted_price DECIMAL(10,4) NOT NULL,
    price_change_pct DECIMAL(5,2),
    prediction_horizon_days INT NOT NULL,
    confidence_interval_lower DECIMAL(10,4),
    confidence_interval_upper DECIMAL(10,4),
    confidence_score DECIMAL(3,2),
    market_factors JSONB,  -- {"commodity_index": 1.2, "fx_rate": 0.85, "demand_surge": true}
    model_name VARCHAR(100),
    model_version VARCHAR(50),
    status VARCHAR(20) DEFAULT 'GENERATED',  -- 'GENERATED', 'VALIDATED', 'USED_IN_PO', 'EXPIRED'
    created_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ
);

CREATE INDEX idx_ai_price_predictions_tenant ON ai_price_predictions(tenant_id);
CREATE INDEX idx_ai_price_predictions_product ON ai_price_predictions(product_id);
CREATE INDEX idx_ai_price_predictions_supplier ON ai_price_predictions(supplier_id);
CREATE INDEX idx_ai_price_predictions_status ON ai_price_predictions(status);
CREATE INDEX idx_ai_price_predictions_expires ON ai_price_predictions(expires_at) WHERE expires_at IS NOT NULL;

-- ============================================================================
-- EXECUTIVE INTELLIGENCE - KPI SNAPSHOTS
-- ============================================================================

CREATE TABLE ai_kpi_snapshots (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    region_id UUID REFERENCES regions(id) ON DELETE SET NULL,
    country_id UUID REFERENCES countries(id) ON DELETE SET NULL,
    legal_entity_id UUID REFERENCES legal_entities(id) ON DELETE SET NULL,
    kpi_name VARCHAR(100) NOT NULL,
    kpi_category VARCHAR(50),  -- 'SALES', 'INVENTORY', 'OPERATIONS', 'FINANCE', 'CUSTOMER', 'HR'
    current_value DECIMAL(20,4),
    previous_value DECIMAL(20,4),
    target_value DECIMAL(20,4),
    change_pct DECIMAL(8,4),
    trend VARCHAR(20),  -- 'UP', 'DOWN', 'STABLE', 'VOLATILE'
    anomaly_detected BOOLEAN DEFAULT false,
    anomaly_score DECIMAL(5,4),
    anomaly_details JSONB,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    granularity VARCHAR(20) DEFAULT 'DAILY',  -- 'HOURLY', 'DAILY', 'WEEKLY', 'MONTHLY'
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_kpi_snapshots_tenant ON ai_kpi_snapshots(tenant_id);
CREATE INDEX idx_ai_kpi_snapshots_store ON ai_kpi_snapshots(store_id);
CREATE INDEX idx_ai_kpi_snapshots_region ON ai_kpi_snapshots(region_id);
CREATE INDEX idx_ai_kpi_snapshots_kpi_period ON ai_kpi_snapshots(kpi_name, period_end DESC);
CREATE INDEX idx_ai_kpi_snapshots_anomaly ON ai_kpi_snapshots(anomaly_detected) WHERE anomaly_detected = true;

-- ============================================================================
-- EXECUTIVE INTELLIGENCE - ALERTS
-- ============================================================================

CREATE TABLE ai_executive_alerts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    kpi_snapshot_id UUID REFERENCES ai_kpi_snapshots(id) ON DELETE SET NULL,
    alert_type VARCHAR(50) NOT NULL,  -- 'THRESHOLD_BREACH', 'ANOMALY', 'TREND_CHANGE', 'FORECAST_DEVIATION', 'MILESTONE'
    severity VARCHAR(20) NOT NULL,    -- 'INFO', 'WARNING', 'CRITICAL', 'URGENT'
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    metric_name VARCHAR(100),
    current_value DECIMAL(20,4),
    threshold_value DECIMAL(20,4),
    recommended_action TEXT,
    assigned_to UUID REFERENCES users(id) ON DELETE SET NULL,
    acknowledged_by UUID REFERENCES users(id) ON DELETE SET NULL,
    acknowledged_at TIMESTAMPTZ,
    resolved_by UUID REFERENCES users(id) ON DELETE SET NULL,
    resolved_at TIMESTAMPTZ,
    status VARCHAR(20) DEFAULT 'ACTIVE',  -- 'ACTIVE', 'ACKNOWLEDGED', 'RESOLVED', 'DISMISSED'
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_executive_alerts_tenant ON ai_executive_alerts(tenant_id);
CREATE INDEX idx_ai_executive_alerts_store ON ai_executive_alerts(store_id);
CREATE INDEX idx_ai_executive_alerts_status ON ai_executive_alerts(status);
CREATE INDEX idx_ai_executive_alerts_severity ON ai_executive_alerts(severity);
CREATE INDEX idx_ai_executive_alerts_assigned ON ai_executive_alerts(assigned_to);
CREATE INDEX idx_ai_executive_alerts_created ON ai_executive_alerts(created_at DESC);

-- ============================================================================
-- STORE OPERATIONS - TASKS
-- ============================================================================

CREATE TABLE ai_store_tasks (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    department_id UUID REFERENCES departments(id) ON DELETE SET NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    task_type VARCHAR(50),  -- 'RESTOCK', 'CLEANING', 'MAINTENANCE', 'TRAINING', 'AUDIT', 'MERCHANDISING', 'CUSTOMER_SERVICE'
    priority VARCHAR(20) DEFAULT 'MEDIUM',  -- 'LOW', 'MEDIUM', 'HIGH', 'URGENT'
    status VARCHAR(20) DEFAULT 'PENDING',  -- 'PENDING', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'OVERDUE'
    assigned_to UUID REFERENCES users(id) ON DELETE SET NULL,
    assigned_by UUID REFERENCES users(id) ON DELETE SET NULL,
    due_date TIMESTAMPTZ,
    estimated_duration_minutes INT,
    actual_duration_minutes INT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    recurrence_rule VARCHAR(100),  -- RRULE format
    parent_task_id UUID REFERENCES ai_store_tasks(id),
    ai_generated BOOLEAN DEFAULT false,
    ai_confidence_score DECIMAL(3,2),
    ai_reasoning TEXT,
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_store_tasks_tenant ON ai_store_tasks(tenant_id);
CREATE INDEX idx_ai_store_tasks_store ON ai_store_tasks(store_id);
CREATE INDEX idx_ai_store_tasks_assigned ON ai_store_tasks(assigned_to);
CREATE INDEX idx_ai_store_tasks_status ON ai_store_tasks(status);
CREATE INDEX idx_ai_store_tasks_due ON ai_store_tasks(due_date) WHERE due_date IS NOT NULL;
CREATE INDEX idx_ai_store_tasks_priority ON ai_store_tasks(priority);

-- ============================================================================
-- STORE OPERATIONS - SHIFTS
-- ============================================================================

CREATE TABLE ai_store_shifts (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID NOT NULL REFERENCES stores(id) ON DELETE CASCADE,
    department_id UUID REFERENCES departments(id) ON DELETE SET NULL,
    shift_name VARCHAR(100),
    shift_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    required_staff INT DEFAULT 1,
    required_roles JSONB DEFAULT '[]',  -- [{"role": "CASHIER", "count": 2}, ...]
    assigned_staff JSONB DEFAULT '[]',  -- [{"user_id": "...", "role": "CASHIER"}, ...]
    status VARCHAR(20) DEFAULT 'SCHEDULED',  -- 'SCHEDULED', 'OPEN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'
    ai_optimized BOOLEAN DEFAULT false,
    ai_optimization_score DECIMAL(3,2),
    notes TEXT,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_store_shifts_tenant ON ai_store_shifts(tenant_id);
CREATE INDEX idx_ai_store_shifts_store ON ai_store_shifts(store_id);
CREATE INDEX idx_ai_store_shifts_date ON ai_store_shifts(shift_date);
CREATE INDEX idx_ai_store_shifts_status ON ai_store_shifts(status);

-- ============================================================================
-- AI AGENTS - AGENT DEFINITIONS
-- ============================================================================

CREATE TABLE ai_agents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    name VARCHAR(100) NOT NULL,
    agent_type VARCHAR(50) NOT NULL,  -- 'FORECASTING', 'INVENTORY', 'PROCUREMENT', 'KNOWLEDGE', 'ASSISTANT', 'ORCHESTRATOR'
    description TEXT,
    autonomy_level VARCHAR(20) DEFAULT 'supervised',  -- 'supervised', 'semi_autonomous', 'autonomous'
    config JSONB NOT NULL,  -- Model, tools, prompts, constraints
    schedule_cron VARCHAR(100),  -- For scheduled agents
    trigger_events JSONB DEFAULT '[]',  -- Event-based triggers
    status VARCHAR(20) DEFAULT 'INACTIVE',  -- 'INACTIVE', 'ACTIVE', 'PAUSED', 'ERROR', 'DEPRECATED'
    last_run_at TIMESTAMPTZ,
    last_run_status VARCHAR(20),
    last_run_result JSONB,
    run_count BIGINT DEFAULT 0,
    success_count BIGINT DEFAULT 0,
    failure_count BIGINT DEFAULT 0,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_agents_tenant ON ai_agents(tenant_id);
CREATE INDEX idx_ai_agents_store ON ai_agents(store_id);
CREATE INDEX idx_ai_agents_type ON ai_agents(agent_type);
CREATE INDEX idx_ai_agents_status ON ai_agents(status) WHERE status = 'ACTIVE';

-- ============================================================================
-- AI AGENTS - AGENT RUNS
-- ============================================================================

CREATE TABLE ai_agent_runs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    agent_id UUID NOT NULL REFERENCES ai_agents(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    trigger_type VARCHAR(30) NOT NULL,  -- 'SCHEDULED', 'MANUAL', 'EVENT', 'API', 'WEBHOOK'
    trigger_reference VARCHAR(255),  -- Cron expression, event ID, API request ID
    status VARCHAR(20) DEFAULT 'PENDING',  -- 'PENDING', 'RUNNING', 'COMPLETED', 'FAILED', 'CANCELLED', 'TIMEOUT'
    input_payload JSONB,
    output_payload JSONB,
    error_message TEXT,
    tokens_used INT,
    cost_usd DECIMAL(10,6),
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    duration_ms INT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_agent_runs_agent ON ai_agent_runs(agent_id);
CREATE INDEX idx_ai_agent_runs_tenant ON ai_agent_runs(tenant_id);
CREATE INDEX idx_ai_agent_runs_status ON ai_agent_runs(status);
CREATE INDEX idx_ai_agent_runs_started ON ai_agent_runs(started_at DESC);

-- ============================================================================
-- INTEGRATIONS - INTEGRATION CONFIGS
-- ============================================================================

CREATE TABLE ai_integrations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    store_id UUID REFERENCES stores(id) ON DELETE SET NULL,
    integration_type VARCHAR(50) NOT NULL,  -- 'ERP', 'POS', 'ECOMMERCE', 'WMS', 'CRM', 'CUSTOM'
    provider VARCHAR(100) NOT NULL,  -- 'SAP', 'ORACLE', 'SHOPIFY', 'MAGENTO', 'LIGHTSPEED', 'SQUARE', 'CUSTOM'
    name VARCHAR(100) NOT NULL,
    description TEXT,
    config JSONB NOT NULL,  -- Connection details, endpoints, credentials (encrypted)
    field_mappings JSONB DEFAULT '{}',
    sync_frequency_minutes INT DEFAULT 30,
    sync_direction VARCHAR(20) DEFAULT 'BIDIRECTIONAL',  -- 'INBOUND', 'OUTBOUND', 'BIDIRECTIONAL'
    status VARCHAR(20) DEFAULT 'CONFIGURED',  -- 'CONFIGURED', 'CONNECTING', 'CONNECTED', 'ERROR', 'DISABLED'
    last_sync_at TIMESTAMPTZ,
    last_sync_status VARCHAR(20),
    last_sync_records INT,
    last_sync_errors JSONB DEFAULT '[]',
    health_check_endpoint VARCHAR(500),
    health_check_interval_minutes INT DEFAULT 15,
    is_active BOOLEAN DEFAULT true,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (tenant_id, store_id, integration_type, provider, name)
);

CREATE INDEX idx_ai_integrations_tenant ON ai_integrations(tenant_id);
CREATE INDEX idx_ai_integrations_store ON ai_integrations(store_id);
CREATE INDEX idx_ai_integrations_type ON ai_integrations(integration_type);
CREATE INDEX idx_ai_integrations_status ON ai_integrations(status);

-- ============================================================================
-- INTEGRATIONS - SYNC LOGS
-- ============================================================================

CREATE TABLE ai_integration_sync_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    integration_id UUID NOT NULL REFERENCES ai_integrations(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    sync_type VARCHAR(20) NOT NULL,  -- 'FULL', 'INCREMENTAL', 'MANUAL', 'RETRY'
    direction VARCHAR(20) NOT NULL,  -- 'INBOUND', 'OUTBOUND'
    status VARCHAR(20) NOT NULL,  -- 'STARTED', 'IN_PROGRESS', 'COMPLETED', 'PARTIAL', 'FAILED'
    records_processed INT DEFAULT 0,
    records_created INT DEFAULT 0,
    records_updated INT DEFAULT 0,
    records_deleted INT DEFAULT 0,
    records_failed INT DEFAULT 0,
    error_details JSONB DEFAULT '[]',
    started_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    duration_ms INT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_ai_integration_sync_logs_integration ON ai_integration_sync_logs(integration_id);
CREATE INDEX idx_ai_integration_sync_logs_tenant ON ai_integration_sync_logs(tenant_id);
CREATE INDEX idx_ai_integration_sync_logs_started ON ai_integration_sync_logs(started_at DESC);
CREATE INDEX idx_ai_integration_sync_logs_status ON ai_integration_sync_logs(status);

-- ============================================================================
-- ENABLE ROW LEVEL SECURITY
-- ============================================================================

ALTER TABLE ai_documents ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_document_chunks ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_embedding_jobs ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_search_queries ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_forecasts ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_forecast_models ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_reorder_recommendations ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_transfer_recommendations ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_supplier_risk_scores ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_price_predictions ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_kpi_snapshots ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_executive_alerts ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_store_tasks ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_store_shifts ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_agents ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_agent_runs ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_integrations ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_integration_sync_logs ENABLE ROW LEVEL SECURITY;

-- Tenant isolation policies
DO $$
DECLARE
    tbl text;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename LIKE 'ai_%'
    LOOP
        BEGIN
            EXECUTE format('
                CREATE POLICY %I_tenant_isolation ON %I
                    USING (tenant_id = current_setting(''app.current_tenant_id'', true)::uuid)
            ', tbl, tbl);
        EXCEPTION WHEN OTHERS THEN
            -- Ignore if already exists or table missing
        END;
    END LOOP;
END $$;

-- Store-level access for store-scoped tables
DO $$
DECLARE
    tbl text;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename IN ('ai_store_tasks', 'ai_store_shifts', 'ai_reorder_recommendations', 'ai_transfer_recommendations')
    LOOP
        BEGIN
            EXECUTE format('
                CREATE POLICY %I_store_access ON %I
                    USING (
                        tenant_id = current_setting(''app.current_tenant_id'', true)::uuid
                        AND (
                            store_id = current_setting(''app.current_store_id'', true)::uuid
                            OR current_setting(''app.current_user_roles'', true) LIKE ''%%MANAGER%%''
                            OR current_setting(''app.current_user_roles'', true) LIKE ''%%ADMIN%%''
                        )
                    )
            ', tbl, tbl);
        EXCEPTION WHEN OTHERS THEN
            -- Ignore if already exists or table missing
        END;
    END LOOP;
END $$;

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
        AND tablename LIKE 'ai_%'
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