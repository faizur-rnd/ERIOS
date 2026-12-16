# Spring Boot Verification Report ? 2026-12-08

Command: `mvn -q test` from `backend/retail-platform` ? exit 0. Surefire evidence shows 25 unit tests passed; 16 integration tests were skipped (7 Keycloak role-sync and 9 identity/RLS-context tests). The general run does not verify PostgreSQL, Keycloak, Redis, or runtime roles.

A guarded targeted run used a uniquely named disposable PostgreSQL 15.20 + pgvector database (`retail_platform_rls_test_g10_20261207`) with `RLS_TEST_DISPOSABLE=1` and `RLS_TEST_ALLOW_CLEAN=1`. Flyway validated 29 migrations and applied them through V29. Migration V30 failed because its `GRANT EXECUTE ON FUNCTION apply_rls_context(...)` names a function absent from the schema. The targeted command exited 1; RLS test setup stopped before seed data and policy assertions. The disposable database container created for this run was stopped. No other container/database was changed.

Do not treat the general Maven test exit 0 as Spring integration/security acceptance. Resolve the V30 migration defect through an approved forward-compatible migration strategy, then run the complete isolated RLS, role, Keycloak, Redis, and Spring integration suites.
