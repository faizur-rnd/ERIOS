-- Disable FORCE ROW LEVEL SECURITY for bootstrap tables
-- This allows the DevDataBootstrap to insert data when no tenant context is set
-- while keeping RLS enabled for normal operations

ALTER TABLE tenants NO FORCE ROW LEVEL SECURITY;
ALTER TABLE countries NO FORCE ROW LEVEL SECURITY;
ALTER TABLE legal_entities NO FORCE ROW LEVEL SECURITY;
ALTER TABLE regions NO FORCE ROW LEVEL SECURITY;
ALTER TABLE stores NO FORCE ROW LEVEL SECURITY;
ALTER TABLE departments NO FORCE ROW LEVEL SECURITY;
ALTER TABLE store_departments NO FORCE ROW LEVEL SECURITY;
ALTER TABLE user_store_assignments NO FORCE ROW LEVEL SECURITY;
ALTER TABLE roles NO FORCE ROW LEVEL SECURITY;
ALTER TABLE keycloak_role_mappings NO FORCE ROW LEVEL SECURITY;
