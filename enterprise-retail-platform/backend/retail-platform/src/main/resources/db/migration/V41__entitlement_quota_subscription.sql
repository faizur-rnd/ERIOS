-- V41__entitlement_quota_subscription.sql
-- Entitlement, Quota, Usage, and Subscription Plan tables

CREATE TABLE IF NOT EXISTS entitlements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    feature_code VARCHAR(100) NOT NULL,
    feature_name VARCHAR(255),
    granted BOOLEAN NOT NULL DEFAULT true,
    expires_at TIMESTAMP WITH TIME ZONE,
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    updated_by UUID
);

CREATE UNIQUE INDEX uk_entitlements_tenant_feature ON entitlements (tenant_id, feature_code);
CREATE INDEX idx_entitlements_tenant ON entitlements (tenant_id);
CREATE INDEX idx_entitlements_feature ON entitlements (feature_code);
CREATE INDEX idx_entitlements_granted ON entitlements (granted);

-- Trigger for updated_at
CREATE TRIGGER update_entitlements_updated_at
    BEFORE UPDATE ON entitlements
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- RLS
ALTER TABLE entitlements ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_entitlements ON entitlements
    FOR ALL USING (tenant_id = current_setting('app.current_tenant_id', true)::UUID);

CREATE POLICY platform_admin_entitlements ON entitlements
    FOR ALL USING (current_setting('app.current_role', true) = 'PLATFORM_SUPER_ADMIN');

-- ============================================================================
-- Quotas
-- ============================================================================

CREATE TABLE IF NOT EXISTS quotas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    quota_code VARCHAR(100) NOT NULL,
    quota_name VARCHAR(255),
    limit_value BIGINT NOT NULL DEFAULT 0,
    period_type VARCHAR(20) NOT NULL DEFAULT 'MONTHLY' CHECK (period_type IN ('HOURLY', 'DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY')),
    period_value INT NOT NULL DEFAULT 1,
    reset_day_of_month INT DEFAULT 1,
    metadata JSONB DEFAULT '{}',
    enforcement_action VARCHAR(20) NOT NULL DEFAULT 'DENY' CHECK (enforcement_action IN ('DENY', 'WARN', 'ALLOW_OVERAGE')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    updated_by UUID
);

CREATE UNIQUE INDEX uk_quotas_tenant_code ON quotas (tenant_id, quota_code);
CREATE INDEX idx_quotas_tenant ON quotas (tenant_id);
CREATE INDEX idx_quotas_code ON quotas (quota_code);

CREATE TRIGGER update_quotas_updated_at
    BEFORE UPDATE ON quotas
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

ALTER TABLE quotas ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_quotas ON quotas
    FOR ALL USING (tenant_id = current_setting('app.current_tenant_id', true)::UUID);

CREATE POLICY platform_admin_quotas ON quotas
    FOR ALL USING (current_setting('app.current_role', true) = 'PLATFORM_SUPER_ADMIN');

-- ============================================================================
-- Usage
-- ============================================================================

CREATE TABLE IF NOT EXISTS usages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    quota_code VARCHAR(100) NOT NULL,
    period_start TIMESTAMP WITH TIME ZONE NOT NULL,
    period_end TIMESTAMP WITH TIME ZONE NOT NULL,
    quantity BIGINT NOT NULL DEFAULT 0,
    last_updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uk_usages_tenant_quota_period ON usages (tenant_id, quota_code, period_start);
CREATE INDEX idx_usages_tenant ON usages (tenant_id);
CREATE INDEX idx_usages_quota ON usages (quota_code);
CREATE INDEX idx_usages_period ON usages (period_start, period_end);

CREATE TRIGGER update_usages_updated_at
    BEFORE UPDATE ON usages
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

ALTER TABLE usages ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_usages ON usages
    FOR ALL USING (tenant_id = current_setting('app.current_tenant_id', true)::UUID);

CREATE POLICY platform_admin_usages ON usages
    FOR ALL USING (current_setting('app.current_role', true) = 'PLATFORM_SUPER_ADMIN');

-- ============================================================================
-- Subscription Plans
-- ============================================================================

CREATE TABLE IF NOT EXISTS subscription_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    plan_type VARCHAR(30) NOT NULL DEFAULT 'SAAS' CHECK (plan_type IN ('TRIAL', 'STARTER', 'PROFESSIONAL', 'ENTERPRISE', 'CUSTOM', 'SAAS')),
    active BOOLEAN NOT NULL DEFAULT true,
    monthly_price NUMERIC(15,4) NOT NULL DEFAULT 0,
    annual_price NUMERIC(15,4) NOT NULL DEFAULT 0,
    currency_code VARCHAR(3) DEFAULT 'USD',
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    updated_by UUID
);

CREATE INDEX idx_plans_code ON subscription_plans (code);
CREATE INDEX idx_plans_active ON subscription_plans (active);

CREATE TRIGGER update_subscription_plans_updated_at
    BEFORE UPDATE ON subscription_plans
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

ALTER TABLE subscription_plans ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_plans ON subscription_plans
    FOR ALL USING (true); -- Plans are global, visible to all tenants

