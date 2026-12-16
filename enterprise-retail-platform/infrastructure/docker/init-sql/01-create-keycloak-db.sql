-- Provision the separate database used by Keycloak.
-- Runs only on first initialization of an empty pg_data volume.
SELECT 'CREATE DATABASE keycloak'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'keycloak')\gexec
