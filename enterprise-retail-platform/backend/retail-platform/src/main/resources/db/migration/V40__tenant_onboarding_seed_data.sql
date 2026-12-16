-- V40: Tenant onboarding seed data
-- Creates default roles and settings for new tenants

-- Default tenant-level roles for onboarding
INSERT INTO roles (id, tenant_id, code, name, description, is_system, created_at, updated_at)
SELECT uuid_generate_v4(), t.id, r.code, r.name, r.description, true, NOW(), NOW()
FROM tenants t
CROSS JOIN (VALUES
    ('TENANT_ADMIN', 'Tenant Admin', 'Full administrative access to the tenant'),
    ('STORE_MANAGER', 'Store Manager', 'Manages store operations, inventory, and staff'),
    ('REGIONAL_MANAGER', 'Regional Manager', 'Manages multiple stores within a region'),
    ('COUNTRY_MANAGER', 'Country Manager', 'Manages operations across a country'),
    ('INVENTORY_MANAGER', 'Inventory Manager', 'Manages inventory levels, transfers, and optimization'),
    ('PROCUREMENT_MANAGER', 'Procurement Manager', 'Manages suppliers, purchase orders, and procurement intelligence'),
    ('FINANCE_MANAGER', 'Finance Manager', 'Manages financial reporting, budgets, and analytics'),
    ('ANALYST', 'Analyst', 'Read-only access to analytics and reports'),
    ('VIEWER', 'Viewer', 'Read-only access to tenant data')
) AS r(code, name, description)
WHERE NOT EXISTS (
    SELECT 1 FROM roles WHERE roles.tenant_id = t.id AND roles.code = r.code
);

-- Default AI settings for new tenants
UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{ai_assistant_enabled}',
    'true'
) WHERE settings IS NULL OR NOT (settings ? 'ai_assistant_enabled');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{ai_assistant_model}',
    '"gpt-4"'
) WHERE NOT (settings ? 'ai_assistant_model');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{forecasting_enabled}',
    'true'
) WHERE NOT (settings ? 'forecasting_enabled');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{inventory_intelligence_enabled}',
    'true'
) WHERE NOT (settings ? 'inventory_intelligence_enabled');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{procurement_intelligence_enabled}',
    'true'
) WHERE NOT (settings ? 'procurement_intelligence_enabled');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{executive_intelligence_enabled}',
    'true'
) WHERE NOT (settings ? 'executive_intelligence_enabled');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{store_ops_enabled}',
    'true'
) WHERE NOT (settings ? 'store_ops_enabled');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{ai_agents_enabled}',
    'false'
) WHERE NOT (settings ? 'ai_agents_enabled');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{integrations_enabled}',
    'false'
) WHERE NOT (settings ? 'integrations_enabled');

-- Default audit settings
UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{audit_retention_years}',
    '7'
) WHERE NOT (settings ? 'audit_retention_years');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{audit_real_time_alerts}',
    'true'
) WHERE NOT (settings ? 'audit_real_time_alerts');

UPDATE tenants SET settings = jsonb_set(
    COALESCE(settings, '{}'),
    '{audit_gdpr_compliance}',
    'true'
) WHERE NOT (settings ? 'audit_gdpr_compliance');