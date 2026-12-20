#!/bin/sh
set -eu

: "${APP_DB_PASSWORD:?Set APP_DB_PASSWORD for Docker Compose}"
: "${RETAIL_DBA_PASSWORD:?Set RETAIL_DBA_PASSWORD for Docker Compose}"
: "${RETAIL_AUDITOR_PASSWORD:?Set RETAIL_AUDITOR_PASSWORD for Docker Compose}"

psql -v ON_ERROR_STOP=1 \
     -v app_pw="$APP_DB_PASSWORD" \
     -v dba_pw="$RETAIL_DBA_PASSWORD" \
     -v auditor_pw="$RETAIL_AUDITOR_PASSWORD" \
     --username "$POSTGRES_USER" \
     --dbname "$POSTGRES_DB" <<'SQL'
-- Create required extensions (must be done as superuser before migrations run)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "vector";

-- Create or rotate retail_app_user (least-privilege application runtime role: NOBYPASSRLS, NOCREATEROLE)
SELECT CASE
    WHEN NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_app_user') THEN
        format(
            'CREATE ROLE retail_app_user WITH LOGIN NOSUPERUSER INHERIT NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS CONNECTION LIMIT -1 PASSWORD %L',
            :'app_pw'
        )
    ELSE
        format(
            'ALTER ROLE retail_app_user WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS PASSWORD %L',
            :'app_pw'
        )
END AS _stmt \gexec

-- Create or rotate retail_dba (dedicated migration role)
SELECT CASE
    WHEN NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_dba') THEN
        format(
            'CREATE ROLE retail_dba WITH LOGIN NOSUPERUSER INHERIT NOCREATEDB NOCREATEROLE NOREPLICATION BYPASSRLS CONNECTION LIMIT -1 PASSWORD %L',
            :'dba_pw'
        )
    ELSE
        format(
            'ALTER ROLE retail_dba WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION BYPASSRLS PASSWORD %L',
            :'dba_pw'
        )
END AS _stmt \gexec

-- Create or rotate retail_auditor (read-only audit role)
SELECT CASE
    WHEN NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'retail_auditor') THEN
        format(
            'CREATE ROLE retail_auditor WITH LOGIN NOSUPERUSER INHERIT NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS CONNECTION LIMIT -1 PASSWORD %L',
            :'auditor_pw'
        )
    ELSE
        format(
            'ALTER ROLE retail_auditor WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS PASSWORD %L',
            :'auditor_pw'
        )
END AS _stmt \gexec

-- Restrict schema ownership/DDL strictly to retail_dba; retail_app_user gets USAGE only
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
REVOKE CREATE ON SCHEMA public FROM retail_app_user;
GRANT USAGE ON SCHEMA public TO retail_app_user, retail_dba, retail_auditor;
GRANT CREATE ON SCHEMA public TO retail_dba;

-- Only retail_dba manages auditor role grants
GRANT retail_auditor TO retail_dba WITH ADMIN OPTION;

-- Ensure future tables/sequences created by retail_dba are accessible to retail_app_user/retail_auditor
ALTER DEFAULT PRIVILEGES FOR ROLE retail_dba IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO retail_app_user;
ALTER DEFAULT PRIVILEGES FOR ROLE retail_dba IN SCHEMA public
    GRANT USAGE, SELECT ON SEQUENCES TO retail_app_user;
ALTER DEFAULT PRIVILEGES FOR ROLE retail_dba IN SCHEMA public
    GRANT SELECT ON TABLES TO retail_auditor;
SQL
