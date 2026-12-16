-- Keep the pre-RLS identity lookup narrowly callable and pin object resolution.
-- Deployment must explicitly grant EXECUTE to the selected runtime role after
-- confirming that role's identity; PUBLIC execution would expose user metadata.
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
    WHERE u.external_id = p_external_id
      AND u.status = 'ACTIVE';
END;
$$;

REVOKE ALL ON FUNCTION public.resolve_active_user_identity(VARCHAR) FROM PUBLIC;
COMMENT ON FUNCTION public.resolve_active_user_identity(VARCHAR) IS
    'Narrow pre-RLS mapping from an external Keycloak subject to one active local user; grant EXECUTE only to the approved application runtime role.';
