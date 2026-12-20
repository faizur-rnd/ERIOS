-- Production Security Hardening: RLS function search_path, transaction-local context,
-- delimiter-safe role checks, and least-privilege role enforcement.

-- ============================================================================
-- 1. Harden apply_rls_context SECURITY DEFINER function
--    - Pin search_path = pg_catalog, public to prevent object hijacking
--    - Switch set_config(..., TRUE) so context is strictly transaction-local
--    - Revoke default PUBLIC EXECUTE privilege
-- ============================================================================
CREATE OR REPLACE FUNCTION public.apply_rls_context(
    p_is_cross_store_request BOOLEAN,
    p_tenant_id UUID,
    p_user_id UUID,
    p_store_id UUID,
    p_region_id UUID,
    p_country_id UUID,
    p_legal_entity_id UUID,
    p_user_roles TEXT,
    p_user_permissions TEXT,
    p_is_cross_store_request_override BOOLEAN
) RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = pg_catalog, public
AS $$
BEGIN
    PERFORM pg_catalog.set_config('app.current_tenant_id', COALESCE(p_tenant_id::TEXT, ''), TRUE);
    PERFORM pg_catalog.set_config('app.current_user_id', COALESCE(p_user_id::TEXT, ''), TRUE);
    PERFORM pg_catalog.set_config('app.current_store_id', COALESCE(p_store_id::TEXT, ''), TRUE);
    PERFORM pg_catalog.set_config('app.current_region_id', COALESCE(p_region_id::TEXT, ''), TRUE);
    PERFORM pg_catalog.set_config('app.current_country_id', COALESCE(p_country_id::TEXT, ''), TRUE);
    PERFORM pg_catalog.set_config('app.current_legal_entity_id', COALESCE(p_legal_entity_id::TEXT, ''), TRUE);
    PERFORM pg_catalog.set_config('app.current_user_roles', COALESCE(p_user_roles, ''), TRUE);
    PERFORM pg_catalog.set_config('app.current_user_permissions', COALESCE(p_user_permissions, ''), TRUE);
    PERFORM pg_catalog.set_config('app.is_cross_store_request', COALESCE(p_is_cross_store_request::TEXT, 'false'), TRUE);
    IF p_is_cross_store_request_override IS NOT NULL THEN
        PERFORM pg_catalog.set_config('app.is_cross_store_request', p_is_cross_store_request_override::TEXT, TRUE);
    END IF;
END;
$$;

REVOKE ALL ON FUNCTION public.apply_rls_context(
    BOOLEAN, UUID, UUID, UUID, UUID, UUID, UUID, TEXT, TEXT, BOOLEAN
) FROM PUBLIC;

-- Helper for delimiter-safe role matching on comma-separated app.current_user_roles
CREATE OR REPLACE FUNCTION public.has_any_rls_role(p_allowed_roles TEXT[])
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SET search_path = pg_catalog, public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM pg_catalog.unnest(
            pg_catalog.string_to_array(
                COALESCE(pg_catalog.current_setting('app.current_user_roles', true), ''),
                ','
            )
        ) AS r(role_name)
        WHERE pg_catalog.btrim(r.role_name) = ANY(p_allowed_roles)
    );
$$;

REVOKE ALL ON FUNCTION public.has_any_rls_role(TEXT[]) FROM PUBLIC;

-- ============================================================================
-- 2. Replace substring LIKE '%ADMIN%' / '%PLATFORM_SUPER_ADMIN%' checks
--    with exact delimiter-safe role membership checks
-- ============================================================================