CREATE POLICY platform_admin_plans ON subscription_plans
    FOR ALL USING (current_setting('app.current_role', true) = 'PLATFORM_SUPER_ADMIN');

-- ============================================================================
-- Plan Features
-- ============================================================================

CREATE TABLE IF NOT EXISTS plan_features (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    plan_id UUID NOT NULL REFERENCES subscription_plans(id) ON DELETE CASCADE,
    feature_code VARCHAR(100) NOT NULL,
    feature_name VARCHAR(255),
    included BOOLEAN NOT NULL DEFAULT true,
    metadata JSONB DEFAULT '{}',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    updated_by UUID
);

CREATE UNIQUE INDEX uk_plan_features_plan_code ON plan_features (plan_id, feature_code);
CREATE INDEX idx_plan_features_plan ON plan_features (plan_id);
CREATE INDEX idx_plan_features_code ON plan_features (feature_code);

CREATE TRIGGER update_plan_features_updated_at
    BEFORE UPDATE ON plan_features
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

ALTER TABLE plan_features ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_plan_features ON plan_features
    FOR ALL USING (true);

CREATE POLICY platform_admin_plan_features ON plan_features
    FOR ALL USING (current_setting('app.current_role', true) = 'PLATFORM_SUPER_ADMIN');

-- ============================================================================
-- Plan Quotas
-- ============================================================================

CREATE TABLE IF NOT EXISTS plan_quotas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    plan_id UUID NOT NULL REFERENCES subscription_plans(id) ON DELETE CASCADE,
    quota_code VARCHAR(100) NOT NULL,
    quota_name VARCHAR(255),
    limit_value BIGINT NOT NULL DEFAULT 0,
    period_type VARCHAR(20) NOT NULL DEFAULT 'MONTHLY' CHECK (period_type IN ('HOURLY', 'DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY')),
    period_value INT NOT NULL DEFAULT 1,
    reset_day_of_month INT DEFAULT 1,
    metadata JSONB DEFAULT '{}',
    enforcement_action VARCHAR(20) NOT NULL DEFAULT 'DENY' CHECK (enforcement_action IN ('DENY', 'WARN', 'ALLOW_OVERAGE')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    updated_by UUID
);

CREATE UNIQUE INDEX uk_plan_quotas_plan_code ON plan_quotas (plan_id, quota_code);
CREATE INDEX idx_plan_quotas_plan ON plan_quotas (plan_id);
CREATE INDEX idx_plan_quotas_code ON plan_quotas (quota_code);

CREATE TRIGGER update_plan_quotas_updated_at
    BEFORE UPDATE ON plan_quotas
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

ALTER TABLE plan_quotas ENABLE ROW LEVEL SECURITY;

CREATE POLICY tenant_isolation_plan_quotas ON plan_quotas
    FOR ALL USING (true);

CREATE POLICY platform_admin_plan_quotas ON plan_quotas
    FOR ALL USING (current_setting('app.current_role', true) = 'PLATFORM_SUPER_ADMIN');

-- ============================================================================
-- Seed Default Plans
-- ============================================================================

INSERT INTO subscription_plans (code, name, description, plan_type, active, monthly_price, annual_price, currency_code) VALUES
('TRIAL', 'Trial Plan', 'Free trial with limited features', 'TRIAL', true, 0, 0, 'USD'),
('STARTER', 'Starter Plan', 'Basic features for small teams', 'STARTER', true, 49.00, 490.00, 'USD'),
('PROFESSIONAL', 'Professional Plan', 'Full features for growing businesses', 'PROFESSIONAL', true, 149.00, 1490.00, 'USD'),
('ENTERPRISE', 'Enterprise Plan', 'Unlimited scale with premium support', 'ENTERPRISE', true, 499.00, 4990.00, 'USD')
ON CONFLICT (code) DO NOTHING;

-- Insert plan features for STARTER
WITH starter AS (SELECT id FROM subscription_plans WHERE code = 'STARTER')
INSERT INTO plan_features (plan_id, feature_code, feature_name, included) VALUES
((SELECT id FROM starter), 'ai_assistant', 'AI Assistant', true),
((SELECT id FROM starter), 'knowledge_hub', 'Knowledge Hub', true),
((SELECT id FROM starter), 'forecasting', 'Demand Forecasting', false),
((SELECT id FROM starter), 'inventory_intelligence', 'Inventory Intelligence', false),
((SELECT id FROM starter), 'procurement_intelligence', 'Procurement Intelligence', false),
((SELECT id FROM starter), 'executive_intelligence', 'Executive Intelligence', false),
((SELECT id FROM starter), 'store_ops', 'Store Operations', true),
((SELECT id FROM starter), 'ai_agents', 'AI Agents', false),
((SELECT id FROM starter), 'integrations', 'Integrations', false),
((SELECT id FROM starter), 'audit_compliance', 'Audit & Compliance', true)
ON CONFLICT DO NOTHING;

