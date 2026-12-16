-- Enterprise Retail Intelligence Platform - Store/Region/Country Level RLS Policies
-- Version: 6.0.0
-- Description: Extended Row Level Security policies for organizational hierarchy

-- ============================================================================
-- PREPARATION: Ensure required session variables exist
-- ============================================================================

-- These should be set by the AuthorizationContextFilter for each request
-- app.current_tenant_id (already used in V1)
-- app.current_user_id (NEW - for user-level isolation)
-- app.current_store_id (NEW - for store-level isolation)
-- app.current_region_id (NEW - for region-level isolation)
-- app.current_country_id (NEW - for country-level isolation)
-- app.current_legal_entity_id (NEW - for legal entity-level isolation)
-- app.current_user_roles (NEW - comma-separated roles for policy decisions)
-- app.current_user_permissions (NEW - comma-separated permissions for policy decisions)
-- app.is_cross_store_request (NEW - boolean for cross-store access)

-- Function to check if user has cross-store access
CREATE OR REPLACE FUNCTION has_cross_store_access(
    p_user_id UUID,
    p_tenant_id UUID,
    p_permission_code VARCHAR,
    p_scope_type VARCHAR,
    p_scope_id UUID
) RETURNS BOOLEAN AS $$
DECLARE
    has_access BOOLEAN := FALSE;
BEGIN
    -- Check explicit cross_store_permissions grant
    SELECT EXISTS (
        SELECT 1 FROM cross_store_permissions csp
        WHERE csp.user_id = p_user_id
        AND csp.permission_code = p_permission_code
        AND csp.scope_type = p_scope_type
        AND csp.scope_id = p_scope_id
        AND csp.is_active = true
        AND (csp.expires_at IS NULL OR csp.expires_at > NOW())
        AND csp.tenant_id = p_tenant_id
    ) INTO has_access;

    IF has_access THEN
        RETURN TRUE;
    END IF;

    -- Check user_roles with matching scope
    SELECT EXISTS (
        SELECT 1 FROM user_roles ur
        JOIN role_permissions rp ON rp.role_id = ur.role_id
        JOIN permissions p ON p.id = rp.permission_id
        WHERE ur.user_id = p_user_id
        AND ur.is_active = true
        AND (ur.expires_at IS NULL OR ur.expires_at > NOW())
        AND p.code = p_permission_code
        AND (
            (rp.scope_type = p_scope_type AND rp.scope_id = p_scope_id)
            OR (rp.scope_type = 'TENANT' AND rp.scope_id IS NULL)
            OR (rp.scope_type = 'PLATFORM' AND rp.scope_id IS NULL)
        )
    ) INTO has_access;

    RETURN has_access;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Function to get user's assigned stores
CREATE OR REPLACE FUNCTION get_user_store_ids(p_user_id UUID, p_tenant_id UUID)
RETURNS UUID[] AS $$
DECLARE
    store_ids UUID[];
BEGIN
    SELECT array_agg(DISTINCT usa.store_id) INTO store_ids
    FROM user_store_assignments usa
    JOIN stores s ON s.id = usa.store_id
    WHERE usa.user_id = p_user_id
    AND s.tenant_id = p_tenant_id
    AND usa.is_active = true
    AND (usa.valid_from IS NULL OR usa.valid_from <= NOW())
    AND (usa.valid_until IS NULL OR usa.valid_until >= NOW());

    RETURN COALESCE(store_ids, '{}');
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Function to get user's assigned regions
CREATE OR REPLACE FUNCTION get_user_region_ids(p_user_id UUID, p_tenant_id UUID)
RETURNS UUID[] AS $$
DECLARE
    region_ids UUID[];
