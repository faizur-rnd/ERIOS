-- Priority 1: Security, RLS, and Native IAM Remediation
-- 1. Replace V44 fail-open NULL tenant_id bypass with explicit transaction-local app.bootstrap_mode
-- 2. Re-enable FORCE ROW LEVEL SECURITY revoked in V45
-- 3. Restore RLS policies dropped by V31 on IAM join/audit and CMS tables
-- 4. Fix V41 policies checking non-existent app.current_role
-- 5. Add resolve_active_user_identity_by_id(UUID) for Native/Dev JWT subjects
-- 6. Add password_reset_tokens table for Native IAM password recovery
-- 7. Seed missing RBAC permission codes used by controllers

-- ============================================================================
-- 1 & 2. Re-harden Core Tables from V44/V45
-- ============================================================================

DROP POLICY IF EXISTS tenants_access ON tenants;
DROP POLICY IF EXISTS countries_access ON countries;
DROP POLICY IF EXISTS legal_entities_access ON legal_entities;
DROP POLICY IF EXISTS regions_access ON regions;
DROP POLICY IF EXISTS stores_access ON stores;
DROP POLICY IF EXISTS departments_access ON departments;
DROP POLICY IF EXISTS store_departments_access ON store_departments;
DROP POLICY IF EXISTS user_store_assignments_access ON user_store_assignments;
DROP POLICY IF EXISTS roles_access ON roles;
DROP POLICY IF EXISTS keycloak_role_mappings_access ON keycloak_role_mappings;

CREATE POLICY tenants_access ON tenants
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%'
        OR id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY countries_access ON countries
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY legal_entities_access ON legal_entities
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY regions_access ON regions
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY stores_access ON stores
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR (
            tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            AND (
                id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
                OR id IN (SELECT unnest(get_user_store_ids(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                )))
                OR has_cross_store_access(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                    'stores:read',
                    'STORE',
                    id
                )
                OR region_id = NULLIF(current_setting('app.current_region_id', true), '')::uuid
                OR legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
            )
        )
    );

CREATE POLICY departments_access ON departments
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY store_departments_access ON store_departments
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
        OR store_id IN (SELECT unnest(get_user_store_ids(
            NULLIF(current_setting('app.current_user_id', true), '')::uuid,
            NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )))
    );

CREATE POLICY user_store_assignments_access ON user_store_assignments
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY roles_access ON roles
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

CREATE POLICY keycloak_role_mappings_access ON keycloak_role_mappings
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

ALTER TABLE tenants FORCE ROW LEVEL SECURITY;
ALTER TABLE countries FORCE ROW LEVEL SECURITY;
ALTER TABLE legal_entities FORCE ROW LEVEL SECURITY;
ALTER TABLE regions FORCE ROW LEVEL SECURITY;
ALTER TABLE stores FORCE ROW LEVEL SECURITY;
ALTER TABLE departments FORCE ROW LEVEL SECURITY;
ALTER TABLE store_departments FORCE ROW LEVEL SECURITY;
ALTER TABLE user_store_assignments FORCE ROW LEVEL SECURITY;
ALTER TABLE roles FORCE ROW LEVEL SECURITY;
ALTER TABLE keycloak_role_mappings FORCE ROW LEVEL SECURITY;

-- ============================================================================
-- 3. Restore RLS Policies Dropped by V31 on IAM & CMS Tables
-- ============================================================================

DROP POLICY IF EXISTS users_access ON users;
CREATE POLICY users_access ON users
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
        OR (
            tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            AND (
                id IN (
                    SELECT user_id FROM tenant_memberships
                    WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                )
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
                OR id IN (
                    SELECT user_id FROM user_store_assignments
                    WHERE store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
                    AND is_active = true
                )
            )
        )
    );

DROP POLICY IF EXISTS tenant_memberships_access ON tenant_memberships;
CREATE POLICY tenant_memberships_access ON tenant_memberships
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR (
            tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            AND (
                user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
            )
        )
    );

