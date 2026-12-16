-- Universal authorization platform registry foundation

CREATE TABLE IF NOT EXISTS authorization_modules (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS authorization_submodules (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    module_id UUID NOT NULL REFERENCES authorization_modules(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (module_id, code)
);

CREATE TABLE IF NOT EXISTS authorization_resources (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    module_id UUID NOT NULL REFERENCES authorization_modules(id) ON DELETE CASCADE,
    submodule_id UUID REFERENCES authorization_submodules(id) ON DELETE SET NULL,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS authorization_actions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS authorization_permission_registry (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    permission_id UUID NOT NULL UNIQUE REFERENCES permissions(id) ON DELETE CASCADE,
    resource_id UUID NOT NULL REFERENCES authorization_resources(id) ON DELETE CASCADE,
    action_id UUID NOT NULL REFERENCES authorization_actions(id) ON DELETE CASCADE,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (resource_id, action_id)
);

CREATE TABLE IF NOT EXISTS authorization_role_hierarchy (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    parent_role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    child_role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, parent_role_id, child_role_id),
    CONSTRAINT chk_role_hierarchy_distinct CHECK (parent_role_id <> child_role_id)
);

CREATE TABLE IF NOT EXISTS authorization_policies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID REFERENCES tenants(id) ON DELETE CASCADE,
    code VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    definition JSONB NOT NULL,
    version INTEGER NOT NULL DEFAULT 1,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, code, version)
);

CREATE TABLE IF NOT EXISTS authorization_policy_bindings (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    policy_id UUID NOT NULL REFERENCES authorization_policies(id) ON DELETE CASCADE,
    role_id UUID REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID REFERENCES permissions(id) ON DELETE CASCADE,
    scope_type VARCHAR(30),
    scope_id UUID,
    effect VARCHAR(10) NOT NULL DEFAULT 'ALLOW',
    priority INTEGER NOT NULL DEFAULT 100,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_authorization_policy_effect CHECK (effect IN ('ALLOW', 'DENY'))
);

CREATE TABLE IF NOT EXISTS authorization_role_versions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    version INTEGER NOT NULL,
    change_reason TEXT,
    changed_by UUID REFERENCES users(id),
    checksum VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (role_id, version)
);

CREATE TABLE IF NOT EXISTS authorization_decision_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    permission_code VARCHAR(100),
    resource_code VARCHAR(100),
    action_code VARCHAR(100),
    scope_type VARCHAR(30),
    scope_id UUID,
    decision VARCHAR(10) NOT NULL,
    reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_authorization_decision CHECK (decision IN ('ALLOW', 'DENY'))
);

CREATE INDEX IF NOT EXISTS idx_auth_submodules_module ON authorization_submodules(module_id);
CREATE INDEX IF NOT EXISTS idx_auth_resources_module ON authorization_resources(module_id);
CREATE INDEX IF NOT EXISTS idx_auth_permission_registry_permission ON authorization_permission_registry(permission_id);
CREATE INDEX IF NOT EXISTS idx_auth_role_hierarchy_tenant ON authorization_role_hierarchy(tenant_id);
CREATE INDEX IF NOT EXISTS idx_auth_policy_bindings_tenant ON authorization_policy_bindings(tenant_id);
CREATE INDEX IF NOT EXISTS idx_auth_role_versions_role ON authorization_role_versions(role_id);
CREATE INDEX IF NOT EXISTS idx_auth_decision_logs_tenant_created ON authorization_decision_logs(tenant_id, created_at DESC);

INSERT INTO authorization_modules (code, name, description) VALUES
('commerce', 'Commerce', 'Commerce and retail operations'),
('identity', 'Identity', 'Users, roles and identity administration'),
('intelligence', 'Intelligence', 'Analytics and AI capabilities'),
('operations', 'Operations', 'Stores, inventory and procurement'),
('governance', 'Governance', 'Audit, compliance and workflows')
ON CONFLICT (code) DO NOTHING;

