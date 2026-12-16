-- Create dedicated application database role with NOBYPASSRLS
-- This role will be used by the application instead of postgres superuser
-- Critical for RLS enforcement - superuser bypasses all RLS policies

-- 1. Create the apply_rls_context function (referenced in grants below)
CREATE OR REPLACE FUNCTION apply_rls_context(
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
) RETURNS VOID AS $$
BEGIN
    PERFORM set_config('app.current_tenant_id', COALESCE(p_tenant_id::TEXT, ''), FALSE);
    PERFORM set_config('app.current_user_id', COALESCE(p_user_id::TEXT, ''), FALSE);
    PERFORM set_config('app.current_store_id', COALESCE(p_store_id::TEXT, ''), FALSE);
    PERFORM set_config('app.current_region_id', COALESCE(p_region_id::TEXT, ''), FALSE);
    PERFORM set_config('app.current_country_id', COALESCE(p_country_id::TEXT, ''), FALSE);
    PERFORM set_config('app.current_legal_entity_id', COALESCE(p_legal_entity_id::TEXT, ''), FALSE);
    PERFORM set_config('app.current_user_roles', COALESCE(p_user_roles, ''), FALSE);
    PERFORM set_config('app.current_user_permissions', COALESCE(p_user_permissions, ''), FALSE);
    PERFORM set_config('app.is_cross_store_request', COALESCE(p_is_cross_store_request::TEXT, 'false'), FALSE);
    IF p_is_cross_store_request_override IS NOT NULL THEN
        PERFORM set_config('app.is_cross_store_request', p_is_cross_store_request_override::TEXT, FALSE);
    END IF;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 2. Ensure the role exists (created by init-sql with correct password from env)
-- Do NOT set password here - it's managed by init-sql/environment
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        CREATE ROLE retail_app_user WITH
            LOGIN
            NOSUPERUSER
            INHERIT
            NOCREATEDB
            NOCREATEROLE
            NOREPLICATION
            NOBYPASSRLS
            CONNECTION LIMIT -1;
    END IF;
END $$;

-- Grant necessary permissions to the retail_app_user
GRANT USAGE ON SCHEMA public TO retail_app_user;

-- Grant SELECT, INSERT, UPDATE, DELETE on all current tables
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO retail_app_user;

-- Grant USAGE, SELECT on all sequences
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO retail_app_user;

-- Grant EXECUTE on all functions
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO retail_app_user;

-- Set default privileges for future objects
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO retail_app_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT USAGE, SELECT ON SEQUENCES TO retail_app_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO retail_app_user;

-- Grant permission to set RLS context variables
GRANT EXECUTE ON FUNCTION set_tenant_context(uuid) TO retail_app_user;
GRANT EXECUTE ON FUNCTION clear_tenant_context() TO retail_app_user;
GRANT EXECUTE ON FUNCTION apply_rls_context(
    boolean, uuid, uuid, uuid, uuid, uuid, uuid, text, text, boolean
) TO retail_app_user;
GRANT EXECUTE ON FUNCTION has_cross_store_access(uuid, uuid, varchar, varchar, uuid) TO retail_app_user;
GRANT EXECUTE ON FUNCTION get_user_store_ids(uuid, uuid) TO retail_app_user;
GRANT EXECUTE ON FUNCTION get_user_region_ids(uuid, uuid) TO retail_app_user;
GRANT EXECUTE ON FUNCTION get_user_country_ids(uuid, uuid) TO retail_app_user;
GRANT EXECUTE ON FUNCTION get_user_legal_entity_ids(uuid, uuid) TO retail_app_user;

-- Grant SELECT on validation views
GRANT SELECT ON current_user_store_access TO retail_app_user;
GRANT SELECT ON current_user_region_access TO retail_app_user;
GRANT SELECT ON current_user_country_access TO retail_app_user;

-- Ensure retail_app_user can use the uuid-ossp extension
GRANT USAGE ON SCHEMA public TO retail_app_user;