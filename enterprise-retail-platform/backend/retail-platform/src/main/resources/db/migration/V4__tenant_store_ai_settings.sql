-- Enterprise Retail Intelligence Platform - Tenant & Store AI Settings
-- Version: 4.0.0
-- Description: AI configuration columns for tenants and stores

-- ============================================================================
-- TENANT AI SETTINGS (extend existing tenants table)
-- ============================================================================

DO $$
BEGIN
    -- AI Assistant Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_assistant_enabled') THEN
        ALTER TABLE tenants ADD COLUMN ai_assistant_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_assistant_model') THEN
        ALTER TABLE tenants ADD COLUMN ai_assistant_model VARCHAR(100) DEFAULT 'gpt-4';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_assistant_temperature') THEN
        ALTER TABLE tenants ADD COLUMN ai_assistant_temperature DECIMAL(3,2) DEFAULT 0.7;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_assistant_max_tokens') THEN
        ALTER TABLE tenants ADD COLUMN ai_assistant_max_tokens INT DEFAULT 2000;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_assistant_system_prompt') THEN
        ALTER TABLE tenants ADD COLUMN ai_assistant_system_prompt TEXT;
    END IF;

    -- Knowledge Hub Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'knowledge_hub_enabled') THEN
        ALTER TABLE tenants ADD COLUMN knowledge_hub_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'knowledge_embedding_model') THEN
        ALTER TABLE tenants ADD COLUMN knowledge_embedding_model VARCHAR(100) DEFAULT 'text-embedding-3-large';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'knowledge_chunk_size') THEN
        ALTER TABLE tenants ADD COLUMN knowledge_chunk_size INT DEFAULT 1000;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'knowledge_chunk_overlap') THEN
        ALTER TABLE tenants ADD COLUMN knowledge_chunk_overlap INT DEFAULT 200;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'knowledge_similarity_threshold') THEN
        ALTER TABLE tenants ADD COLUMN knowledge_similarity_threshold DECIMAL(3,2) DEFAULT 0.75;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'knowledge_max_results') THEN
        ALTER TABLE tenants ADD COLUMN knowledge_max_results INT DEFAULT 10;
    END IF;

    -- Demand Forecasting Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'forecasting_enabled') THEN
        ALTER TABLE tenants ADD COLUMN forecasting_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'forecasting_model') THEN
        ALTER TABLE tenants ADD COLUMN forecasting_model VARCHAR(50) DEFAULT 'prophet';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'forecasting_horizon_days') THEN
        ALTER TABLE tenants ADD COLUMN forecasting_horizon_days INT DEFAULT 30;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'forecasting_frequency') THEN
        ALTER TABLE tenants ADD COLUMN forecasting_frequency VARCHAR(20) DEFAULT 'daily';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'forecasting_seasonality_mode') THEN
        ALTER TABLE tenants ADD COLUMN forecasting_seasonality_mode VARCHAR(20) DEFAULT 'multiplicative';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'forecasting_confidence_interval') THEN
        ALTER TABLE tenants ADD COLUMN forecasting_confidence_interval DECIMAL(3,2) DEFAULT 0.95;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'forecasting_auto_retrain') THEN
        ALTER TABLE tenants ADD COLUMN forecasting_auto_retrain BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'forecasting_retrain_frequency_days') THEN
        ALTER TABLE tenants ADD COLUMN forecasting_retrain_frequency_days INT DEFAULT 7;
    END IF;

    -- Inventory Intelligence Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'inventory_intelligence_enabled') THEN
        ALTER TABLE tenants ADD COLUMN inventory_intelligence_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'inventory_reorder_point_method') THEN
        ALTER TABLE tenants ADD COLUMN inventory_reorder_point_method VARCHAR(30) DEFAULT 'ml';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'inventory_safety_stock_method') THEN
        ALTER TABLE tenants ADD COLUMN inventory_safety_stock_method VARCHAR(30) DEFAULT 'ml';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'inventory_transfer_optimization') THEN
        ALTER TABLE tenants ADD COLUMN inventory_transfer_optimization BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'inventory_cross_store_balancing') THEN
        ALTER TABLE tenants ADD COLUMN inventory_cross_store_balancing BOOLEAN DEFAULT false;
    END IF;

    -- Procurement Intelligence Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'procurement_intelligence_enabled') THEN
        ALTER TABLE tenants ADD COLUMN procurement_intelligence_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'procurement_auto_po_generation') THEN
        ALTER TABLE tenants ADD COLUMN procurement_auto_po_generation BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'procurement_supplier_risk_scoring') THEN
        ALTER TABLE tenants ADD COLUMN procurement_supplier_risk_scoring BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'procurement_price_optimization') THEN
        ALTER TABLE tenants ADD COLUMN procurement_price_optimization BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'procurement_lead_time_prediction') THEN
        ALTER TABLE tenants ADD COLUMN procurement_lead_time_prediction BOOLEAN DEFAULT true;
    END IF;

    -- Executive Intelligence Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'executive_intelligence_enabled') THEN
        ALTER TABLE tenants ADD COLUMN executive_intelligence_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'executive_kpi_refresh_interval_minutes') THEN
        ALTER TABLE tenants ADD COLUMN executive_kpi_refresh_interval_minutes INT DEFAULT 60;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'executive_anomaly_detection') THEN
        ALTER TABLE tenants ADD COLUMN executive_anomaly_detection BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'executive_alert_threshold') THEN
        ALTER TABLE tenants ADD COLUMN executive_alert_threshold DECIMAL(5,2) DEFAULT 2.0;
    END IF;

    -- Store Operations Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'store_ops_enabled') THEN
        ALTER TABLE tenants ADD COLUMN store_ops_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'store_ops_task_auto_assignment') THEN
        ALTER TABLE tenants ADD COLUMN store_ops_task_auto_assignment BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'store_ops_shift_optimization') THEN
        ALTER TABLE tenants ADD COLUMN store_ops_shift_optimization BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'store_ops_ai_scheduling') THEN
        ALTER TABLE tenants ADD COLUMN store_ops_ai_scheduling BOOLEAN DEFAULT false;
    END IF;

    -- AI Agents Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_agents_enabled') THEN
        ALTER TABLE tenants ADD COLUMN ai_agents_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_agents_autonomy_level') THEN
        ALTER TABLE tenants ADD COLUMN ai_agents_autonomy_level VARCHAR(20) DEFAULT 'supervised';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_agents_max_concurrent') THEN
        ALTER TABLE tenants ADD COLUMN ai_agents_max_concurrent INT DEFAULT 5;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_agents_approval_required') THEN
        ALTER TABLE tenants ADD COLUMN ai_agents_approval_required BOOLEAN DEFAULT true;
    END IF;

    -- Integrations Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'integrations_enabled') THEN
        ALTER TABLE tenants ADD COLUMN integrations_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'integrations_erp_enabled') THEN
        ALTER TABLE tenants ADD COLUMN integrations_erp_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'integrations_pos_enabled') THEN
        ALTER TABLE tenants ADD COLUMN integrations_pos_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'integrations_ecommerce_enabled') THEN
        ALTER TABLE tenants ADD COLUMN integrations_ecommerce_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'integrations_wms_enabled') THEN
        ALTER TABLE tenants ADD COLUMN integrations_wms_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'integrations_sync_frequency_minutes') THEN
        ALTER TABLE tenants ADD COLUMN integrations_sync_frequency_minutes INT DEFAULT 30;
    END IF;

    -- Audit & Compliance Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'audit_retention_years') THEN
        ALTER TABLE tenants ADD COLUMN audit_retention_years INT DEFAULT 7;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'audit_real_time_alerts') THEN
        ALTER TABLE tenants ADD COLUMN audit_real_time_alerts BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'audit_sensitive_data_detection') THEN
        ALTER TABLE tenants ADD COLUMN audit_sensitive_data_detection BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'audit_gdpr_compliance') THEN
        ALTER TABLE tenants ADD COLUMN audit_gdpr_compliance BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'audit_sox_compliance') THEN
        ALTER TABLE tenants ADD COLUMN audit_sox_compliance BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'audit_pci_compliance') THEN
        ALTER TABLE tenants ADD COLUMN audit_pci_compliance BOOLEAN DEFAULT false;
    END IF;

    -- General AI Configuration
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_provider') THEN
        ALTER TABLE tenants ADD COLUMN ai_provider VARCHAR(50) DEFAULT 'openai';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_api_key_encrypted') THEN
        ALTER TABLE tenants ADD COLUMN ai_api_key_encrypted TEXT;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_organization_id') THEN
        ALTER TABLE tenants ADD COLUMN ai_organization_id VARCHAR(100);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_project_id') THEN
        ALTER TABLE tenants ADD COLUMN ai_project_id VARCHAR(100);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_region') THEN
        ALTER TABLE tenants ADD COLUMN ai_region VARCHAR(50) DEFAULT 'us-east-1';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_custom_endpoint') THEN
        ALTER TABLE tenants ADD COLUMN ai_custom_endpoint VARCHAR(500);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_rate_limit_rpm') THEN
        ALTER TABLE tenants ADD COLUMN ai_rate_limit_rpm INT DEFAULT 60;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_rate_limit_tpm') THEN
        ALTER TABLE tenants ADD COLUMN ai_rate_limit_tpm INT DEFAULT 100000;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_data_residency') THEN
        ALTER TABLE tenants ADD COLUMN ai_data_residency VARCHAR(50) DEFAULT 'global';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_privacy_mode') THEN
        ALTER TABLE tenants ADD COLUMN ai_privacy_mode BOOLEAN DEFAULT true;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'tenants' AND column_name = 'ai_audit_logging') THEN
        ALTER TABLE tenants ADD COLUMN ai_audit_logging BOOLEAN DEFAULT true;
    END IF;
