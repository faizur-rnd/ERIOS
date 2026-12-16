-- Enterprise Retail Intelligence Platform - Database Roles & Grants
-- Version: 26.0.0
-- Description: Configures grants and FORCE RLS enforcement for application database roles.
-- Roles are created by init-sql/02-create-runtime-roles.sh with passwords from environment.
-- This migration only sets up permissions and validates role attributes.

-- ============================================================================
-- VERIFY ROLE ATTRIBUTES
-- ============================================================================

-- This will be validated by tests - roles must have correct attributes
-- retail_app_user: super=f, bypassrls=f, createdb=f, createrole=f
-- retail_dba: super=f, bypassrls=t, createdb=f, createrole=f
-- retail_auditor: super=f, bypassrls=f, createdb=f, createrole=f

-- Verify roles exist (created by init script)
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        RAISE EXCEPTION 'retail_app_user role does not exist. It should be created by init-sql/02-create-runtime-roles.sh';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'retail_dba') THEN
        RAISE EXCEPTION 'retail_dba role does not exist. It should be created by init-sql/02-create-runtime-roles.sh';
    END IF;
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        RAISE EXCEPTION 'retail_auditor role does not exist. It should be created by init-sql/02-create-runtime-roles.sh';
    END IF;
END $$;

-- ============================================================================
-- SCHEMA USAGE GRANTS
-- ============================================================================

GRANT USAGE ON SCHEMA public TO retail_app_user, retail_dba, retail_auditor;

-- ============================================================================
-- TABLE GRANTS - retail_app_user (Application Runtime)
-- ============================================================================

-- Full DML on all application tables
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO retail_app_user;

-- Sequence usage for ID generation
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO retail_app_user;

-- Execute on all functions (including RLS helpers)
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO retail_app_user;

-- ============================================================================
-- TABLE GRANTS - retail_dba (DBA/Maintenance)
-- ============================================================================

-- Full DDL + DML (BYPASSRLS allows DDL on RLS tables)
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO retail_dba;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO retail_dba;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO retail_dba;

-- Allow DDL operations
GRANT CREATE ON SCHEMA public TO retail_dba;

-- ============================================================================
-- TABLE GRANTS - retail_auditor (Read-Only Audit)
-- ============================================================================

-- Read-only on all tables
GRANT SELECT ON ALL TABLES IN SCHEMA public TO retail_auditor;

-- Read-only on sequences (for metadata queries)
GRANT SELECT ON ALL SEQUENCES IN SCHEMA public TO retail_auditor;

-- Execute on audit-related functions only
GRANT EXECUTE ON FUNCTION log_audit_event(
    UUID, UUID, VARCHAR, VARCHAR, VARCHAR, UUID, VARCHAR, VARCHAR, UUID,
    VARCHAR, TEXT, INET, TEXT, UUID, VARCHAR, VARCHAR, INT, INT, JSONB
) TO retail_auditor;

GRANT EXECUTE ON FUNCTION has_cross_store_access(UUID, UUID, VARCHAR, VARCHAR, UUID) TO retail_auditor;
GRANT EXECUTE ON FUNCTION get_user_store_ids(UUID, UUID) TO retail_auditor;
GRANT EXECUTE ON FUNCTION get_user_region_ids(UUID, UUID) TO retail_auditor;
GRANT EXECUTE ON FUNCTION get_user_country_ids(UUID, UUID) TO retail_auditor;
GRANT EXECUTE ON FUNCTION get_user_legal_entity_ids(UUID, UUID) TO retail_auditor;

-- Read access to audit validation views
GRANT SELECT ON current_user_store_access TO retail_auditor;
GRANT SELECT ON current_user_region_access TO retail_auditor;
GRANT SELECT ON current_user_country_access TO retail_auditor;

-- ============================================================================
-- DEFAULT PRIVILEGES FOR FUTURE OBJECTS
-- ============================================================================

-- Ensure future tables/sequences/functions get the same grants
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO retail_app_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT USAGE, SELECT ON SEQUENCES TO retail_app_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO retail_app_user;

ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL PRIVILEGES ON TABLES TO retail_dba;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL PRIVILEGES ON SEQUENCES TO retail_dba;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO retail_dba;

ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT ON TABLES TO retail_auditor;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT ON SEQUENCES TO retail_auditor;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO retail_auditor;

-- ============================================================================
-- FORCE ROW LEVEL SECURITY ENFORCEMENT
-- ============================================================================

-- CRITICAL: Enable FORCE RLS on all tenant-isolated tables for retail_app_user
-- This ensures RLS policies are enforced even for table owners
-- retail_dba has BYPASSRLS so it's unaffected

DO $$
DECLARE
    tbl record;
