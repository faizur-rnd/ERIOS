-- Enterprise Retail Intelligence Platform - Permissions & Roles
-- Version: 2.0.0
-- Description: Core permission system tables and default data

-- ============================================================================
-- PERMISSIONS CATALOG
-- ============================================================================

CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(100) NOT NULL UNIQUE,  -- e.g., 'stores:read', 'users:write'
    name VARCHAR(255) NOT NULL,
    description TEXT,
    category VARCHAR(50) NOT NULL,      -- 'stores', 'users', 'products', 'inventory', 'procurement', 'ai', etc.
    resource VARCHAR(50) NOT NULL,      -- 'stores', 'products', 'users', etc.
    action VARCHAR(50) NOT NULL,        -- 'read', 'write', 'approve', 'admin', etc.
    is_system BOOLEAN DEFAULT false,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_permissions_category ON permissions(category);
CREATE INDEX idx_permissions_resource_action ON permissions(resource, action);

-- ============================================================================
-- ROLES (tenant-scoped, extensible beyond tenant_memberships.role)
-- ============================================================================

CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_system BOOLEAN DEFAULT false,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (tenant_id, code)
);

CREATE INDEX idx_roles_tenant ON roles(tenant_id);

-- ============================================================================
-- ROLE <-> PERMISSION MAPPING (with organizational scope)
-- ============================================================================

CREATE TABLE role_permissions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    scope_type VARCHAR(30) NOT NULL,    -- 'PLATFORM', 'TENANT', 'COUNTRY', 'REGION', 'LEGAL_ENTITY', 'STORE', 'DEPARTMENT'
    scope_id UUID,                      -- NULL = all within tenant
    granted_by UUID REFERENCES users(id),
    granted_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (role_id, permission_id, scope_type, scope_id)
);

CREATE INDEX idx_role_permissions_role ON role_permissions(role_id);
CREATE INDEX idx_role_permissions_permission ON role_permissions(permission_id);
CREATE INDEX idx_role_permissions_scope ON role_permissions(scope_type, scope_id);

-- ============================================================================
-- USER <-> ROLE ASSIGNMENTS (extends tenant_memberships with scopes)
-- ============================================================================

CREATE TABLE user_roles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    scope_type VARCHAR(30) NOT NULL,    -- 'PLATFORM', 'TENANT', 'COUNTRY', 'REGION', 'LEGAL_ENTITY', 'STORE', 'DEPARTMENT'
    scope_id UUID,                      -- NULL = all within tenant
    assigned_by UUID REFERENCES users(id),
    assigned_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ,
    is_active BOOLEAN DEFAULT true,
    UNIQUE (user_id, role_id, scope_type, scope_id)
);

CREATE INDEX idx_user_roles_user ON user_roles(user_id);
CREATE INDEX idx_user_roles_role ON user_roles(role_id);
CREATE INDEX idx_user_roles_scope ON user_roles(scope_type, scope_id);
CREATE INDEX idx_user_roles_active ON user_roles(user_id, is_active) WHERE is_active = true;

-- ============================================================================
-- CROSS-STORE PERMISSIONS (explicit grants across store boundaries)
-- ============================================================================

CREATE TABLE cross_store_permissions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    permission_code VARCHAR(100) NOT NULL,
    scope_type VARCHAR(30) NOT NULL,    -- 'REGION', 'COUNTRY', 'LEGAL_ENTITY', 'TENANT'
    scope_id UUID NOT NULL,
    granted_by UUID REFERENCES users(id),
    granted_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ,
    is_active BOOLEAN DEFAULT true,
    UNIQUE (user_id, permission_code, scope_type, scope_id)
);

CREATE INDEX idx_cross_store_permissions_user ON cross_store_permissions(user_id);
CREATE INDEX idx_cross_store_permissions_scope ON cross_store_permissions(scope_type, scope_id);
CREATE INDEX idx_cross_store_permissions_active ON cross_store_permissions(user_id, is_active) WHERE is_active = true;

-- ============================================================================
-- DEFAULT PERMISSIONS SEED DATA
-- ============================================================================