DROP POLICY IF EXISTS role_permissions_access ON role_permissions;
CREATE POLICY role_permissions_access ON role_permissions
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR EXISTS (
            SELECT 1 FROM roles r
            WHERE r.id = role_permissions.role_id
            AND r.tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )
    );

DROP POLICY IF EXISTS user_roles_access ON user_roles;
CREATE POLICY user_roles_access ON user_roles
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
        OR EXISTS (
            SELECT 1 FROM roles r
            WHERE r.id = user_roles.role_id
            AND r.tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )
    );

DROP POLICY IF EXISTS cross_store_permissions_access ON cross_store_permissions;
CREATE POLICY cross_store_permissions_access ON cross_store_permissions
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
        OR EXISTS (
            SELECT 1 FROM users u
            WHERE u.id = cross_store_permissions.user_id
            AND u.tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )
    );

DROP POLICY IF EXISTS role_assignment_audit_access ON role_assignment_audit;
CREATE POLICY role_assignment_audit_access ON role_assignment_audit
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR EXISTS (
            SELECT 1 FROM users u
            WHERE u.id = role_assignment_audit.user_id
            AND u.tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )
    );

-- Corporate Website & Global CMS Catalog Tables (read-public + admin-write)
DO $$
DECLARE
    tbl text;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'supported_locales', 'cms_countries', 'corporate_profiles', 'corporate_pages',
        'page_sections', 'business_categories', 'business_divisions', 'business_capabilities',
        'business_services', 'business_locations', 'brand_categories', 'cms_brands',
        'business_brands', 'news_categories', 'news_articles', 'article_businesses',
        'article_brands', 'career_vacancies', 'governance_documents', 'leadership_profiles',
        'corporate_initiatives', 'corporate_milestones', 'media_assets', 'cms_modules',
        'cms_store_profiles'
    ]
    LOOP
        IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname = 'public' AND tablename = tbl) THEN
            EXECUTE format('DROP POLICY IF EXISTS %I_public_read ON %I', tbl, tbl);
            EXECUTE format('DROP POLICY IF EXISTS %I_admin_write ON %I', tbl, tbl);
            EXECUTE format('CREATE POLICY %I_public_read ON %I FOR SELECT USING (true)', tbl, tbl);
            EXECUTE format($pol$
                CREATE POLICY %I_admin_write ON %I
                FOR ALL
                USING (
                    NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
                    OR COALESCE(current_setting('app.current_user_roles', true), '') ~ '(CMS_|TENANT_ADMIN|PLATFORM_SUPER_ADMIN|SUPER_ADMIN|ADMIN|BUSINESS_MANAGER|BRAND_MANAGER)'
                )
                WITH CHECK (
                    NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
                    OR COALESCE(current_setting('app.current_user_roles', true), '') ~ '(CMS_|TENANT_ADMIN|PLATFORM_SUPER_ADMIN|SUPER_ADMIN|ADMIN|BUSINESS_MANAGER|BRAND_MANAGER)'
                )
            $pol$, tbl, tbl);
        END IF;
    END LOOP;
END $$;

-- CMS Public Lead / Application Submission Tables (anonymous INSERT, admin SELECT/UPDATE/DELETE)
DO $$
DECLARE
    tbl text;
BEGIN
    FOREACH tbl IN ARRAY ARRAY['contact_enquiries', 'job_applications']
    LOOP
        IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname = 'public' AND tablename = tbl) THEN
            EXECUTE format('DROP POLICY IF EXISTS %I_public_insert ON %I', tbl, tbl);
            EXECUTE format('DROP POLICY IF EXISTS %I_admin_manage ON %I', tbl, tbl);
            EXECUTE format('CREATE POLICY %I_public_insert ON %I FOR INSERT WITH CHECK (true)', tbl, tbl);
            EXECUTE format($pol$
                CREATE POLICY %I_admin_manage ON %I
                FOR ALL
                USING (
                    NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
                    OR COALESCE(current_setting('app.current_user_roles', true), '') ~ '(CMS_|TENANT_ADMIN|PLATFORM_SUPER_ADMIN|SUPER_ADMIN|ADMIN|ANALYST)'
                )
                WITH CHECK (
                    NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
                    OR COALESCE(current_setting('app.current_user_roles', true), '') ~ '(CMS_|TENANT_ADMIN|PLATFORM_SUPER_ADMIN|SUPER_ADMIN|ADMIN|ANALYST)'
                )
            $pol$, tbl, tbl);
        END IF;
    END LOOP;