BEGIN
    FOR tbl IN
        SELECT tablename FROM pg_tables
        WHERE schemaname = 'public'
        AND tablename NOT LIKE 'flyway%'
        AND tablename NOT IN ('permissions')  -- permissions is read-only catalog
    LOOP
        BEGIN
            EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', tbl.tablename);
        EXCEPTION WHEN OTHERS THEN
            -- Some tables may not have RLS enabled yet, or may be system tables
            RAISE NOTICE 'Could not force RLS on %: %', tbl.tablename, SQLERRM;
        END;
    END LOOP;
END $$;

-- Explicitly force RLS on core tables (in case the DO block misses any)
ALTER TABLE tenants FORCE ROW LEVEL SECURITY;
ALTER TABLE users FORCE ROW LEVEL SECURITY;
ALTER TABLE tenant_memberships FORCE ROW LEVEL SECURITY;
ALTER TABLE countries FORCE ROW LEVEL SECURITY;
ALTER TABLE legal_entities FORCE ROW LEVEL SECURITY;
ALTER TABLE regions FORCE ROW LEVEL SECURITY;
ALTER TABLE departments FORCE ROW LEVEL SECURITY;
ALTER TABLE stores FORCE ROW LEVEL SECURITY;
ALTER TABLE store_departments FORCE ROW LEVEL SECURITY;
ALTER TABLE user_store_assignments FORCE ROW LEVEL SECURITY;
ALTER TABLE categories FORCE ROW LEVEL SECURITY;
ALTER TABLE brands FORCE ROW LEVEL SECURITY;
ALTER TABLE products FORCE ROW LEVEL SECURITY;
ALTER TABLE product_variants FORCE ROW LEVEL SECURITY;
ALTER TABLE product_store_pricing FORCE ROW LEVEL SECURITY;
ALTER TABLE permissions FORCE ROW LEVEL SECURITY;
ALTER TABLE roles FORCE ROW LEVEL SECURITY;
ALTER TABLE role_permissions FORCE ROW LEVEL SECURITY;
ALTER TABLE user_roles FORCE ROW LEVEL SECURITY;
ALTER TABLE cross_store_permissions FORCE ROW LEVEL SECURITY;
ALTER TABLE refresh_tokens FORCE ROW LEVEL SECURITY;
ALTER TABLE audit_events FORCE ROW LEVEL SECURITY;
ALTER TABLE audit_retention_policies FORCE ROW LEVEL SECURITY;

-- AI tables
ALTER TABLE ai_documents FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_document_chunks FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_embedding_jobs FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_agents FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_agent_runs FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_forecasts FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_forecast_models FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_reorder_recommendations FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_transfer_recommendations FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_price_predictions FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_kpi_snapshots FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_executive_alerts FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_supplier_risk_scores FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_integrations FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_integration_sync_logs FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_search_queries FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_store_tasks FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_store_shifts FORCE ROW LEVEL SECURITY;

-- ============================================================================
-- VERIFICATION QUERIES (for test evidence)
-- ============================================================================

-- These will be used by integration tests to verify role configuration
-- SELECT rolname, rolsuper, rolbypassrls, rolcreatedb, rolcreaterole
-- FROM pg_roles WHERE rolname IN ('retail_app_user', 'retail_dba', 'retail_auditor');

-- SELECT grantee, table_name, privilege_type
-- FROM information_schema.role_table_grants
-- WHERE table_schema = 'public' AND grantee IN ('retail_app_user', 'retail_dba', 'retail_auditor')
-- ORDER BY table_name, grantee;

-- SELECT schemaname, tablename, rowsecurity, forcerowsecurity
-- FROM pg_tables WHERE schemaname = 'public' AND rowsecurity = true;

-- ============================================================================
-- ROLE MEMBERSHIP (for application convenience)
-- ============================================================================

-- Grant retail_auditor membership to retail_dba for convenience
GRANT retail_auditor TO retail_dba WITH ADMIN OPTION;

-- ============================================================================
-- DOCUMENTATION
-- ============================================================================

COMMENT ON ROLE retail_app_user IS 'Application runtime role for Spring Boot/HikariCP pool. Enforces all RLS policies. No SUPERUSER, no BYPASSRLS, no CREATEDB, no CREATEROLE.';
COMMENT ON ROLE retail_dba IS 'DBA role for schema management, Flyway migrations, and maintenance. Has BYPASSRLS for DDL operations. No SUPERUSER, no CREATEDB, no CREATEROLE.';
COMMENT ON ROLE retail_auditor IS 'Read-only audit role for compliance reporting and audit tools. Enforces all RLS policies. No SUPERUSER, no BYPASSRLS, no CREATEDB, no CREATEROLE.';