DROP POLICY IF EXISTS tenants_access ON tenants;
CREATE POLICY tenants_access ON tenants
    USING (
        NULLIF(current_setting('app.bootstrap_mode', true), '') = 'true'
        OR public.has_any_rls_role(ARRAY['PLATFORM_SUPER_ADMIN'])
        OR id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

DROP POLICY IF EXISTS stores_access ON stores;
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
                OR public.has_any_rls_role(ARRAY[
                    'PLATFORM_SUPER_ADMIN', 'SUPER_ADMIN', 'TENANT_ADMIN', 'CORPORATE_ADMIN',
                    'GROUP_ADMIN', 'ADMIN', 'COUNTRY_MANAGER', 'REGIONAL_MANAGER',
                    'STORE_MANAGER', 'STORE_OWNER', 'BUSINESS_MANAGER', 'BRAND_MANAGER'
                ])
            )
        )
    );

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
                OR public.has_any_rls_role(ARRAY[
                    'PLATFORM_SUPER_ADMIN', 'SUPER_ADMIN', 'TENANT_ADMIN', 'CORPORATE_ADMIN',
                    'GROUP_ADMIN', 'ADMIN', 'COUNTRY_MANAGER', 'REGIONAL_MANAGER',
                    'STORE_MANAGER', 'STORE_OWNER', 'HR_ADMIN', 'HR_MANAGER'
                ])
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
                OR public.has_any_rls_role(ARRAY[
                    'PLATFORM_SUPER_ADMIN', 'SUPER_ADMIN', 'TENANT_ADMIN', 'CORPORATE_ADMIN',
                    'GROUP_ADMIN', 'ADMIN', 'HR_ADMIN', 'HR_MANAGER'
                ])
            )
        )
    );

-- Tighten CMS catalog, lead, and workflow policies
DO $$
DECLARE
    tbl TEXT;
    cms_write_roles TEXT[] := ARRAY[
        'CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER',
        'TENANT_ADMIN','PLATFORM_SUPER_ADMIN','SUPER_ADMIN','ADMIN',
        'BUSINESS_MANAGER','BRAND_MANAGER'
    ];
    cms_internal_roles TEXT[] := ARRAY[
        'CMS_ADMIN','CMS_EDITOR','CMS_REVIEWER','CMS_PUBLISHER','CMS_VIEWER',
        'TENANT_ADMIN','PLATFORM_SUPER_ADMIN','SUPER_ADMIN','ADMIN','ANALYST'
    ];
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
            EXECUTE format('DROP POLICY IF EXISTS %I_admin_write ON %I', tbl, tbl);
            EXECUTE format(
                'CREATE POLICY %I_admin_write ON %I FOR ALL ' ||
                'USING (NULLIF(current_setting(''app.bootstrap_mode'', true), '''') = ''true'' OR public.has_any_rls_role(%L::text[])) ' ||
                'WITH CHECK (NULLIF(current_setting(''app.bootstrap_mode'', true), '''') = ''true'' OR public.has_any_rls_role(%L::text[]))',
                tbl, tbl, cms_write_roles, cms_write_roles
            );
        END IF;
    END LOOP;

    FOREACH tbl IN ARRAY ARRAY['contact_enquiries', 'job_applications']
    LOOP
        IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname = 'public' AND tablename = tbl) THEN
            EXECUTE format('DROP POLICY IF EXISTS %I_admin_manage ON %I', tbl, tbl);
            EXECUTE format(
                'CREATE POLICY %I_admin_manage ON %I FOR ALL ' ||
                'USING (NULLIF(current_setting(''app.bootstrap_mode'', true), '''') = ''true'' OR public.has_any_rls_role(%L::text[])) ' ||
                'WITH CHECK (NULLIF(current_setting(''app.bootstrap_mode'', true), '''') = ''true'' OR public.has_any_rls_role(%L::text[]))',
                tbl, tbl, cms_internal_roles, cms_internal_roles
            );
        END IF;
    END LOOP;

    FOREACH tbl IN ARRAY ARRAY['enquiry_comments', 'cms_audit_logs', 'content_revisions', 'content_approvals', 'approval_transitions']
    LOOP
        IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname = 'public' AND tablename = tbl) THEN
            EXECUTE format('DROP POLICY IF EXISTS %I_admin_only ON %I', tbl, tbl);
            EXECUTE format(
                'CREATE POLICY %I_admin_only ON %I FOR ALL ' ||
                'USING (NULLIF(current_setting(''app.bootstrap_mode'', true), '''') = ''true'' OR public.has_any_rls_role(%L::text[])) ' ||
                'WITH CHECK (NULLIF(current_setting(''app.bootstrap_mode'', true), '''') = ''true'' OR public.has_any_rls_role(%L::text[]))',
                tbl, tbl, cms_internal_roles, cms_internal_roles
            );
        END IF;
    END LOOP;
