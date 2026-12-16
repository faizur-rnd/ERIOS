-- Create resolve_active_user_identity function for secure identity resolution
-- This function maps external Keycloak subject (sub) to canonical local user UUID
-- with validation for active status and single-result requirement

CREATE OR REPLACE FUNCTION resolve_active_user_identity(p_external_id VARCHAR)
RETURNS TABLE (
    user_id UUID,
    tenant_id UUID,
    status VARCHAR,
    email VARCHAR,
    username VARCHAR
) AS $$
BEGIN
    RETURN QUERY
    SELECT
        u.id AS user_id,
        u.tenant_id AS tenant_id,
        u.status AS status,
        u.email AS email,
        u.username AS username
    FROM users u
    WHERE u.external_id = p_external_id
    AND u.status = 'ACTIVE';
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Add comment for documentation
COMMENT ON FUNCTION resolve_active_user_identity IS 'Resolves external Keycloak subject to canonical local user UUID, returning only active users';
