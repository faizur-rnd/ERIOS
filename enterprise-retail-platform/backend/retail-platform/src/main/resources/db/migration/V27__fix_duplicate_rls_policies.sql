-- Fix duplicate RLS policies from V1/V6/V13 overlap
-- V1 created: user_tenant_isolation, membership_tenant_isolation, tenant_isolation (stores, products, etc.)
-- V6 created: users_access, tenant_memberships_access, stores_access, products_access, etc.
-- V13 tried to drop V1 policies but missed V6 policies
-- This migration removes ALL old/duplicate policies and ensures only one policy per table

-- Drop V1 policies that V13 missed
DROP POLICY IF EXISTS user_tenant_isolation ON users;
DROP POLICY IF EXISTS membership_tenant_isolation ON tenant_memberships;
DROP POLICY IF EXISTS tenant_isolation ON tenants;

-- Drop V6 policies that are duplicates (V13 kept V6's names but recreated them with NULLIF)
DROP POLICY IF EXISTS users_access ON users;
DROP POLICY IF EXISTS tenant_memberships_access ON tenant_memberships;
DROP POLICY IF EXISTS stores_access ON stores;
DROP POLICY IF EXISTS products_access ON products;
DROP POLICY IF EXISTS suppliers_access ON suppliers;
DROP POLICY IF EXISTS countries_access ON countries;
DROP POLICY IF EXISTS legal_entities_access ON legal_entities;
DROP POLICY IF EXISTS regions_access ON regions;
DROP POLICY IF EXISTS departments_access ON departments;
DROP POLICY IF EXISTS store_departments_access ON store_departments;
DROP POLICY IF EXISTS user_store_assignments_access ON user_store_assignments;
DROP POLICY IF EXISTS roles_access ON roles;
DROP POLICY IF EXISTS role_permissions_access ON role_permissions;
DROP POLICY IF EXISTS user_roles_access ON user_roles;
DROP POLICY IF EXISTS cross_store_permissions_access ON cross_store_permissions;
DROP POLICY IF EXISTS audit_events_access ON audit_events;
DROP POLICY IF EXISTS audit_retention_access ON audit_retention_policies;
DROP POLICY IF EXISTS refresh_tokens_access ON refresh_tokens;

-- Now recreate all policies with the NULLIF pattern for empty-string safety

-- ============================================================================
-- USERS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY users_access ON users
    USING (
        -- Users can always see themselves
        id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
        OR
        -- Tenant isolation
        (
            id IN (
                SELECT user_id FROM tenant_memberships
                WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )
            AND (
                -- Same store assignment
                id IN (
                    SELECT user_id FROM user_store_assignments
                    WHERE store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
                    AND is_active = true
                )
                -- Same region
                OR id IN (
                    SELECT usa.user_id FROM user_store_assignments usa
                    JOIN stores s ON s.id = usa.store_id
                    WHERE s.region_id = NULLIF(current_setting('app.current_region_id', true), '')::uuid
                    AND usa.is_active = true
                )
                -- Same country
                OR id IN (
                    SELECT usa.user_id FROM user_store_assignments usa
                    JOIN stores s ON s.id = usa.store_id
                    JOIN legal_entities le ON le.id = s.legal_entity_id
                    WHERE le.country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
                    AND usa.is_active = true
                )
                -- Same legal entity
                OR id IN (
                    SELECT usa.user_id FROM user_store_assignments usa
                    JOIN stores s ON s.id = usa.store_id
                    WHERE s.legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
                    AND usa.is_active = true
                )
                -- Cross-store permission
                OR has_cross_store_access(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                    'users:read',
                    'TENANT',
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                )
                -- Admin/HR roles
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
            )
        )
    );

-- ============================================================================
-- TENANT_MEMBERSHIPS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY tenant_memberships_access ON tenant_memberships
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
            OR has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'users:read',
                'TENANT',
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
        )
    );

-- ============================================================================
-- STORES - Extended RLS with NULLIF (recreate from V13)
-- ============================================================================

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
            OR (region_id IS NOT NULL AND has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'stores:read',
                'REGION',
                region_id
            ))
            OR legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
            OR (legal_entity_id IS NOT NULL AND has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'stores:read',
                'LEGAL_ENTITY',
                legal_entity_id
            ))
            OR legal_entity_id IN (
                SELECT le.id FROM legal_entities le
                WHERE le.country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
                OR has_cross_store_access(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                    'stores:read',
                    'COUNTRY',
                    le.country_id
                )
            )
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- PRODUCTS - Extended RLS with NULLIF (recreate from V13)
-- ============================================================================

