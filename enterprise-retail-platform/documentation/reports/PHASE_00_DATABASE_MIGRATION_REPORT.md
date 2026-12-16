# Phase 00 Database Migration Report

## Status: NOT APPROVED — no migrations created

Existing migrations were preserved. No live Flyway history or database was accessed, and the project has no verified authoritative baseline. Therefore this report makes no claim about which migrations are applied in any environment.

Source review identified RLS-policy cleanup mismatches: V1 creates `user_tenant_isolation` on `users` and `membership_tenant_isolation` on `tenant_memberships`, while later cleanup migrations target different policy names. Because PostgreSQL permissive policies combine with OR, adding a narrower policy does not by itself neutralize a surviving broader policy. This requires a forward-only corrective migration after effective policy expressions and table scope are tested on disposable PostgreSQL.

V5 dynamically applies AI policies and uses `store_id` for transfer recommendations even though that model uses `source_store_id` and `target_store_id`; the migration suppresses errors in its dynamic policy block. CMS tables introduced in later migrations do not all have tenant scope. No FORCE RLS scope was approved.

`PostgresRlsIntegrationTest` currently enables `cleanDisabled(false)` and calls `flyway.clean()` against a configurable/default JDBC URL. It is unsafe to run against any unidentified or shared database. The test was not run. A unique disposable PostgreSQL instance, explicit target assertions, separate owner/runtime identities, and a safe test rewrite are still required.

## Required implementation and evidence

- Owner/DBA-confirmed schema, ownership and runtime-role contract.
- New forward-only migration correcting exact surviving policies and all approved table scope rules.
- Fresh install and upgrade-path verification under disposable PostgreSQL.
- Hibernate schema validation and DBA forward-recovery procedure.
- No production migration has been applied or authorized.