BEGIN
    SELECT array_agg(DISTINCT r.id) INTO region_ids
    FROM user_store_assignments usa
    JOIN stores s ON s.id = usa.store_id
    JOIN regions r ON r.id = s.region_id
    WHERE usa.user_id = p_user_id
    AND s.tenant_id = p_tenant_id
    AND usa.is_active = true
    AND (usa.valid_from IS NULL OR usa.valid_from <= NOW())
    AND (usa.valid_until IS NULL OR usa.valid_until >= NOW())
    AND r.id IS NOT NULL;

    RETURN COALESCE(region_ids, '{}');
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Function to get user's assigned countries
CREATE OR REPLACE FUNCTION get_user_country_ids(p_user_id UUID, p_tenant_id UUID)
RETURNS UUID[] AS $$
DECLARE
    country_ids UUID[];
BEGIN
    SELECT array_agg(DISTINCT c.id) INTO country_ids
    FROM user_store_assignments usa
    JOIN stores s ON s.id = usa.store_id
    JOIN legal_entities le ON le.id = s.legal_entity_id
    JOIN countries c ON c.id = le.country_id
    WHERE usa.user_id = p_user_id
    AND s.tenant_id = p_tenant_id
    AND usa.is_active = true
    AND (usa.valid_from IS NULL OR usa.valid_from <= NOW())
    AND (usa.valid_until IS NULL OR usa.valid_until >= NOW())
    AND c.id IS NOT NULL;

    RETURN COALESCE(country_ids, '{}');
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Function to get user's assigned legal entities
CREATE OR REPLACE FUNCTION get_user_legal_entity_ids(p_user_id UUID, p_tenant_id UUID)
RETURNS UUID[] AS $$
DECLARE
    le_ids UUID[];
BEGIN
    SELECT array_agg(DISTINCT le.id) INTO le_ids
    FROM user_store_assignments usa
    JOIN stores s ON s.id = usa.store_id
    JOIN legal_entities le ON le.id = s.legal_entity_id
    WHERE usa.user_id = p_user_id
    AND s.tenant_id = p_tenant_id
    AND usa.is_active = true
    AND (usa.valid_from IS NULL OR usa.valid_from <= NOW())
    AND (usa.valid_until IS NULL OR usa.valid_until >= NOW())
    AND le.id IS NOT NULL;

    RETURN COALESCE(le_ids, '{}');
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- ============================================================================
-- STORES TABLE - Extended RLS
-- ============================================================================

-- Drop existing tenant-only policy
DROP POLICY IF EXISTS tenant_isolation ON stores;

