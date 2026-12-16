-- Add apply_rls_context function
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

GRANT EXECUTE ON FUNCTION apply_rls_context(
    BOOLEAN, UUID, UUID, UUID, UUID, UUID, UUID, TEXT, TEXT, BOOLEAN
) TO retail_app_user;
GRANT EXECUTE ON FUNCTION apply_rls_context(
    BOOLEAN, UUID, UUID, UUID, UUID, UUID, UUID, TEXT, TEXT, BOOLEAN
) TO retail_dba;
