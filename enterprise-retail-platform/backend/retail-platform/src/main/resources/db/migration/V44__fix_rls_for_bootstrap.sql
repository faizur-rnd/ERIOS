-- Fix RLS policies to allow bootstrap when no tenant context is set
-- This restores the NULL context allowance from V13 that was lost in V31
-- Required for DevDataBootstrap to create initial tenant, countries, legal_entities, regions, stores, roles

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

-- TENANTS: Allow bootstrap when no tenant context is set
CREATE POLICY tenants_access ON tenants
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- COUNTRIES: Allow bootstrap when no tenant context is set
CREATE POLICY countries_access ON countries
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- LEGAL_ENTITIES: Allow bootstrap when no tenant context is set
CREATE POLICY legal_entities_access ON legal_entities
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- REGIONS: Allow bootstrap when no tenant context is set
CREATE POLICY regions_access ON regions
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- STORES: Allow bootstrap when no tenant context is set
CREATE POLICY stores_access ON stores
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- DEPARTMENTS: Allow bootstrap when no tenant context is set
CREATE POLICY departments_access ON departments
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- STORE_DEPARTMENTS: Allow bootstrap when no tenant context is set
CREATE POLICY store_departments_access ON store_departments
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR store_id IN (SELECT unnest(get_user_store_ids(
            NULLIF(current_setting('app.current_user_id', true), '')::uuid,
            NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
        )))
    );

-- USER_STORE_ASSIGNMENTS: Allow bootstrap when no tenant context is set
CREATE POLICY user_store_assignments_access ON user_store_assignments
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- ROLES: Allow bootstrap when no tenant context is set
CREATE POLICY roles_access ON roles
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );

-- KEYCLOAK_ROLE_MAPPINGS: Allow bootstrap when no tenant context is set
CREATE POLICY keycloak_role_mappings_access ON keycloak_role_mappings
    USING (
        NULLIF(current_setting('app.current_tenant_id', true), '')::uuid IS NULL
        OR tenant_id = NULLIF(current_setting('app.current_tenant_id', true), '')::uuid
    );