-- Store-level access: user can see stores they're assigned to
-- Managers/Admins can see all stores in their scope
CREATE POLICY stores_access ON stores
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            -- Direct store assignment
            id = current_setting('app.current_store_id', true)::uuid
            OR id IN (SELECT unnest(get_user_store_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            -- Cross-store permission
            OR has_cross_store_access(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid,
                'stores:read',
                'STORE',
                id
            )
            -- Region-level access
            OR region_id = current_setting('app.current_region_id', true)::uuid
            OR region_id IN (SELECT unnest(get_user_region_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            -- Country-level access
            OR legal_entity_id IN (
                SELECT le.id FROM legal_entities le
                WHERE le.country_id = current_setting('app.current_country_id', true)::uuid
                OR le.country_id IN (SELECT unnest(get_user_country_ids(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid
                )))
            )
            -- Legal entity access
            OR legal_entity_id = current_setting('app.current_legal_entity_id', true)::uuid
            OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            -- Admin roles bypass
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- PRODUCTS TABLE - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON products;

CREATE POLICY products_access ON products
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            -- Legal entity level
            legal_entity_id = current_setting('app.current_legal_entity_id', true)::uuid
            OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            -- Country-level
            OR legal_entity_id IN (
                SELECT le.id FROM legal_entities le
                WHERE le.country_id = current_setting('app.current_country_id', true)::uuid
                OR le.country_id IN (SELECT unnest(get_user_country_ids(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid
                )))
            )
            -- Tenant-wide products (legal_entity_id IS NULL)
            OR legal_entity_id IS NULL
            -- Admin roles
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- INVENTORY TABLE - Extended RLS
-- ============================================================================

DO $$
BEGIN
IF to_regclass('public.inventory') IS NOT NULL THEN
    DROP POLICY IF EXISTS tenant_isolation ON inventory;

    CREATE POLICY inventory_access ON inventory
        USING (
            tenant_id = current_setting('app.current_tenant_id', true)::uuid
            AND (
                store_id = current_setting('app.current_store_id', true)::uuid
                OR store_id IN (SELECT unnest(get_user_store_ids(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid
                )))
                OR has_cross_store_access(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid,
                    'inventory:read',
                    'STORE',
                    store_id
                )
                OR store_id IN (
                    SELECT id FROM stores
                    WHERE region_id = current_setting('app.current_region_id', true)::uuid
                    OR region_id IN (SELECT unnest(get_user_region_ids(
                        current_setting('app.current_user_id', true)::uuid,
                        current_setting('app.current_tenant_id', true)::uuid
                    )))
                )
                OR store_id IN (
                    SELECT s.id FROM stores s
                    JOIN legal_entities le ON le.id = s.legal_entity_id
                    WHERE le.country_id = current_setting('app.current_country_id', true)::uuid
                    OR le.country_id IN (SELECT unnest(get_user_country_ids(
                        current_setting('app.current_user_id', true)::uuid,
                        current_setting('app.current_tenant_id', true)::uuid
                    )))
                )
                OR store_id IN (
                    SELECT id FROM stores
                    WHERE legal_entity_id = current_setting('app.current_legal_entity_id', true)::uuid
                    OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                        current_setting('app.current_user_id', true)::uuid,
                        current_setting('app.current_tenant_id', true)::uuid
                    )))
                )
                OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
                OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
                OR current_setting('app.current_user_roles', true) LIKE '%INVENTORY%'
            )
        );
END IF;
END $$;

-- ============================================================================
-- PURCHASE ORDERS - Extended RLS
-- ============================================================================

DO $$
BEGIN
IF to_regclass('public.purchase_orders') IS NOT NULL THEN
    DROP POLICY IF EXISTS tenant_isolation ON purchase_orders;

    CREATE POLICY purchase_orders_access ON purchase_orders
        USING (
            tenant_id = current_setting('app.current_tenant_id', true)::uuid
            AND (
                store_id = current_setting('app.current_store_id', true)::uuid
                OR store_id IN (SELECT unnest(get_user_store_ids(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid
                )))
                OR has_cross_store_access(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid,
                    'procurement:read',
                    'STORE',
                    store_id
                )
                OR requested_by = current_setting('app.current_user_id', true)::uuid
                OR approved_by = current_setting('app.current_user_id', true)::uuid
                OR store_id IN (
                    SELECT id FROM stores
                    WHERE region_id = current_setting('app.current_region_id', true)::uuid
                    OR region_id IN (SELECT unnest(get_user_region_ids(
                        current_setting('app.current_user_id', true)::uuid,
                        current_setting('app.current_tenant_id', true)::uuid
                    )))
                )
                OR store_id IN (
                    SELECT s.id FROM stores s
                    JOIN legal_entities le ON le.id = s.legal_entity_id
                    WHERE le.country_id = current_setting('app.current_country_id', true)::uuid
                    OR le.country_id IN (SELECT unnest(get_user_country_ids(
                        current_setting('app.current_user_id', true)::uuid,
                        current_setting('app.current_tenant_id', true)::uuid
                    )))
                )
                OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
                OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
                OR current_setting('app.current_user_roles', true) LIKE '%PROCUREMENT%'
                OR current_setting('app.current_user_roles', true) LIKE '%FINANCE%'
            )
        );
END IF;
END $$;

-- ============================================================================
-- SUPPLIERS - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON suppliers;

CREATE POLICY suppliers_access ON suppliers
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            -- Suppliers are typically tenant-wide, but can be restricted
            legal_entity_id IS NULL
            OR legal_entity_id = current_setting('app.current_legal_entity_id', true)::uuid
            OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            OR has_cross_store_access(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid,
                'suppliers:read',
                'TENANT',
                current_setting('app.current_tenant_id', true)::uuid
            )
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%PROCUREMENT%'
            OR current_setting('app.current_user_roles', true) LIKE '%FINANCE%'
        )
    );

