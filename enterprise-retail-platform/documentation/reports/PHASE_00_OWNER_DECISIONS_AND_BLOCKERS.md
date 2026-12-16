# Phase 00 Owner Decisions and Blockers

## Delivery state

**Overall status: NOT APPROVED.** The supplied source tree has no Git metadata, so its authoritative repository and baseline commit remain unverified. No live database, production Keycloak realm, ingress, or production Redis configuration has been inspected. This report records source-level findings only; local defaults are not evidence of production configuration.

## Owner decisions and external evidence required

| Topic | Recommended decision | Approval / external evidence | Blocked work |
|---|---|---|---|
| Authoritative baseline | Identify the source repository, branch, and baseline commit; retain this tree and its backup until reconciled. | Owner must provide/confirm. | Final provenance and release acceptance. |
| Membership model | Preserve the existing single `User.tenant` relationship until the owner confirms whether users can belong to multiple tenants. | Owner approval mandatory. | Membership schema and tenant selector implementation. |
| Tenant claim | Define the trusted Keycloak claim and its issuer/client semantics; always validate membership in the application database. Never treat a request header or claim alone as authorization. | Keycloak deployment configuration and owner approval. | Tenant claim mapping and tenant switching. |
| External subject mapping | Resolve `sub` only through existing `User.externalId`; deny unknown/inactive users. Confirm the narrow pre-RLS lookup mechanism and lifecycle policy. | Owner approval for bootstrap identity contract. | Protected API identity and RLS context remediation. |
| Role provenance | Preserve manual database grants; revoke only assignments proven to be Keycloak-managed. | Data/assignment provenance required. | Role synchronization and revocation. |
| Database roles | Require a non-superuser, non-`BYPASSRLS`, non-owner application role and separate migration/table-owner role. | DBA must provide environment-specific role and ownership evidence; no production edits authorized. | Actual runtime-role RLS verification and deployment readiness. |
| FORCE RLS | Decide scope table by table after identifying owners, maintenance paths, and required bypass workflows. | Owner and DBA approval. | Enforcement for table owners and maintenance identities. |
| Data scope | Approve a table-by-table tenant/store/region/legal-entity matrix, including global CMS content and restricted PII. | Business/data owner approval. | Scope-sensitive policies and migration acceptance. |
| AI visibility | Default-deny ambiguous records. Decide cross-store transfer visibility, forecasts, KPI, model/search, and document scopes; transfer visibility must consider both source and target stores. | Owner approval for product visibility rules. | AI RLS and AI visibility acceptance. |
| CMS content | Preserve corporate-global public content; classify applications, enquiries, comments, revisions, and approvals as restricted until ownership is confirmed. | CMS/data owner approval. | CMS tenantization and PII access acceptance. |
| Spring RLS lifecycle | Set transaction-local context only after transaction start on the transaction-bound connection; verify nested, rollback, and pool-reuse behavior. | No business decision; implementation and PostgreSQL evidence required. | Safe RLS context and pool verification. |
| Trusted proxies | Trust forwarded address data only from explicitly configured ingress/proxy addresses; otherwise use the socket peer. | Deployment ingress topology required. | Accurate client attribution and deployed rate-limit identity. |
| Redis outage | Fail closed for authentication, recovery, public writes, and administrative writes; define bounded ordinary-read behavior. | Owner availability/security approval and route inventory. | Route-specific outage policy. |
| Audit persistence | Deny high-impact mutations when durable audit cannot be recorded; define recovery/outbox behavior. | Owner approval of availability policy and retention. | High-impact mutation audit acceptance. |
| Test infrastructure | Run only on unique disposable PostgreSQL/Redis instances with asserted database, role, owner, and no shared volumes. Remove reusable unguarded `Flyway.clean()`. | Environment/tooling evidence required. | Actual RLS, pool, Redis, and integration verification. |

## Verified source facts and limitations

- The supplied project directory is not a Git working copy. A recoverable source backup was reported created at `D:\AZR\Products\POC\EcomV2\enterprise-retail-platform.phase00-backup-20261205`; it excluded environment files and build/dependency directories, so it is not an exact full-tree clone.
- `RateLimitFilter` reads `X-Forwarded-For` and `X-Real-IP` directly. `AuthController` independently enforces login and refresh limits and also reads those headers. `RateLimitService` logs identifiers and fails open when Redis errors occur.
- `application.yml` uses local/default datasource and Redis settings. These do not establish production role, database, or proxy configuration.
- Prior source audit found `DatabaseConfig` using session-level RLS settings and swallowing setup/cleanup SQL errors. The active Spring transaction/connection lifecycle has not been experimentally verified here.
- Prior source audit found an existing RLS integration test that calls `Flyway.clean()` and defaults to a named local database. It must not be run until safely redesigned and target assertions are in place.
- No live database or Keycloak configuration has been verified.

## Required next evidence

1. Owner-supplied authoritative repository and baseline commit.
2. Approved tenant membership, claim, data-scope, transfer, audit-failure, and availability decisions.
3. Environment-specific database role/ownership evidence and trusted ingress addresses.
4. Successful disposable PostgreSQL/Redis test runs using the real runtime role, including pool reuse and negative cross-scope cases.
5. Backend, frontend, AI, E2E, dependency/security scan, and deployment checks with recorded commands and results.

## Recommended next implementation authorization boundary

Authorize a local-only R2/R7/R5 implementation tranche after confirming the authoritative source baseline and the identity-bootstrap contract. Limit database work to a new forward-only migration and disposable PostgreSQL verification; first replace the unguarded integration-test cleanup with explicit disposable-target guards. Do not authorize production database, Keycloak, ingress, Redis, credentials, or deployment changes through that tranche. After its runtime-role and pool-isolation evidence passes, authorize the table-by-table AI/CMS scope tranche using the owner-approved data-scope matrix. Keep production rollout as a separate authorization.