CREATE POLICY products_access ON products
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            -- Legal entity level
            legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
            OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            -- Country-level
            OR legal_entity_id IN (
                SELECT le.id FROM legal_entities le
                WHERE le.country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
                OR le.country_id IN (SELECT unnest(get_user_country_ids(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                )))
            )
            -- Tenant-wide products (legal_entity_id IS NULL)
            OR legal_entity_id IS NULL
            -- Admin roles
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- SUPPLIERS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY suppliers_access ON suppliers
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            -- Suppliers are typically tenant-wide, but can be restricted
            legal_entity_id IS NULL
            OR legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
            OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            OR has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'suppliers:read',
                'TENANT',
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PROCUREMENT%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%FINANCE%'
        )
    );

-- ============================================================================
-- COUNTRIES - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY countries_access ON countries
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
            OR id IN (SELECT unnest(get_user_country_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            OR has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'stores:read',
                'COUNTRY',
                id
            )
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- LEGAL_ENTITIES - Extended RLS with NULLIF (recreate from V13)
-- ============================================================================

CREATE POLICY legal_entities_access ON legal_entities
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
            OR id IN (SELECT unnest(get_user_legal_entity_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            OR country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
            OR country_id IN (SELECT unnest(get_user_country_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            OR has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'stores:read',
                'LEGAL_ENTITY',
                id
            )
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%FINANCE%'
        )
    );

-- ============================================================================
-- REGIONS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY regions_access ON regions
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            id = NULLIF(current_setting('app.current_region_id', true), '')::uuid
            OR id IN (SELECT unnest(get_user_region_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            OR legal_entity_id IN (
                SELECT le.id FROM legal_entities le
                WHERE le.country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
                OR le.country_id IN (SELECT unnest(get_user_country_ids(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                )))
            )
            OR has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'stores:read',
                'REGION',
                id
            )
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- DEPARTMENTS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY departments_access ON departments
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            -- Departments are scoped by legal entity
            legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
            OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            OR has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'stores:read',
                'LEGAL_ENTITY',
                legal_entity_id
            )
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- STORE_DEPARTMENTS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY store_departments_access ON store_departments
    USING (
        store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
        OR store_id IN (SELECT unnest(get_user_store_ids(
            NULLIF(current_setting('app.current_user_id', true), '')::uuid,
            NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )))
        OR has_cross_store_access(
            NULLIF(current_setting('app.current_user_id', true), '')::uuid,
            NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
            'stores:read',
            'STORE',
            store_id
        )
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
    );

-- ============================================================================
-- USER_STORE_ASSIGNMENTS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY user_store_assignments_access ON user_store_assignments
    USING (
        user_id IN (
            SELECT user_id FROM tenant_memberships
            WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )
        AND (
            user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
            OR store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
            OR store_id IN (SELECT unnest(get_user_store_ids(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            )))
            OR has_cross_store_access(
                NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                'users:read',
                'STORE',
                store_id
            )
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- ROLES - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY roles_access ON roles
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
        )
    );

-- ============================================================================
-- ROLE_PERMISSIONS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY role_permissions_access ON role_permissions
    USING (
        role_id IN (
            SELECT id FROM roles
            WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )
        AND (
            COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
        )
    );

-- ============================================================================
-- USER_ROLES - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY user_roles_access ON user_roles
    USING (
        user_id IN (
            SELECT user_id FROM tenant_memberships
            WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )
        AND (
            user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%HR%'
        )
    );

-- ============================================================================
-- CROSS_STORE_PERMISSIONS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY cross_store_permissions_access ON cross_store_permissions
    USING (
        user_id IN (
            SELECT user_id FROM tenant_memberships
            WHERE tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )
        AND (
            user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
            OR granted_by = NULLIF(current_setting('app.current_user_id', true), '')::uuid
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%AUDITOR%'
        )
    );

-- ============================================================================
-- AUDIT_EVENTS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY audit_events_access ON audit_events
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            -- Users can see their own events
            user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
            -- Auditors and admins can see all
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%AUDITOR%'
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
            -- Managers can see events in their scope
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
            -- Security events visible to security roles
            OR (
                event_category = 'SECURITY'
                AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%SECURITY%'
            )
        )
    );

-- ============================================================================
-- AUDIT_RETENTION_POLICIES - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY audit_retention_access ON audit_retention_policies
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
    );

-- ============================================================================
-- REFRESH_TOKENS - Extended RLS with NULLIF
-- ============================================================================

CREATE POLICY refresh_tokens_access ON refresh_tokens
    USING (
        tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        AND (
            user_id = NULLIF(current_setting('app.current_user_id', true), '')::uuid
            OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
        )
    );

-- ============================================================================
-- INVENTORY TABLE - Extended RLS (conditional)
-- ============================================================================