-- ============================================================================
-- USERS TABLE - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON users;

CREATE POLICY users_access ON users
    USING (
        -- Users can always see themselves
        id = current_setting('app.current_user_id', true)::uuid
        OR
        -- Tenant isolation
        (
            id IN (
                SELECT user_id FROM tenant_memberships
                WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid
            )
            AND (
                -- Same store assignment
                id IN (
                    SELECT user_id FROM user_store_assignments
                    WHERE store_id = current_setting('app.current_store_id', true)::uuid
                    AND is_active = true
                )
                -- Same region
                OR id IN (
                    SELECT usa.user_id FROM user_store_assignments usa
                    JOIN stores s ON s.id = usa.store_id
                    WHERE s.region_id = current_setting('app.current_region_id', true)::uuid
                    AND usa.is_active = true
                )
                -- Same country
                OR id IN (
                    SELECT usa.user_id FROM user_store_assignments usa
                    JOIN stores s ON s.id = usa.store_id
                    JOIN legal_entities le ON le.id = s.legal_entity_id
                    WHERE le.country_id = current_setting('app.current_country_id', true)::uuid
                    AND usa.is_active = true
                )
                -- Same legal entity
                OR id IN (
                    SELECT usa.user_id FROM user_store_assignments usa
                    JOIN stores s ON s.id = usa.store_id
                    WHERE s.legal_entity_id = current_setting('app.current_legal_entity_id', true)::uuid
                    AND usa.is_active = true
                )
                -- Cross-store permission
                OR has_cross_store_access(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid,
                    'users:read',
                    'TENANT',
                    current_setting('app.current_tenant_id', true)::uuid
                )
                -- Admin/HR roles
                OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
                OR current_setting('app.current_user_roles', true) LIKE '%HR%'
                OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
            )
        )
    );

-- ============================================================================
-- TENANT_MEMBERSHIPS - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON tenant_memberships;

CREATE POLICY tenant_memberships_access ON tenant_memberships
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            user_id = current_setting('app.current_user_id', true)::uuid
            OR has_cross_store_access(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid,
                'users:read',
                'TENANT',
                current_setting('app.current_tenant_id', true)::uuid
            )
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%HR%'
        )
    );

-- ============================================================================
-- USER_STORE_ASSIGNMENTS - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON user_store_assignments;