END $$;

-- ============================================================================
-- STORE AI SETTINGS (extend existing stores table)
-- ============================================================================

DO $$
BEGIN
    -- AI Assistant at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_assistant_enabled') THEN
        ALTER TABLE stores ADD COLUMN ai_assistant_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_assistant_model') THEN
        ALTER TABLE stores ADD COLUMN ai_assistant_model VARCHAR(100);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_assistant_custom_instructions') THEN
        ALTER TABLE stores ADD COLUMN ai_assistant_custom_instructions TEXT;
    END IF;

    -- Knowledge Hub at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'knowledge_hub_enabled') THEN
        ALTER TABLE stores ADD COLUMN knowledge_hub_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'knowledge_hub_categories') THEN
        ALTER TABLE stores ADD COLUMN knowledge_hub_categories JSONB DEFAULT '[]';
    END IF;

    -- Demand Forecasting at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'forecasting_enabled') THEN
        ALTER TABLE stores ADD COLUMN forecasting_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'forecasting_model') THEN
        ALTER TABLE stores ADD COLUMN forecasting_model VARCHAR(50);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'forecasting_horizon_days') THEN
        ALTER TABLE stores ADD COLUMN forecasting_horizon_days INT;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'forecasting_custom_seasonality') THEN
        ALTER TABLE stores ADD COLUMN forecasting_custom_seasonality JSONB;
    END IF;

    -- Inventory Intelligence at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'inventory_intelligence_enabled') THEN
        ALTER TABLE stores ADD COLUMN inventory_intelligence_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'inventory_reorder_point_method') THEN
        ALTER TABLE stores ADD COLUMN inventory_reorder_point_method VARCHAR(30);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'inventory_auto_reorder') THEN
        ALTER TABLE stores ADD COLUMN inventory_auto_reorder BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'inventory_transfer_priority') THEN
        ALTER TABLE stores ADD COLUMN inventory_transfer_priority INT DEFAULT 0;
    END IF;

    -- Procurement Intelligence at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'procurement_intelligence_enabled') THEN
        ALTER TABLE stores ADD COLUMN procurement_intelligence_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'procurement_preferred_suppliers') THEN
        ALTER TABLE stores ADD COLUMN procurement_preferred_suppliers JSONB DEFAULT '[]';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'procurement_auto_po_threshold') THEN
        ALTER TABLE stores ADD COLUMN procurement_auto_po_threshold DECIMAL(10,2);
    END IF;

    -- Executive Intelligence at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'executive_intelligence_enabled') THEN
        ALTER TABLE stores ADD COLUMN executive_intelligence_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'executive_custom_kpis') THEN
        ALTER TABLE stores ADD COLUMN executive_custom_kpis JSONB DEFAULT '[]';
    END IF;

    -- Store Operations at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'store_ops_enabled') THEN
        ALTER TABLE stores ADD COLUMN store_ops_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'store_ops_shift_template_id') THEN
        ALTER TABLE stores ADD COLUMN store_ops_shift_template_id UUID;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'store_ops_task_templates') THEN
        ALTER TABLE stores ADD COLUMN store_ops_task_templates JSONB DEFAULT '[]';
    END IF;

    -- AI Agents at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_agents_enabled') THEN
        ALTER TABLE stores ADD COLUMN ai_agents_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_agents_autonomy_level') THEN
        ALTER TABLE stores ADD COLUMN ai_agents_autonomy_level VARCHAR(20);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_agents_allowed_types') THEN
        ALTER TABLE stores ADD COLUMN ai_agents_allowed_types JSONB DEFAULT '[]';
    END IF;

    -- Integrations at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'integrations_enabled') THEN
        ALTER TABLE stores ADD COLUMN integrations_enabled BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'integrations_pos_config') THEN
        ALTER TABLE stores ADD COLUMN integrations_pos_config JSONB;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'integrations_erp_config') THEN
        ALTER TABLE stores ADD COLUMN integrations_erp_config JSONB;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'integrations_wms_config') THEN
        ALTER TABLE stores ADD COLUMN integrations_wms_config JSONB;
    END IF;

    -- Audit & Compliance at Store Level
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'audit_enhanced_logging') THEN
        ALTER TABLE stores ADD COLUMN audit_enhanced_logging BOOLEAN DEFAULT false;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'audit_data_retention_override_days') THEN
        ALTER TABLE stores ADD COLUMN audit_data_retention_override_days INT;
    END IF;

    -- General Store AI Override
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_provider_override') THEN
        ALTER TABLE stores ADD COLUMN ai_provider_override VARCHAR(50);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_model_overrides') THEN
        ALTER TABLE stores ADD COLUMN ai_model_overrides JSONB DEFAULT '{}';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_rate_limit_rpm_override') THEN
        ALTER TABLE stores ADD COLUMN ai_rate_limit_rpm_override INT;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'stores' AND column_name = 'ai_privacy_mode_override') THEN
        ALTER TABLE stores ADD COLUMN ai_privacy_mode_override BOOLEAN;
    END IF;
