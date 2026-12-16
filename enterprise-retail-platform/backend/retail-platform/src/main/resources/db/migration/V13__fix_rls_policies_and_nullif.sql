-- Fix V1/V6 RLS policy overlap, non-existent valid_from/valid_until columns in V6 helper functions,
-- and empty-string GUC cast safety via NULLIF(..., '').

DROP POLICY IF EXISTS stores_tenant_isolation ON stores;
DROP POLICY IF EXISTS products_tenant_isolation ON products;
DROP POLICY IF EXISTS suppliers_tenant_isolation ON suppliers;
DROP POLICY IF EXISTS users_tenant_isolation ON users;
DROP POLICY IF EXISTS tenant_memberships_tenant_isolation ON tenant_memberships;
DROP POLICY IF EXISTS user_store_assignments_tenant_isolation ON user_store_assignments;
DROP POLICY IF EXISTS countries_tenant_isolation ON countries;
DROP POLICY IF EXISTS legal_entities_tenant_isolation ON legal_entities;
DROP POLICY IF EXISTS regions_tenant_isolation ON regions;
DROP POLICY IF EXISTS departments_tenant_isolation ON departments;
DROP POLICY IF EXISTS store_departments_tenant_isolation ON store_departments;

-- Fix tenants policy to use NULLIF for empty-string GUC cast safety
-- Also allow bootstrap when no tenant context is set (initial tenant creation)
DROP POLICY IF EXISTS tenant_isolation ON tenants;
CREATE POLICY tenant_isolation ON tenants
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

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
    IF p_user_id IS NULL OR p_tenant_id IS NULL THEN
        RETURN FALSE;
    END IF;

    SELECT EXISTS (
        SELECT 1 FROM cross_store_permissions csp
        JOIN users u ON u.id = csp.user_id
        WHERE csp.user_id = p_user_id
        AND u.tenant_id = p_tenant_id
        AND csp.permission_code = p_permission_code
        AND csp.scope_type = p_scope_type
        AND csp.scope_id = p_scope_id
        AND csp.is_active = true
        AND (csp.expires_at IS NULL OR csp.expires_at > NOW())
    ) INTO has_access;

    IF has_access THEN
        RETURN TRUE;
    END IF;

    SELECT EXISTS (
        SELECT 1 FROM user_roles ur
        JOIN users u ON u.id = ur.user_id
        JOIN role_permissions rp ON rp.role_id = ur.role_id
        JOIN permissions p ON p.id = rp.permission_id
        WHERE ur.user_id = p_user_id
        AND u.tenant_id = p_tenant_id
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

CREATE OR REPLACE FUNCTION get_user_store_ids(p_user_id UUID, p_tenant_id UUID)
RETURNS UUID[] AS $$
DECLARE
    store_ids UUID[];
BEGIN
    IF p_user_id IS NULL OR p_tenant_id IS NULL THEN
        RETURN '{}';
    END IF;
    SELECT array_agg(DISTINCT usa.store_id) INTO store_ids
    FROM user_store_assignments usa
    JOIN stores s ON s.id = usa.store_id
    WHERE usa.user_id = p_user_id
    AND s.tenant_id = p_tenant_id
    AND usa.is_active = true;
    RETURN COALESCE(store_ids, '{}');
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

CREATE OR REPLACE FUNCTION get_user_region_ids(p_user_id UUID, p_tenant_id UUID)
RETURNS UUID[] AS $$
DECLARE
    region_ids UUID[];
BEGIN
    IF p_user_id IS NULL OR p_tenant_id IS NULL THEN
        RETURN '{}';
    END IF;
    SELECT array_agg(DISTINCT r.id) INTO region_ids
    FROM user_store_assignments usa
    JOIN stores s ON s.id = usa.store_id
    JOIN regions r ON r.id = s.region_id
    WHERE usa.user_id = p_user_id
    AND s.tenant_id = p_tenant_id
    AND usa.is_active = true
    AND r.id IS NOT NULL;
    RETURN COALESCE(region_ids, '{}');
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

CREATE OR REPLACE FUNCTION get_user_country_ids(p_user_id UUID, p_tenant_id UUID)
RETURNS UUID[] AS $$
DECLARE
    country_ids UUID[];
BEGIN
    IF p_user_id IS NULL OR p_tenant_id IS NULL THEN
        RETURN '{}';
    END IF;
    SELECT array_agg(DISTINCT c.id) INTO country_ids
    FROM user_store_assignments usa
    JOIN stores s ON s.id = usa.store_id
    JOIN legal_entities le ON le.id = s.legal_entity_id
    JOIN countries c ON c.id = le.country_id
    WHERE usa.user_id = p_user_id
    AND s.tenant_id = p_tenant_id
    AND usa.is_active = true
    AND c.id IS NOT NULL;
    RETURN COALESCE(country_ids, '{}');
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

CREATE OR REPLACE FUNCTION get_user_legal_entity_ids(p_user_id UUID, p_tenant_id UUID)
RETURNS UUID[] AS $$
DECLARE
    le_ids UUID[];
BEGIN
    IF p_user_id IS NULL OR p_tenant_id IS NULL THEN
        RETURN '{}';
    END IF;
    SELECT array_agg(DISTINCT le.id) INTO le_ids
    FROM user_store_assignments usa
    JOIN stores s ON s.id = usa.store_id
    JOIN legal_entities le ON le.id = s.legal_entity_id
    WHERE usa.user_id = p_user_id
    AND s.tenant_id = p_tenant_id
    AND usa.is_active = true
    AND le.id IS NOT NULL;
    RETURN COALESCE(le_ids, '{}');
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

DROP POLICY IF EXISTS legal_entities_access ON legal_entities;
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

DROP POLICY IF EXISTS stores_access ON stores;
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