-- Insert plan features for PROFESSIONAL
WITH prof AS (SELECT id FROM subscription_plans WHERE code = 'PROFESSIONAL')
INSERT INTO plan_features (plan_id, feature_code, feature_name, included) VALUES
((SELECT id FROM prof), 'ai_assistant', 'AI Assistant', true),
((SELECT id FROM prof), 'knowledge_hub', 'Knowledge Hub', true),
((SELECT id FROM prof), 'forecasting', 'Demand Forecasting', true),
((SELECT id FROM prof), 'inventory_intelligence', 'Inventory Intelligence', true),
((SELECT id FROM prof), 'procurement_intelligence', 'Procurement Intelligence', true),
((SELECT id FROM prof), 'executive_intelligence', 'Executive Intelligence', false),
((SELECT id FROM prof), 'store_ops', 'Store Operations', true),
((SELECT id FROM prof), 'ai_agents', 'AI Agents', false),
((SELECT id FROM prof), 'integrations', 'Integrations', true),
((SELECT id FROM prof), 'audit_compliance', 'Audit & Compliance', true)
ON CONFLICT DO NOTHING;

-- Insert plan features for ENTERPRISE
WITH ent AS (SELECT id FROM subscription_plans WHERE code = 'ENTERPRISE')
INSERT INTO plan_features (plan_id, feature_code, feature_name, included) VALUES
((SELECT id FROM ent), 'ai_assistant', 'AI Assistant', true),
((SELECT id FROM ent), 'knowledge_hub', 'Knowledge Hub', true),
((SELECT id FROM ent), 'forecasting', 'Demand Forecasting', true),
((SELECT id FROM ent), 'inventory_intelligence', 'Inventory Intelligence', true),
((SELECT id FROM ent), 'procurement_intelligence', 'Procurement Intelligence', true),
((SELECT id FROM ent), 'executive_intelligence', 'Executive Intelligence', true),
((SELECT id FROM ent), 'store_ops', 'Store Operations', true),
((SELECT id FROM ent), 'ai_agents', 'AI Agents', true),
((SELECT id FROM ent), 'integrations', 'Integrations', true),
((SELECT id FROM ent), 'audit_compliance', 'Audit & Compliance', true)
ON CONFLICT DO NOTHING;

-- Insert quotas for STARTER
WITH starter AS (SELECT id FROM subscription_plans WHERE code = 'STARTER')
INSERT INTO plan_quotas (plan_id, quota_code, quota_name, limit_value, period_type, period_value, enforcement_action) VALUES
((SELECT id FROM starter), 'api_calls', 'API Calls per Month', 10000, 'MONTHLY', 1, 'DENY'),
((SELECT id FROM starter), 'ai_tokens', 'AI Tokens per Month', 50000, 'MONTHLY', 1, 'WARN'),
((SELECT id FROM starter), 'storage_gb', 'Storage (GB)', 5, 'MONTHLY', 1, 'DENY'),
((SELECT id FROM starter), 'users', 'Active Users', 10, 'MONTHLY', 1, 'DENY'),
((SELECT id FROM starter), 'stores', 'Managed Stores', 5, 'MONTHLY', 1, 'DENY')
ON CONFLICT DO NOTHING;

-- Insert quotas for PROFESSIONAL
WITH prof AS (SELECT id FROM subscription_plans WHERE code = 'PROFESSIONAL')
INSERT INTO plan_quotas (plan_id, quota_code, quota_name, limit_value, period_type, period_value, enforcement_action) VALUES
((SELECT id FROM prof), 'api_calls', 'API Calls per Month', 100000, 'MONTHLY', 1, 'DENY'),
((SELECT id FROM prof), 'ai_tokens', 'AI Tokens per Month', 500000, 'MONTHLY', 1, 'WARN'),
((SELECT id FROM prof), 'storage_gb', 'Storage (GB)', 50, 'MONTHLY', 1, 'DENY'),
((SELECT id FROM prof), 'users', 'Active Users', 50, 'MONTHLY', 1, 'DENY'),
((SELECT id FROM prof), 'stores', 'Managed Stores', 25, 'MONTHLY', 1, 'DENY')
ON CONFLICT DO NOTHING;

-- Insert quotas for ENTERPRISE
WITH ent AS (SELECT id FROM subscription_plans WHERE code = 'ENTERPRISE')
INSERT INTO plan_quotas (plan_id, quota_code, quota_name, limit_value, period_type, period_value, enforcement_action) VALUES
((SELECT id FROM ent), 'api_calls', 'API Calls per Month', 1000000, 'MONTHLY', 1, 'ALLOW_OVERAGE'),
((SELECT id FROM ent), 'ai_tokens', 'AI Tokens per Month', 5000000, 'MONTHLY', 1, 'ALLOW_OVERAGE'),
((SELECT id FROM ent), 'storage_gb', 'Storage (GB)', 500, 'MONTHLY', 1, 'ALLOW_OVERAGE'),
((SELECT id FROM ent), 'users', 'Active Users', 500, 'MONTHLY', 1, 'ALLOW_OVERAGE'),
((SELECT id FROM ent), 'stores', 'Managed Stores', 250, 'MONTHLY', 1, 'ALLOW_OVERAGE')
ON CONFLICT DO NOTHING;