END $$;

-- Tighten Platform Admin & SaaS Billing policies
DO $$
DECLARE
    tbl TEXT;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'entitlements', 'quotas', 'usages', 'subscription_plans', 'plan_features', 'plan_quotas'
    ]
    LOOP
        IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname = 'public' AND tablename = tbl) THEN
            EXECUTE format('DROP POLICY IF EXISTS %I ON %I',
                CASE tbl
                    WHEN 'subscription_plans' THEN 'platform_admin_plans'
                    ELSE 'platform_admin_' || tbl
                END,
                tbl
            );
            EXECUTE format(
                'CREATE POLICY %I ON %I FOR ALL ' ||
                'USING (public.has_any_rls_role(ARRAY[''PLATFORM_SUPER_ADMIN''])) ' ||
                'WITH CHECK (public.has_any_rls_role(ARRAY[''PLATFORM_SUPER_ADMIN'']))',
                CASE tbl
                    WHEN 'subscription_plans' THEN 'platform_admin_plans'
                    ELSE 'platform_admin_' || tbl
                END,
                tbl
            );
        END IF;
    END LOOP;

    FOREACH tbl IN ARRAY ARRAY['subscriptions', 'invoices', 'payments', 'billing_webhook_events']
    LOOP
        IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname = 'public' AND tablename = tbl) THEN
            EXECUTE format('DROP POLICY IF EXISTS %I_tenant_isolation ON %I', tbl, tbl);
            EXECUTE format(
                'CREATE POLICY %I_tenant_isolation ON %I FOR ALL ' ||
                'USING (' ||
                'NULLIF(current_setting(''app.bootstrap_mode'', true), '''') = ''true'' OR ' ||
                'public.has_any_rls_role(ARRAY[''PLATFORM_SUPER_ADMIN'']) OR ' ||
                'tenant_id = NULLIF(current_setting(''app.current_tenant_id'', true), '''')::uuid' ||
                ') WITH CHECK (' ||
                'NULLIF(current_setting(''app.bootstrap_mode'', true), '''') = ''true'' OR ' ||
                'public.has_any_rls_role(ARRAY[''PLATFORM_SUPER_ADMIN'']) OR ' ||
                'tenant_id = NULLIF(current_setting(''app.current_tenant_id'', true), '''')::uuid' ||
                ')',
                tbl, tbl
            );
        END IF;
    END LOOP;
END $$;

-- ============================================================================
-- 3. Enforce least-privilege grants for runtime roles
-- ============================================================================
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        GRANT USAGE ON SCHEMA public TO retail_app_user;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO retail_app_user;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO retail_app_user;
        GRANT EXECUTE ON FUNCTION public.apply_rls_context(
            BOOLEAN, UUID, UUID, UUID, UUID, UUID, UUID, TEXT, TEXT, BOOLEAN
        ) TO retail_app_user;
        GRANT EXECUTE ON FUNCTION public.has_any_rls_role(TEXT[]) TO retail_app_user;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_dba') THEN
        GRANT EXECUTE ON FUNCTION public.apply_rls_context(
            BOOLEAN, UUID, UUID, UUID, UUID, UUID, UUID, TEXT, TEXT, BOOLEAN
        ) TO retail_dba;
        GRANT EXECUTE ON FUNCTION public.has_any_rls_role(TEXT[]) TO retail_dba;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        GRANT EXECUTE ON FUNCTION public.has_any_rls_role(TEXT[]) TO retail_auditor;
    END IF;
END $$;
