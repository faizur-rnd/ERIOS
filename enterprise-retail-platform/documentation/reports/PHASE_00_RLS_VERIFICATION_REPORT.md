# Phase 00 RLS Verification Report

## Status: NOT APPROVED — actual database isolation unverified

No live or disposable database test was run. No runtime role, table ownership, `BYPASSRLS`, superuser status, FORCE RLS behavior, or effective policy set has been verified.

Source evidence from the existing migrations and Java configuration:

- V1 creates tenant policies on core tables and specifically names user and membership policies `user_tenant_isolation` and `membership_tenant_isolation`.
- Later cleanup migrations drop different names for those two tables, leaving a risk that permissive policies survive and OR with later policies.
- V5 policy generation references `store_id` for transfer recommendations whose schema uses source and target store identifiers; that block catches SQL exceptions.
- No approved table-by-table scope matrix or FORCE RLS scope exists.
- `DatabaseConfig` currently sets multiple `app.current_*` PostgreSQL settings at connection checkout using session-scoped `set_config(..., false)`, suppresses SQL failures, then tries to clear on connection close. It does not establish context after transaction begin on the transaction-bound connection.
- The integration test uses a configurable database and unguarded Flyway clean; it was not executed.

## Required verification

Use isolated disposable PostgreSQL with `pgvector`, separate migration owner and non-owner application role. Assert DB name, effective role attributes, relation ownership, and policy catalog before testing. Cover missing/empty context, cross-tenant and cross-store access, all AI tables and transfer sides, rollback, one-connection pool reuse, and failures to establish context. Until this evidence exists, RLS acceptance is blocked.


## Dated isolated database execution ? 2026-12-08

A uniquely named disposable PostgreSQL 15.20 + pgvector database was created specifically for the guarded `PostgresRlsIntegrationTest`, with both disposable and explicit clean flags enabled. Flyway applied the available migrations through V29 and failed at V30. `V30__create_retail_app_user.sql` grants EXECUTE on `apply_rls_context(boolean, uuid, uuid, uuid, uuid, uuid, uuid, text, text, boolean)`, but no migration defines that function. The test exited 1 before data seeding and before any RLS assertion. The disposable container was stopped afterward.

No RLS requirement is VERIFIED. Do not change the applied migration history without confirming the authoritative baseline and deployment state. A forward-compatible migration repair and repeat of all required negative tests remain mandatory.