INSERT INTO authorization_actions (code, name) VALUES
('read', 'Read'), ('write', 'Write'), ('create', 'Create'), ('edit', 'Edit'),
('delete', 'Delete'), ('approve', 'Approve'), ('publish', 'Publish'),
('export', 'Export'), ('configure', 'Configure'), ('admin', 'Admin'),
('view', 'View'), ('use', 'Use'), ('trigger', 'Trigger'), ('test', 'Test'),
('adjust', 'Adjust'), ('transfer', 'Transfer'), ('run', 'Run'),
('create_po', 'Create Purchase Order'), ('approve_po', 'Approve Purchase Order'),
('manage_tasks', 'Manage Tasks'), ('manage_shifts', 'Manage Shifts')
ON CONFLICT (code) DO NOTHING;

INSERT INTO authorization_resources (module_id, code, name)
SELECT m.id, r.code, r.name
FROM authorization_modules m
JOIN (VALUES
    ('commerce', 'orders', 'Orders'),
    ('commerce', 'products', 'Products'),
    ('commerce', 'customers', 'Customers'),
    ('commerce', 'payments', 'Payments'),
    ('commerce', 'returns', 'Returns'),
    ('identity', 'users', 'Users'),
    ('identity', 'roles', 'Roles'),
    ('identity', 'permissions', 'Permissions'),
    ('operations', 'stores', 'Stores'),
    ('operations', 'inventory', 'Inventory'),
    ('operations', 'suppliers', 'Suppliers'),
    ('operations', 'procurement', 'Procurement'),
    ('intelligence', 'analytics', 'Analytics'),
    ('intelligence', 'ai', 'AI'),
    ('intelligence', 'knowledge', 'Knowledge'),
    ('intelligence', 'agents', 'AI Agents'),
    ('governance', 'audit', 'Audit'),
    ('governance', 'workflows', 'Workflows'),
    ('governance', 'integrations', 'Integrations')
) AS r(module_code, code, name) ON r.module_code = m.code
ON CONFLICT (code) DO NOTHING;

INSERT INTO authorization_permission_registry (permission_id, resource_id, action_id)
SELECT p.id, r.id, a.id
FROM permissions p
JOIN authorization_resources r ON r.code = p.resource
JOIN authorization_actions a ON a.code = p.action
ON CONFLICT (permission_id) DO NOTHING;

ALTER TABLE authorization_modules ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_submodules ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_resources ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_actions ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_permission_registry ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_role_hierarchy ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_policies ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_policy_bindings ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_role_versions ENABLE ROW LEVEL SECURITY;
ALTER TABLE authorization_decision_logs ENABLE ROW LEVEL SECURITY;

CREATE POLICY authorization_catalog_read ON authorization_modules FOR SELECT USING (true);
CREATE POLICY authorization_submodule_catalog_read ON authorization_submodules FOR SELECT USING (true);
CREATE POLICY authorization_resource_catalog_read ON authorization_resources FOR SELECT USING (true);
CREATE POLICY authorization_action_catalog_read ON authorization_actions FOR SELECT USING (true);
CREATE POLICY authorization_permission_registry_read ON authorization_permission_registry FOR SELECT USING (true);

CREATE POLICY authorization_role_hierarchy_tenant ON authorization_role_hierarchy
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
CREATE POLICY authorization_policies_tenant ON authorization_policies
    USING (tenant_id IS NULL OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
CREATE POLICY authorization_policy_bindings_tenant ON authorization_policy_bindings
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
CREATE POLICY authorization_role_versions_tenant ON authorization_role_versions
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
CREATE POLICY authorization_decision_logs_tenant ON authorization_decision_logs
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

ALTER TABLE authorization_role_hierarchy FORCE ROW LEVEL SECURITY;
ALTER TABLE authorization_policies FORCE ROW LEVEL SECURITY;
ALTER TABLE authorization_policy_bindings FORCE ROW LEVEL SECURITY;
ALTER TABLE authorization_role_versions FORCE ROW LEVEL SECURITY;
ALTER TABLE authorization_decision_logs FORCE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT ON authorization_modules, authorization_submodules, authorization_resources,
            authorization_actions, authorization_permission_registry TO retail_app_user;
        GRANT SELECT, INSERT, UPDATE, DELETE ON authorization_role_hierarchy,
            authorization_policies, authorization_policy_bindings,
            authorization_role_versions, authorization_decision_logs TO retail_app_user;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON authorization_modules, authorization_submodules, authorization_resources,
            authorization_actions, authorization_permission_registry, authorization_role_hierarchy,
            authorization_policies, authorization_policy_bindings, authorization_role_versions,
            authorization_decision_logs TO retail_auditor;
    END IF;
END $$;