END $$;

-- CMS Internal Workflow & Audit Tables (admin-only)
DO $$
DECLARE
    tbl text;
BEGIN
    FOREACH tbl IN ARRAY ARRAY['enquiry_comments', 'cms_audit_logs', 'content_revisions', 'content_approvals', 'approval_transitions']
    LOOP
        IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname = 'public' AND tablename = tbl) THEN
            EXECUTE format('DROP POLICY IF EXISTS %I_admin_only ON %I', tbl, tbl);
            EXECUTE format($pol$
                CREATE POLICY %I_admin_only ON %I
                FOR ALL
                USING (
                    NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
                    OR COALESCE(current_setting('app.current_user_roles', true), '') ~ '(CMS_|TENANT_ADMIN|PLATFORM_SUPER_ADMIN|SUPER_ADMIN|ADMIN|ANALYST)'
                )
                WITH CHECK (
                    NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
                    OR COALESCE(current_setting('app.current_user_roles', true), '') ~ '(CMS_|TENANT_ADMIN|PLATFORM_SUPER_ADMIN|SUPER_ADMIN|ADMIN|ANALYST)'
                )
            $pol$, tbl, tbl);
        END IF;
    END LOOP;
END $$;

-- ============================================================================
-- 4. Fix V41 Policies (app.current_user_roles instead of app.current_role)
-- ============================================================================

