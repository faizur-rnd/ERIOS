#!/bin/sh
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<SQL
-- Create required extensions (must be done as superuser before migrations run)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "vector";

-- Create retail_app_user (application runtime role)
DO \$\$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        CREATE ROLE retail_app_user WITH
            LOGIN
            NOSUPERUSER
            INHERIT
            NOCREATEDB
            NOCREATEROLE
            NOREPLICATION
            NOBYPASSRLS
            CONNECTION LIMIT -1
            PASSWORD '${APP_DB_PASSWORD}';
    END IF;
END \$\$;
ALTER ROLE retail_app_user PASSWORD '${APP_DB_PASSWORD}';

-- Grant CREATEROLE to retail_app_user so it can run V26 migration
ALTER ROLE retail_app_user CREATEROLE;

-- Create retail_dba (DBA role for migrations with BYPASSRLS)
DO \$\$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'retail_dba') THEN
        CREATE ROLE retail_dba WITH
            LOGIN
            NOSUPERUSER
            INHERIT
            NOCREATEDB
            NOCREATEROLE
            NOREPLICATION
            BYPASSRLS
            CONNECTION LIMIT -1
            PASSWORD '${RETAIL_DBA_PASSWORD:?Set RETAIL_DBA_PASSWORD for Docker Compose}';
    END IF;
END \$\$;

-- Create retail_auditor (read-only audit role)
DO \$\$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        CREATE ROLE retail_auditor WITH
            LOGIN
            NOSUPERUSER
            INHERIT
            NOCREATEDB
            NOCREATEROLE
            NOREPLICATION
            NOBYPASSRLS
            CONNECTION LIMIT -1
            PASSWORD '${RETAIL_AUDITOR_PASSWORD:?Set RETAIL_AUDITOR_PASSWORD for Docker Compose}';
    END IF;
END \$\$;

-- Grant role memberships with admin option
GRANT retail_auditor TO retail_dba WITH ADMIN OPTION;
GRANT retail_auditor TO retail_app_user WITH ADMIN OPTION;

-- Basic schema usage
GRANT USAGE ON SCHEMA public TO retail_app_user, retail_dba, retail_auditor;

-- Grant CREATE on schema public for Flyway migrations (retail_app_user runs migrations)
GRANT CREATE ON SCHEMA public TO retail_app_user, retail_dba;

-- Note: All other GRANTs (on tables, sequences, functions, views, FORCE RLS) are handled by Flyway migrations (V26, V30, V31)
-- This script only creates the roles with the correct passwords from environment
SQL
