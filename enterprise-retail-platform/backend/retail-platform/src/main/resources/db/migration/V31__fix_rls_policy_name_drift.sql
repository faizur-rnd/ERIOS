-- Fix RLS policy name drift and consolidate all policies
-- This migration ensures that EVERY table has exactly one authoritative RLS policy
-- and that all policies use the NULLIF(..., '') pattern for empty-string safety.

-- 1. DROP ALL POTENTIAL VARIANTS OF OLD POLICIES
DO $$
DECLARE
    tbl text;
    pol text;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename NOT LIKE 'flyway%'
    LOOP
        -- Drop %_tenant_isolation (V1 style)
        EXECUTE format('DROP POLICY IF EXISTS %I_tenant_isolation ON %I', tbl, tbl);
        -- Drop %_access (V6/V13/V27 style)
        EXECUTE format('DROP POLICY IF EXISTS %I_access ON %I', tbl, tbl);
        -- Drop tenant_isolation (some specific V1 tables)
        EXECUTE format('DROP POLICY IF EXISTS tenant_isolation ON %I', tbl);
        -- Drop user_tenant_isolation
        EXECUTE format('DROP POLICY IF EXISTS user_tenant_isolation ON %I', tbl);
        -- Drop membership_tenant_isolation
        EXECUTE format('DROP POLICY IF EXISTS membership_tenant_isolation ON %I', tbl);
        -- Drop legal_entities_access (V13 specific name)
        EXECUTE format('DROP POLICY IF EXISTS legal_entities_access ON %I', tbl);
        -- Drop stores_access (V13 specific name)
        EXECUTE format('DROP POLICY IF EXISTS stores_access ON %I', tbl);
    END LOOP;
END $$;

-- 2. RECREATE AUTHORITATIVE POLICIES

-- TENANTS: Users can only see their own tenant
CREATE POLICY tenants_access ON tenants
    USING (id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

-- USERS: Users can see themselves and others in their tenant (with scope restrictions)
CREATE POLICY users_access ON users
    USING (
        id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
        OR (
            id IN (
                SELECT user_id FROM tenant_memberships
                WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )
            AND (
                COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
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

-- TENANT_MEMBERSHIPS
CREATE POLICY tenant_memberships_access ON tenant_memberships
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
        )
    );

-- STORES: Comprehensive access logic
CREATE POLICY stores_access ON stores
    USING (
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
    );

-- PRODUCTS
CREATE POLICY products_access ON products
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            legal_entity_id IS NULL
            OR legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
            OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
        )
    );

-- Generic tenant-id based isolation for all other tables
DO $$
DECLARE
    tbl text;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename NOT IN ('tenants', 'users', 'tenant_memberships', 'stores', 'products', 'permissions')
        AND tablename NOT LIKE 'flyway%'
    LOOP
        -- If the table has a tenant_id column, apply tenant isolation
        IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = tbl AND column_name = 'tenant_id') THEN
            EXECUTE format('CREATE POLICY %I_access ON %I USING (tenant_id = NULLIF(current_setting(''app.current_tenant_id'', true), '''')::uuid)', tbl, tbl);
        -- If it's a join table like store_departments, link via store_id
        ELSIF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = tbl AND column_name = 'store_id') THEN
            EXECUTE format('CREATE POLICY %I_access ON %I USING (store_id = NULLIF(current_setting(''app.current_store_id'', true), '''')::uuid OR store_id IN (SELECT unnest(get_user_store_ids(NULLIF(current_setting(''app.current_user_id'', true), '''')::uuid, NULLIF(current_setting(''app.current_tenant_id'', true), '''')::uuid))))', tbl, tbl);
        END IF;
    END LOOP;
END $$;

-- PERMISSIONS: Read-only for all
CREATE POLICY permissions_access ON permissions
    USING (true);

-- 3. ENSURE RLS IS ENABLED ON ALL TABLES
DO $$
DECLARE
    tbl text;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename NOT LIKE 'flyway%'
    LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', tbl);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', tbl);
    END LOOP;
END $$;

-- 4. FINAL GRANTS
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO retail_app_user;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO retail_app_user;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO retail_app_user;