DROP POLICY IF EXISTS platform_admin_entitlements ON entitlements;
CREATE POLICY platform_admin_entitlements ON entitlements
    FOR ALL USING (COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%');

DROP POLICY IF EXISTS platform_admin_quotas ON quotas;
CREATE POLICY platform_admin_quotas ON quotas
    FOR ALL USING (COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%');

DROP POLICY IF EXISTS platform_admin_usages ON usages;
CREATE POLICY platform_admin_usages ON usages
    FOR ALL USING (COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%');

DROP POLICY IF EXISTS platform_admin_plans ON subscription_plans;
CREATE POLICY platform_admin_plans ON subscription_plans
    FOR ALL USING (COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%');

DROP POLICY IF EXISTS platform_admin_plan_features ON plan_features;
CREATE POLICY platform_admin_plan_features ON plan_features
    FOR ALL USING (COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%');

DROP POLICY IF EXISTS platform_admin_plan_quotas ON plan_quotas;
CREATE POLICY platform_admin_plan_quotas ON plan_quotas
    FOR ALL USING (COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PLATFORM_SUPER_ADMIN%');

-- ============================================================================
-- 5. Pre-RLS User Resolution by Canonical UUID (Native IAM / Dev Tokens)
-- ============================================================================

CREATE OR REPLACE FUNCTION public.resolve_active_user_identity_by_id(p_user_id UUID)
RETURNS TABLE (
    user_id UUID,
    tenant_id UUID,
    external_id VARCHAR,
    status VARCHAR,
    email VARCHAR,
    username VARCHAR
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, public
AS $$
BEGIN
    RETURN QUERY
    SELECT u.id, u.tenant_id, u.external_id, u.status, u.email, u.username
    FROM public.users AS u
    WHERE u.id = p_user_id;
END;
$$;

REVOKE ALL ON FUNCTION public.resolve_active_user_identity_by_id(UUID) FROM PUBLIC;

-- ============================================================================
-- 6. Native IAM Password Reset Tokens
-- ============================================================================

CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_password_reset_tokens_user ON password_reset_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_password_reset_tokens_expires ON password_reset_tokens(expires_at);

ALTER TABLE password_reset_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE password_reset_tokens FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS password_reset_tokens_access ON password_reset_tokens;
CREATE POLICY password_reset_tokens_access ON password_reset_tokens
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        OR user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
    );

-- ============================================================================
-- 7. Seed Missing Permissions Checked by Controllers
-- ============================================================================

INSERT INTO permissions (code, name, description, category, resource, action, is_system) VALUES
    ('stores:delete', 'Delete Stores', 'Archive or delete store locations', 'stores', 'stores', 'delete', true),
    ('roles:read', 'View Roles', 'View roles and permission assignments', 'users', 'roles', 'read', true),
    ('roles:write', 'Manage Roles', 'Create and edit roles and permission assignments', 'users', 'roles', 'write', true),
    ('tenants:read', 'View Tenants', 'View tenant details and registered client applications', 'tenants', 'tenants', 'read', true),
    ('tenants:write', 'Manage Tenants', 'Manage tenant configuration and OAuth applications', 'tenants', 'tenants', 'write', true),
    ('audit:view', 'View Audit & GRC', 'View audit logs, compliance policies, and risks', 'compliance', 'audit', 'view', true),
    ('audit:configure', 'Configure Audit & GRC', 'Manage compliance policies, risks, and retention settings', 'compliance', 'audit', 'configure', true),
    ('access-review:view', 'View Access Reviews', 'View periodic access review campaigns', 'compliance', 'access-review', 'view', true),
    ('access-review:create', 'Create Access Reviews', 'Create periodic access review campaigns', 'compliance', 'access-review', 'create', true),
    ('access-review:manage', 'Manage Access Reviews', 'Launch, cancel, and complete access reviews', 'compliance', 'access-review', 'manage', true),
    ('access-review:decide', 'Decide Access Reviews', 'Submit approve/revoke access review decisions', 'compliance', 'access-review', 'decide', true),
    ('subscriptions:read', 'View Subscriptions', 'View tenant subscription and billing status', 'billing', 'subscriptions', 'read', true),
    ('subscriptions:write', 'Manage Subscriptions', 'Create, upgrade, pause, resume, or cancel subscriptions', 'billing', 'subscriptions', 'write', true),
    ('invoices:read', 'View Invoices', 'View tenant billing invoices', 'billing', 'invoices', 'read', true),
    ('invoices:write', 'Pay Invoices', 'Pay and settle billing invoices', 'billing', 'invoices', 'write', true),
    ('payments:read', 'View Payments', 'View payment transaction history', 'billing', 'payments', 'read', true),
    ('entitlements:read', 'View Entitlements', 'View tenant feature entitlements', 'billing', 'entitlements', 'read', true),
    ('entitlements:write', 'Manage Entitlements', 'Grant or revoke tenant feature entitlements', 'billing', 'entitlements', 'write', true),
    ('quotas:read', 'View Quotas', 'View tenant usage quotas and metrics', 'billing', 'quotas', 'read', true),
    ('quotas:write', 'Manage Quotas', 'Configure and record usage quotas', 'billing', 'quotas', 'write', true),
    ('analytics:read', 'View Analytics', 'View operational, sales, and store analytics', 'analytics', 'analytics', 'read', true),
    ('executive:view', 'View Executive Analytics', 'View executive summary intelligence dashboards', 'analytics', 'executive', 'view', true),
    ('forecasting:view', 'View Demand Forecasting', 'View demand forecasting pipelines and metrics', 'ai', 'forecasting', 'view', true),
    ('platform:admin', 'Platform Administration', 'Execute platform-wide administrative tasks', 'platform', 'platform', 'admin', true),
    ('feature-flags:read', 'View Feature Flags', 'View global and tenant feature flag states', 'platform', 'feature-flags', 'read', true),
    ('feature-flags:write', 'Manage Feature Flags', 'Toggle and configure feature flags', 'platform', 'feature-flags', 'write', true)
ON CONFLICT (code) DO NOTHING;

-- ============================================================================
-- 8. Grants for Non-Superuser Application Role
-- ============================================================================

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO retail_app_user;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO retail_app_user;
        GRANT EXECUTE ON FUNCTION public.resolve_active_user_identity(VARCHAR) TO retail_app_user;
        GRANT EXECUTE ON FUNCTION public.resolve_active_user_identity_by_id(UUID) TO retail_app_user;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT SELECT ON password_reset_tokens TO retail_auditor;
    END IF;
END $$;