DO $$
BEGIN
IF to_regclass('public.inventory') IS NOT NULL THEN
    DROP POLICY IF EXISTS inventory_access ON inventory;
    CREATE POLICY inventory_access ON inventory
        USING (
            tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            AND (
                store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
                OR store_id IN (SELECT unnest(get_user_store_ids(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                )))
                OR has_cross_store_access(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                    'inventory:read',
                    'STORE',
                    store_id
                )
                OR store_id IN (
                    SELECT id FROM stores
                    WHERE region_id = NULLIF(current_setting('app.current_region_id', true), '')::uuid
                    OR region_id IN (SELECT unnest(get_user_region_ids(
                        NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                    )))
                )
                OR store_id IN (
                    SELECT s.id FROM stores s
                    JOIN legal_entities le ON le.id = s.legal_entity_id
                    WHERE le.country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
                    OR le.country_id IN (SELECT unnest(get_user_country_ids(
                        NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                    )))
                )
                OR store_id IN (
                    SELECT id FROM stores
                    WHERE legal_entity_id = NULLIF(current_setting('app.current_legal_entity_id', true), '')::uuid
                    OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                        NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                    )))
                )
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%INVENTORY%'
            )
        );
END IF;
END $$;

-- ============================================================================
-- PURCHASE_ORDERS - Extended RLS (conditional)
-- ============================================================================

DO $$
BEGIN
IF to_regclass('public.purchase_orders') IS NOT NULL THEN
    DROP POLICY IF EXISTS purchase_orders_access ON purchase_orders;
    CREATE POLICY purchase_orders_access ON purchase_orders
        USING (
            tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            AND (
                store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
                OR store_id IN (SELECT unnest(get_user_store_ids(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                )))
                OR has_cross_store_access(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                    'procurement:read',
                    'STORE',
                    store_id
                )
                OR requested_by = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                OR approved_by = NULLIF(current_setting('app.current_user_id', true), '')::uuid
                OR store_id IN (
                    SELECT id FROM stores
                    WHERE region_id = NULLIF(current_setting('app.current_region_id', true), '')::uuid
                    OR region_id IN (SELECT unnest(get_user_region_ids(
                        NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                    )))
                )
                OR store_id IN (
                    SELECT s.id FROM stores s
                    JOIN legal_entities le ON le.id = s.legal_entity_id
                    WHERE le.country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
                    OR le.country_id IN (SELECT unnest(get_user_country_ids(
                        NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                    )))
                )
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%PROCUREMENT%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%FINANCE%'
            )
        );
END IF;
END $$;

-- ============================================================================
-- SALES_TRANSACTIONS - Extended RLS (conditional)
-- ============================================================================

DO $$
BEGIN
IF to_regclass('public.sales_transactions') IS NOT NULL THEN
    DROP POLICY IF EXISTS sales_transactions_access ON sales_transactions;
    CREATE POLICY sales_transactions_access ON sales_transactions
        USING (
            tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
            AND (
                store_id = NULLIF(current_setting('app.current_store_id', true), '')::uuid
                OR store_id IN (SELECT unnest(get_user_store_ids(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                )))
                OR has_cross_store_access(
                    NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                    NULLIF(current_setting('app.current_tenant_id', true), '')::uuid,
                    'analytics:read',
                    'STORE',
                    store_id
                )
                OR store_id IN (
                    SELECT id FROM stores
                    WHERE region_id = NULLIF(current_setting('app.current_region_id', true), '')::uuid
                    OR region_id IN (SELECT unnest(get_user_region_ids(
                        NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                    )))
                )
                OR store_id IN (
                    SELECT s.id FROM stores s
                    JOIN legal_entities le ON le.id = s.legal_entity_id
                    WHERE le.country_id = NULLIF(current_setting('app.current_country_id', true), '')::uuid
                    OR le.country_id IN (SELECT unnest(get_user_country_ids(
                        NULLIF(current_setting('app.current_user_id', true), '')::uuid,
                        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
                    )))
                )
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ADMIN%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%MANAGER%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%ANALYST%'
                OR COALESCE(current_setting('app.current_user_roles', true), '') LIKE '%FINANCE%'
            )
        );
END IF;
END $$;

-- ============================================================================
-- PERMISSIONS - Read-only catalog (from V2)
-- ============================================================================

DROP POLICY IF EXISTS permissions_read ON permissions;
CREATE POLICY permissions_read ON permissions
    USING (true);

-- ============================================================================
-- TENANTS - Tenant isolation with NULLIF
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON tenants;
CREATE POLICY tenant_isolation ON tenants
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- ============================================================================
-- BRANDS, CATEGORIES, PRODUCT_VARIANTS, PRODUCT_STORE_PRICING
-- ============================================================================

-- These use the auto-generated tenant_isolation from V1 DO block
-- Update them to use NULLIF pattern

DROP POLICY IF EXISTS brands_tenant_isolation ON brands;
CREATE POLICY brands_tenant_isolation ON brands
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS categories_tenant_isolation ON categories;
CREATE POLICY categories_tenant_isolation ON categories
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS product_variants_tenant_isolation ON product_variants;
CREATE POLICY product_variants_tenant_isolation ON product_variants
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);

DROP POLICY IF EXISTS product_store_pricing_tenant_isolation ON product_store_pricing;
CREATE POLICY product_store_pricing_tenant_isolation ON product_store_pricing
    USING (tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid);
