-- V39: Request correlation enhancement for audit logging
-- Adds request_id to various audit tables for end-to-end tracing

-- Add correlation_id to role_assignment_audits (only if table exists)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'role_assignment_audits') THEN
        ALTER TABLE role_assignment_audits ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
        CREATE INDEX IF NOT EXISTS idx_role_assignment_audits_correlation ON role_assignment_audits(correlation_id);
    END IF;
END $$;

-- Add correlation_id to cross_store_permissions
ALTER TABLE cross_store_permissions ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_cross_store_permissions_correlation ON cross_store_permissions(correlation_id);

-- Add correlation_id to user_roles
ALTER TABLE user_roles ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_user_roles_correlation ON user_roles(correlation_id);

-- Add correlation_id to user_store_assignments
ALTER TABLE user_store_assignments ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_user_store_assignments_correlation ON user_store_assignments(correlation_id);

-- Add correlation_id to oauth_clients
ALTER TABLE oauth_clients ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_oauth_clients_correlation ON oauth_clients(correlation_id);

-- Add correlation_id to oauth_scopes
ALTER TABLE oauth_scopes ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_oauth_scopes_correlation ON oauth_scopes(correlation_id);

-- Add correlation_id to authorization_decision_logs
ALTER TABLE authorization_decision_logs ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_auth_decision_logs_correlation ON authorization_decision_logs(correlation_id);

-- Add correlation_id to authorization_policy_bindings
ALTER TABLE authorization_policy_bindings ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_auth_policy_bindings_correlation ON authorization_policy_bindings(correlation_id);

-- Add correlation_id to authorization_role_hierarchy
ALTER TABLE authorization_role_hierarchy ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_auth_role_hierarchy_correlation ON authorization_role_hierarchy(correlation_id);

-- Add correlation_id to authorization_policies
ALTER TABLE authorization_policies ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_auth_policies_correlation ON authorization_policies(correlation_id);

-- Add correlation_id to authorization_role_versions
ALTER TABLE authorization_role_versions ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(36);
CREATE INDEX IF NOT EXISTS idx_auth_role_versions_correlation ON authorization_role_versions(correlation_id);

-- Ensure RLS policies still work
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        -- Grant on existing tables only
        EXECUTE 'GRANT SELECT, INSERT, UPDATE, DELETE ON cross_store_permissions, user_roles,
            user_store_assignments, oauth_clients, oauth_scopes, authorization_decision_logs,
            authorization_policy_bindings, authorization_role_hierarchy, authorization_policies,
            authorization_role_versions TO retail_app_user';
        -- Grant on role_assignment_audits if it exists
        IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'role_assignment_audits') THEN
            GRANT SELECT, INSERT, UPDATE, DELETE ON role_assignment_audits TO retail_app_user;
        END IF;
    END IF;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        -- Grant on existing tables only
        EXECUTE 'GRANT SELECT ON cross_store_permissions, user_roles,
            user_store_assignments, oauth_clients, oauth_scopes, authorization_decision_logs,
            authorization_policy_bindings, authorization_role_hierarchy, authorization_policies,
            authorization_role_versions TO retail_auditor';
        -- Grant on role_assignment_audits if it exists
        IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'role_assignment_audits') THEN
            GRANT SELECT ON role_assignment_audits TO retail_auditor;
        END IF;
    END IF;
END $$;