END $$;

-- ============================================================================
-- INDEXES FOR AI SETTINGS QUERIES
-- ============================================================================

CREATE INDEX IF NOT EXISTS idx_tenants_ai_assistant_enabled ON tenants(ai_assistant_enabled) WHERE ai_assistant_enabled = true;
CREATE INDEX IF NOT EXISTS idx_tenants_forecasting_enabled ON tenants(forecasting_enabled) WHERE forecasting_enabled = true;
CREATE INDEX IF NOT EXISTS idx_tenants_inventory_intelligence_enabled ON tenants(inventory_intelligence_enabled) WHERE inventory_intelligence_enabled = true;
CREATE INDEX IF NOT EXISTS idx_tenants_procurement_intelligence_enabled ON tenants(procurement_intelligence_enabled) WHERE procurement_intelligence_enabled = true;

CREATE INDEX IF NOT EXISTS idx_stores_ai_assistant_enabled ON stores(ai_assistant_enabled) WHERE ai_assistant_enabled = true;
CREATE INDEX IF NOT EXISTS idx_stores_forecasting_enabled ON stores(forecasting_enabled) WHERE forecasting_enabled = true;
CREATE INDEX IF NOT EXISTS idx_stores_inventory_intelligence_enabled ON stores(inventory_intelligence_enabled) WHERE inventory_intelligence_enabled = true;
CREATE INDEX IF NOT EXISTS idx_stores_procurement_intelligence_enabled ON stores(procurement_intelligence_enabled) WHERE procurement_intelligence_enabled = true;