-- Core Platform Permissions
INSERT INTO permissions (code, name, description, category, resource, action, is_system) VALUES
-- Tenants
('tenants:read', 'View Tenants', 'View tenant list and details', 'tenants', 'tenants', 'read', true),
('tenants:write', 'Manage Tenants', 'Create and update tenants', 'tenants', 'tenants', 'write', true),
-- Users
('users:read', 'View Users', 'View users in scope', 'users', 'users', 'read', true),
('users:write', 'Manage Users', 'Create and update users', 'users', 'users', 'write', true),
-- Stores
('stores:read', 'View Stores', 'View stores in scope', 'stores', 'stores', 'read', true),
('stores:write', 'Manage Stores', 'Create and update stores', 'stores', 'stores', 'write', true),
-- Products
('products:read', 'View Products', 'View products in scope', 'products', 'products', 'read', true),
('products:write', 'Manage Products', 'Create and update products', 'products', 'products', 'write', true),
-- Inventory
('inventory:read', 'View Inventory', 'View inventory levels', 'inventory', 'inventory', 'read', true),
('inventory:write', 'Manage Inventory', 'Adjust inventory', 'inventory', 'inventory', 'write', true),
-- Procurement
('procurement:read', 'View Procurement', 'View purchase orders', 'procurement', 'procurement', 'read', true),
('procurement:write', 'Manage Procurement', 'Create and update POs', 'procurement', 'procurement', 'write', true),
-- Suppliers
('suppliers:read', 'View Suppliers', 'View suppliers', 'suppliers', 'suppliers', 'read', true),
('suppliers:write', 'Manage Suppliers', 'Manage suppliers', 'suppliers', 'suppliers', 'write', true),
-- Analytics
('analytics:read', 'View Analytics', 'View dashboards and reports', 'analytics', 'analytics', 'read', true),
('analytics:write', 'Configure Analytics', 'Configure dashboards', 'analytics', 'analytics', 'write', true),
-- AI
('ai:read', 'Use AI Features', 'Use AI features (read)', 'ai', 'ai', 'read', true),
('ai:write', 'Configure AI', 'Configure AI features', 'ai', 'ai', 'write', true),
-- Documents
('documents:read', 'View Documents', 'View documents', 'documents', 'documents', 'read', true),
('documents:write', 'Manage Documents', 'Upload and manage documents', 'documents', 'documents', 'write', true),
-- Workflows
('workflows:read', 'View Workflows', 'View workflows', 'workflows', 'workflows', 'read', true),
('workflows:write', 'Manage Workflows', 'Manage workflows', 'workflows', 'workflows', 'write', true),
-- Admin
('admin:read', 'View Admin Settings', 'View admin settings', 'admin', 'admin', 'read', true),
('admin:write', 'Configure Admin', 'Configure admin settings', 'admin', 'admin', 'write', true);

-- Retail Corp Module Permissions
INSERT INTO permissions (code, name, description, category, resource, action, is_system) VALUES
-- AI Assistant
('ai_assistant:view', 'View AI Assistant', 'View assistant UI', 'ai_assistant', 'ai_assistant', 'view', true),
('ai_assistant:use', 'Use AI Assistant', 'Chat with assistant', 'ai_assistant', 'ai_assistant', 'use', true),
('ai_assistant:configure', 'Configure AI Assistant', 'Configure prompts and models', 'ai_assistant', 'ai_assistant', 'configure', true),
('ai_assistant:admin', 'Admin AI Assistant', 'Full AI Assistant admin access', 'ai_assistant', 'ai_assistant', 'admin', true),
-- Knowledge Hub
('knowledge:view', 'View Knowledge', 'View articles', 'knowledge', 'knowledge', 'view', true),
('knowledge:create', 'Create Knowledge', 'Create articles', 'knowledge', 'knowledge', 'create', true),
('knowledge:edit', 'Edit Knowledge', 'Edit articles', 'knowledge', 'knowledge', 'edit', true),
('knowledge:publish', 'Publish Knowledge', 'Publish articles', 'knowledge', 'knowledge', 'publish', true),
('knowledge:admin', 'Admin Knowledge Hub', 'Full Knowledge Hub admin access', 'knowledge', 'knowledge', 'admin', true),
-- Demand Forecasting
('forecasting:view', 'View Forecasts', 'View demand forecasts', 'forecasting', 'forecasting', 'view', true),
('forecasting:run', 'Run Forecasts', 'Trigger forecast generation', 'forecasting', 'forecasting', 'run', true),
('forecasting:configure', 'Configure Forecasting', 'Configure forecast models', 'forecasting', 'forecasting', 'configure', true),
('forecasting:admin', 'Admin Forecasting', 'Full Forecasting admin access', 'forecasting', 'forecasting', 'admin', true),
-- Inventory Intelligence
('inventory:intelligence:view', 'View Inventory Intelligence', 'View AI inventory insights', 'inventory_intelligence', 'inventory', 'view', true),
('inventory:intelligence:adjust', 'Adjust Inventory (AI)', 'AI-assisted inventory adjustments', 'inventory_intelligence', 'inventory', 'adjust', true),
('inventory:intelligence:transfer', 'Transfer Inventory (AI)', 'Cross-store transfers', 'inventory_intelligence', 'inventory', 'transfer', true),
('inventory:intelligence:admin', 'Admin Inventory Intelligence', 'Full Inventory Intelligence admin', 'inventory_intelligence', 'inventory', 'admin', true),
-- Procurement Intelligence
('procurement:intelligence:view', 'View Procurement Intelligence', 'View AI procurement insights', 'procurement_intelligence', 'procurement', 'view', true),
('procurement:intelligence:create_po', 'Create PO (AI)', 'Create purchase orders with AI', 'procurement_intelligence', 'procurement', 'create_po', true),
('procurement:intelligence:approve_po', 'Approve PO (AI)', 'Approve purchase orders', 'procurement_intelligence', 'procurement', 'approve_po', true),
('procurement:intelligence:admin', 'Admin Procurement Intelligence', 'Full Procurement Intelligence admin', 'procurement_intelligence', 'procurement', 'admin', true),
-- Executive Intelligence
('executive:view', 'View Executive Dashboards', 'View executive intelligence', 'executive', 'executive', 'view', true),
('executive:export', 'Export Executive Reports', 'Export executive reports', 'executive', 'executive', 'export', true),
('executive:configure', 'Configure Executive Intelligence', 'Configure KPIs', 'executive', 'executive', 'configure', true),
-- Store Operations
('store_ops:view', 'View Store Operations', 'View tasks and shifts', 'store_ops', 'store_ops', 'view', true),
('store_ops:manage_tasks', 'Manage Store Tasks', 'Manage operational tasks', 'store_ops', 'store_ops', 'manage_tasks', true),
('store_ops:manage_shifts', 'Manage Store Shifts', 'Manage shift schedules', 'store_ops', 'store_ops', 'manage_shifts', true),
('store_ops:admin', 'Admin Store Operations', 'Full Store Operations admin', 'store_ops', 'store_ops', 'admin', true),
-- AI Agents
('agents:view', 'View AI Agents', 'View agent status', 'agents', 'agents', 'view', true),
('agents:trigger', 'Trigger AI Agents', 'Trigger agent execution', 'agents', 'agents', 'trigger', true),
('agents:configure', 'Configure AI Agents', 'Configure agents', 'agents', 'agents', 'configure', true),
('agents:admin', 'Admin AI Agents', 'Full AI Agents admin', 'agents', 'agents', 'admin', true),
-- Integrations
('integrations:view', 'View Integrations', 'View integration status', 'integrations', 'integrations', 'view', true),
('integrations:configure', 'Configure Integrations', 'Configure integrations', 'integrations', 'integrations', 'configure', true),
('integrations:test', 'Test Integrations', 'Test integration connections', 'integrations', 'integrations', 'test', true),
('integrations:admin', 'Admin Integrations', 'Full Integrations admin', 'integrations', 'integrations', 'admin', true),
-- Audit & Compliance
('audit:view', 'View Audit Logs', 'View audit events', 'audit', 'audit', 'view', true),
('audit:export', 'Export Audit Data', 'Export audit records', 'audit', 'audit', 'export', true),
('audit:configure', 'Configure Audit', 'Configure retention policies', 'audit', 'audit', 'configure', true),
('audit:admin', 'Admin Audit & Compliance', 'Full Audit admin access', 'audit', 'audit', 'admin', true);

