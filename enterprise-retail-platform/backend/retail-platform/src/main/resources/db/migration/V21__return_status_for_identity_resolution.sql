-- Return a single mapped account's status so the application can distinguish
-- inactive/locked/deleted accounts from unknown external subjects and deny them.
-- V20's PUBLIC privilege revocation and fixed search_path remain in force.
CREATE OR REPLACE FUNCTION public.resolve_active_user_identity(p_external_id VARCHAR)
RETURNS TABLE (
    user_id UUID,
    tenant_id UUID,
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
    SELECT u.id, u.tenant_id, u.status, u.email, u.username
    FROM public.users AS u
    WHERE u.external_id = p_external_id;
END;
$$;

REVOKE ALL ON FUNCTION public.resolve_active_user_identity(VARCHAR) FROM PUBLIC;
COMMENT ON FUNCTION public.resolve_active_user_identity(VARCHAR) IS
    'Narrow pre-RLS mapping from an external subject to one local account; callers must reject every non-ACTIVE status. EXECUTE is not granted to PUBLIC.';