-- ============================================================================
-- AI SETTINGS VALIDATION FUNCTION
-- ============================================================================

CREATE OR REPLACE FUNCTION validate_tenant_ai_settings()
RETURNS TRIGGER AS $$
BEGIN
    -- Validate AI provider
    IF NEW.ai_provider IS NOT NULL AND NEW.ai_provider NOT IN ('openai', 'azure_openai', 'anthropic', 'google', 'custom') THEN
        RAISE EXCEPTION 'Invalid AI provider: %', NEW.ai_provider;
    END IF;

    -- Validate temperature range
    IF NEW.ai_assistant_temperature IS NOT NULL AND (NEW.ai_assistant_temperature < 0 OR NEW.ai_assistant_temperature > 2) THEN
        RAISE EXCEPTION 'AI temperature must be between 0 and 2';
    END IF;

    -- Validate confidence interval
    IF NEW.forecasting_confidence_interval IS NOT NULL AND (NEW.forecasting_confidence_interval < 0.5 OR NEW.forecasting_confidence_interval > 0.99) THEN
        RAISE EXCEPTION 'Forecasting confidence interval must be between 0.5 and 0.99';
    END IF;

    -- Validate autonomy level
    IF NEW.ai_agents_autonomy_level IS NOT NULL AND NEW.ai_agents_autonomy_level NOT IN ('supervised', 'semi_autonomous', 'autonomous') THEN
        RAISE EXCEPTION 'Invalid AI agents autonomy level: %', NEW.ai_agents_autonomy_level;
    END IF;

    -- Validate data residency
    IF NEW.ai_data_residency IS NOT NULL AND NEW.ai_data_residency NOT IN ('global', 'us', 'eu', 'uk', 'ca', 'au', 'jp', 'sg') THEN
        RAISE EXCEPTION 'Invalid AI data residency: %', NEW.ai_data_residency;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Apply validation trigger to tenants table