-- ============================================================================
-- DEFAULT SYSTEM ROLES (will be created per-tenant via application logic)
-- ============================================================================

-- These are templates; actual roles created per tenant with tenant_id
-- Platform roles (no tenant_id - system level)
-- Role codes: PLATFORM_SUPER_ADMIN, PLATFORM_AUDITOR
-- Corporate roles: CORPORATE_ADMIN, GROUP_ADMIN, TENANT_ADMIN
-- Operational roles: COUNTRY_MANAGER, REGIONAL_MANAGER, STORE_MANAGER, STORE_EMPLOYEE
-- Functional roles: INVENTORY_MANAGER, PROCUREMENT_MANAGER, FINANCE_MANAGER, ANALYST, AUDITOR

-- ============================================================================
-- ENABLE ROW LEVEL SECURITY
-- ============================================================================

ALTER TABLE permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE role_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE cross_store_permissions ENABLE ROW LEVEL SECURITY;

-- Permissions: visible to all authenticated users (read-only catalog)
CREATE POLICY permissions_read ON permissions
    USING (true);

-- Roles: tenant isolation
CREATE POLICY roles_tenant_isolation ON roles
    USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid);

-- Role permissions: tenant isolation via role
CREATE POLICY role_permissions_tenant_isolation ON role_permissions
    USING (role_id IN (SELECT id FROM roles WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid));

-- User roles: tenant isolation via user_roles
CREATE POLICY user_roles_tenant_isolation ON user_roles
    USING (user_id IN (
        SELECT user_id FROM tenant_memberships
        WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid
    ));

-- Cross-store permissions: tenant isolation
CREATE POLICY cross_store_permissions_tenant_isolation ON cross_store_permissions
    USING (user_id IN (
        SELECT user_id FROM tenant_memberships
        WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid
    ));

-- ============================================================================
-- UPDATED_AT TRIGGERS (applied by V1 DO block, but explicit for new tables)
-- ============================================================================

DO $$
DECLARE
    tbl text;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename IN ('permissions', 'roles', 'role_permissions', 'user_roles', 'cross_store_permissions')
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