CREATE POLICY user_store_assignments_access ON user_store_assignments
    USING (
        user_id IN (
            SELECT user_id FROM tenant_memberships
            WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid
        )
        AND (
            user_id = current_setting('app.current_user_id', true)::uuid
            OR store_id = current_setting('app.current_store_id', true)::uuid
            OR store_id IN (SELECT unnest(get_user_store_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            OR has_cross_store_access(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid,
                'users:read',
                'STORE',
                store_id
            )
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%HR%'
            OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- REGIONS - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON regions;

CREATE POLICY regions_access ON regions
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            id = current_setting('app.current_region_id', true)::uuid
            OR id IN (SELECT unnest(get_user_region_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            OR legal_entity_id IN (
                SELECT le.id FROM legal_entities le
                WHERE le.country_id = current_setting('app.current_country_id', true)::uuid
                OR le.country_id IN (SELECT unnest(get_user_country_ids(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid
                )))
            )
            OR has_cross_store_access(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid,
                'stores:read',
                'REGION',
                id
            )
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- COUNTRIES - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON countries;

CREATE POLICY countries_access ON countries
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            id = current_setting('app.current_country_id', true)::uuid
            OR id IN (SELECT unnest(get_user_country_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            OR has_cross_store_access(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid,
                'stores:read',
                'COUNTRY',
                id
            )
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- LEGAL_ENTITIES - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON legal_entities;

CREATE POLICY legal_entities_access ON legal_entities
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            id = current_setting('app.current_legal_entity_id', true)::uuid
            OR id IN (SELECT unnest(get_user_legal_entity_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            OR country_id = current_setting('app.current_country_id', true)::uuid
            OR country_id IN (SELECT unnest(get_user_country_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            OR has_cross_store_access(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid,
                'stores:read',
                'LEGAL_ENTITY',
                id
            )
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
            OR current_setting('app.current_user_roles', true) LIKE '%FINANCE%'
            OR current_setting('app.current_user_roles', true) LIKE '%LEGAL%'
        )
    );

-- ============================================================================
-- DEPARTMENTS - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON departments;

CREATE POLICY departments_access ON departments
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            -- Departments are scoped by legal entity
            legal_entity_id = current_setting('app.current_legal_entity_id', true)::uuid
            OR legal_entity_id IN (SELECT unnest(get_user_legal_entity_ids(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid
            )))
            OR has_cross_store_access(
                current_setting('app.current_user_id', true)::uuid,
                current_setting('app.current_tenant_id', true)::uuid,
                'stores:read',
                'LEGAL_ENTITY',
                legal_entity_id
            )
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
        )
    );

-- ============================================================================
-- STORE_DEPARTMENTS - Extended RLS
-- ============================================================================

DROP POLICY IF EXISTS tenant_isolation ON store_departments;

CREATE POLICY store_departments_access ON store_departments
    USING (
        store_id = current_setting('app.current_store_id', true)::uuid
        OR store_id IN (SELECT unnest(get_user_store_ids(
            current_setting('app.current_user_id', true)::uuid,
            current_setting('app.current_tenant_id', true)::uuid
        )))
        OR has_cross_store_access(
            current_setting('app.current_user_id', true)::uuid,
            current_setting('app.current_tenant_id', true)::uuid,
            'stores:read',
            'STORE',
            store_id
        )
        OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
        OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
    );

-- ============================================================================
-- SALES_TRANSACTIONS - Extended RLS
-- ============================================================================

DO $$
BEGIN
IF to_regclass('public.sales_transactions') IS NOT NULL THEN
    DROP POLICY IF EXISTS tenant_isolation ON sales_transactions;

    CREATE POLICY sales_transactions_access ON sales_transactions
        USING (
            tenant_id = current_setting('app.current_tenant_id', true)::uuid
            AND (
                store_id = current_setting('app.current_store_id', true)::uuid
                OR store_id IN (SELECT unnest(get_user_store_ids(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid
                )))
                OR has_cross_store_access(
                    current_setting('app.current_user_id', true)::uuid,
                    current_setting('app.current_tenant_id', true)::uuid,
                    'analytics:read',
                    'STORE',
                    store_id
                )
                OR store_id IN (
                    SELECT id FROM stores
                    WHERE region_id = current_setting('app.current_region_id', true)::uuid
                    OR region_id IN (SELECT unnest(get_user_region_ids(
                        current_setting('app.current_user_id', true)::uuid,
                        current_setting('app.current_tenant_id', true)::uuid
                    )))
                )
                OR store_id IN (
                    SELECT s.id FROM stores s
                    JOIN legal_entities le ON le.id = s.legal_entity_id
                    WHERE le.country_id = current_setting('app.current_country_id', true)::uuid
                    OR le.country_id IN (SELECT unnest(get_user_country_ids(
                        current_setting('app.current_user_id', true)::uuid,
                        current_setting('app.current_tenant_id', true)::uuid
                    )))
                )
                OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
                OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
                OR current_setting('app.current_user_roles', true) LIKE '%ANALYST%'
                OR current_setting('app.current_user_roles', true) LIKE '%FINANCE%'
            )
        );
END IF;
END $$;

-- ============================================================================
-- AUDIT_EVENTS - Extended RLS (from V3)
-- ============================================================================

DROP POLICY IF EXISTS audit_events_tenant_isolation ON audit_events;
DROP POLICY IF EXISTS audit_events_user_access ON audit_events;

CREATE POLICY audit_events_access ON audit_events
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            -- Users can see their own events
            user_id = current_setting('app.current_user_id', true)::uuid
            -- Auditors and admins can see all
            OR current_setting('app.current_user_roles', true) LIKE '%AUDITOR%'
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            -- Managers can see events in their scope
            OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
            -- Security events visible to security roles
            OR (
                event_category = 'SECURITY'
                AND current_setting('app.current_user_roles', true) LIKE '%SECURITY%'
            )
        )
    );

-- ============================================================================
-- CROSS_STORE_PERMISSIONS - Extended RLS (from V2)
-- ============================================================================

DROP POLICY IF EXISTS cross_store_permissions_tenant_isolation ON cross_store_permissions;

CREATE POLICY cross_store_permissions_access ON cross_store_permissions
    USING (
        user_id IN (
            SELECT user_id FROM tenant_memberships
            WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid
        )
        AND (
            user_id = current_setting('app.current_user_id', true)::uuid
            OR granted_by = current_setting('app.current_user_id', true)::uuid
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%AUDITOR%'
        )
    );

-- ============================================================================
-- ROLES - Extended RLS (from V2)
-- ============================================================================

DROP POLICY IF EXISTS roles_tenant_isolation ON roles;

CREATE POLICY roles_access ON roles
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%HR%'
        )
    );

-- ============================================================================
-- ROLE_PERMISSIONS - Extended RLS (from V2)
-- ============================================================================

DROP POLICY IF EXISTS role_permissions_tenant_isolation ON role_permissions;

CREATE POLICY role_permissions_access ON role_permissions
    USING (
        role_id IN (
            SELECT id FROM roles
            WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid
        )
        AND (
            current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%HR%'
        )
    );

-- ============================================================================
-- USER_ROLES - Extended RLS (from V2)
-- ============================================================================

DROP POLICY IF EXISTS user_roles_tenant_isolation ON user_roles;

CREATE POLICY user_roles_access ON user_roles
    USING (
        user_id IN (
            SELECT user_id FROM tenant_memberships
            WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid
        )
        AND (
            user_id = current_setting('app.current_user_id', true)::uuid
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
            OR current_setting('app.current_user_roles', true) LIKE '%HR%'
        )
    );

-- ============================================================================
-- PERMISSIONS - Read-only catalog (from V2)
-- ============================================================================

DROP POLICY IF EXISTS permissions_read ON permissions;

CREATE POLICY permissions_read ON permissions
    USING (true);

-- ============================================================================
-- AUDIT_RETENTION_POLICIES - Extended RLS (from V3)
-- ============================================================================

DROP POLICY IF EXISTS audit_retention_tenant_isolation ON audit_retention_policies;

CREATE POLICY audit_retention_access ON audit_retention_policies
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
    );

-- ============================================================================
-- REFRESH_TOKENS TABLE (NEW - for token management)
-- ============================================================================

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(255) NOT NULL,  -- bcrypt hash of refresh token
    device_id VARCHAR(255),            -- Device fingerprint
    device_name VARCHAR(255),
    ip_address INET,
    user_agent TEXT,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    revoked_reason VARCHAR(100),
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE (user_id, device_id)
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_tenant ON refresh_tokens(tenant_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at) WHERE revoked_at IS NULL;
CREATE INDEX idx_refresh_tokens_token_hash ON refresh_tokens(token_hash);

ALTER TABLE refresh_tokens ENABLE ROW LEVEL SECURITY;

CREATE POLICY refresh_tokens_access ON refresh_tokens
    USING (
        tenant_id = current_setting('app.current_tenant_id', true)::uuid
        AND (
            user_id = current_setting('app.current_user_id', true)::uuid
            OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
        )
    );

-- ============================================================================
-- RLS POLICY VALIDATION VIEWS (for testing)
-- ============================================================================

-- View to verify store access for current context
CREATE OR REPLACE VIEW current_user_store_access AS
SELECT s.*
FROM stores s
WHERE s.tenant_id = current_setting('app.current_tenant_id', true)::uuid
AND (
    s.id = current_setting('app.current_store_id', true)::uuid
    OR s.id IN (SELECT unnest(get_user_store_ids(
        current_setting('app.current_user_id', true)::uuid,
        current_setting('app.current_tenant_id', true)::uuid
    )))
    OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
    OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
);

-- View to verify region access
CREATE OR REPLACE VIEW current_user_region_access AS
SELECT r.*
FROM regions r
WHERE r.tenant_id = current_setting('app.current_tenant_id', true)::uuid
AND (
    r.id = current_setting('app.current_region_id', true)::uuid
    OR r.id IN (SELECT unnest(get_user_region_ids(
        current_setting('app.current_user_id', true)::uuid,
        current_setting('app.current_tenant_id', true)::uuid
    )))
    OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
    OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
);

-- View to verify country access
CREATE OR REPLACE VIEW current_user_country_access AS
SELECT c.*
FROM countries c
WHERE c.tenant_id = current_setting('app.current_tenant_id', true)::uuid
AND (
    c.id = current_setting('app.current_country_id', true)::uuid
    OR c.id IN (SELECT unnest(get_user_country_ids(
        current_setting('app.current_user_id', true)::uuid,
        current_setting('app.current_tenant_id', true)::uuid
    )))
    OR current_setting('app.current_user_roles', true) LIKE '%ADMIN%'
    OR current_setting('app.current_user_roles', true) LIKE '%MANAGER%'
);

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
        AND tablename = 'refresh_tokens'
    LOOP
        BEGIN
            EXECUTE format('
                CREATE TRIGGER update_%I_updated_at
                BEFORE UPDATE ON %I
                FOR EACH ROW
                EXECUTE FUNCTION update_updated_at_column()
            ', tbl, tbl);
        EXCEPTION WHEN OTHERS THEN
        END;
    END LOOP;
END $$;

-- ============================================================================
-- PERMISSION GRANTS FOR APPLICATION ROLE
-- ============================================================================

-- Grant usage on helper functions
GRANT EXECUTE ON FUNCTION has_cross_store_access(UUID, UUID, VARCHAR, VARCHAR, UUID) TO CURRENT_USER;
GRANT EXECUTE ON FUNCTION get_user_store_ids(UUID, UUID) TO CURRENT_USER;
GRANT EXECUTE ON FUNCTION get_user_region_ids(UUID, UUID) TO CURRENT_USER;
GRANT EXECUTE ON FUNCTION get_user_country_ids(UUID, UUID) TO CURRENT_USER;
GRANT EXECUTE ON FUNCTION get_user_legal_entity_ids(UUID, UUID) TO CURRENT_USER;
GRANT EXECUTE ON FUNCTION log_audit_event(
    UUID, UUID, VARCHAR, VARCHAR, VARCHAR, UUID, VARCHAR, VARCHAR, UUID,
    VARCHAR, TEXT, INET, TEXT, UUID, VARCHAR, VARCHAR, INT, INT, JSONB
) TO CURRENT_USER;
GRANT EXECUTE ON FUNCTION validate_tenant_ai_settings() TO CURRENT_USER;

-- Grant select on validation views
GRANT SELECT ON current_user_store_access TO CURRENT_USER;
GRANT SELECT ON current_user_region_access TO CURRENT_USER;
GRANT SELECT ON current_user_country_access TO CURRENT_USER;