DROP TRIGGER IF EXISTS validate_tenant_ai_settings_trigger ON tenants;
CREATE TRIGGER validate_tenant_ai_settings_trigger
    BEFORE INSERT OR UPDATE ON tenants
    FOR EACH ROW
    EXECUTE FUNCTION validate_tenant_ai_settings();

-- ============================================================================
-- DEFAULT VALUES UPDATE FOR EXISTING TENANTS
-- ============================================================================

-- Ensure existing tenants have sensible defaults
UPDATE tenants SET
    ai_assistant_enabled = false,
    knowledge_hub_enabled = false,
    forecasting_enabled = false,
    inventory_intelligence_enabled = false,
    procurement_intelligence_enabled = false,
    executive_intelligence_enabled = false,
    store_ops_enabled = false,
    ai_agents_enabled = false,
    integrations_enabled = false,
    ai_provider = 'openai',
    ai_region = 'us-east-1',
    ai_rate_limit_rpm = 60,
    ai_rate_limit_tpm = 100000,
    ai_data_residency = 'global',
    ai_privacy_mode = true,
    ai_audit_logging = true
WHERE ai_assistant_enabled IS NULL;

-- Ensure existing stores have sensible defaults
UPDATE stores SET
    ai_assistant_enabled = false,
    knowledge_hub_enabled = false,
    forecasting_enabled = false,
    inventory_intelligence_enabled = false,
    procurement_intelligence_enabled = false,
    executive_intelligence_enabled = false,
    store_ops_enabled = false,
    ai_agents_enabled = false,
    integrations_enabled = false
WHERE ai_assistant_enabled IS NULL;