# Platform Architecture Gap Analysis

Status: DRAFT FOR OWNER REVIEW
Method: static inspection 2026-12-06. Each gap cites evidence and a recommended resolution. This document does not assert fixes are complete.

## 1. Critical (P0) gaps

| ID | Gap | Impact | Evidence | Resolution |
|---|---|---|---|---|
| G-01 | Default datasource is `postgres` superuser, which bypasses RLS | Tenant isolation not enforced in default config | `application.yml:13-15`; `V26__database_roles_and_grants.sql` | Default to `retail_app_user` (NOBYPASSRLS); separate migration owner; verify on disposable PG |
| G-02 | RLS policy-name drift (V1 creates `user_tenant_isolation`/`membership_tenant_isolation`; later migrations drop different names) | Permissive policies may survive and OR together | `PHASE_00_RLS_VERIFICATION_REPORT.md:8-13`; V1/V13/V27/V28 | Forward-only corrective migration; catalog assertions |
| G-03 | No seeded tenant/user/role/store data; realm users have no credentials | Fresh install cannot log in or exercise RBAC | `V2` seeds permissions only; `retail-platform-realm.json:95-148` | Idempotent provisioning + documented dev bootstrap + real E2E fixtures |
| G-04 | Auth lifecycle incomplete (no register/forgot/reset endpoints) | Users cannot self-manage accounts | `KeycloakService` reset helper unwired | Add endpoints via identity adapter |
| G-05 | Duplicate/divergent entities and configs | Schema drift and confusion | `stores/UserStoreAssignment` vs `identity/UserStoreAssignment`; two `SecurityConfig`; two `Country` | Remove/deactivate dead copies; Hibernate `validate` |
| G-06 | AI service has no auth; tenant scope is caller-supplied | Cross-tenant data exposure | `ai-service/.../endpoints/retrieval.py:17,45` | Require JWT; derive tenant/store from token; deny by default |
| G-07 | AI service state is per-request in-memory | Search/ingestion/agents non-functional across calls | `services/retrieval.py:39-40`; `endpoints/ingestion.py:81` | Persist to pgvector/Postgres; align embedding dimensions |
| G-08 | No durable audit-failure policy | High-impact mutations may proceed without audit | `PHASE_00_SECURITY_REMEDIATION_LEDGER.md:14` | Deny-or-outbox policy per owner decision |
| G-09 | Default/weak secrets across compose and config | Credential exposure | `docker-compose.yml:11-12,73-74,93-94`; `application.yml:181,211-212` | Externalize secrets; remove defaults from runtime paths |
| G-10 | Tests not executed (integration/E2E/security) | No verified acceptance | `tests/e2e/playwright-report` (5 skipped) | Guarded disposable infra; run and record |

## 2. CMS gaps

| ID | Gap | Evidence | Resolution |
|---|---|---|---|
| C-01 | Admin `news` placeholder | `admin/news/page.tsx:16-20` | Wire to `/api/cms/admin/news` with list/create/edit/publish |
| C-02 | Admin `careers` placeholder | `admin/careers/page.tsx:16-20` | Wire to `/api/cms/admin/careers` + applications |
| C-03 | Admin `resources` placeholder | `admin/resources/page.tsx:16-20` | Wire to `/api/cms/admin/resources` |
| C-04 | Translation status UI may be incomplete | `admin/translations/page.tsx` uses `TranslationEditor` | Verify against `/api/cms/admin/translations/status` |
| C-05 | CMS tables not all tenant-scoped | `PHASE_00_DATABASE_MIGRATION_REPORT.md:9` | Data-scope matrix + policies |

## 3. Public-site gaps

| ID | Gap | Evidence | Resolution |
|---|---|---|---|
| P-01 | Legacy `POST /api/public/inquiries` does not persist | `corporate/PublicController.java:132-151` | Delegate to `ContactEnquiryRepository` (or deprecate in favor of `/api/cms/public/enquiries`) |
| P-02 | Legacy `GET /api/public/careers` returns empty | `corporate/PublicController.java:157-167` | Delegate to `CareerVacancyRepository` (published only) |
| P-03 | Duplicate corporate routing (top-level + `[locale]`) | `corporate-website/src/app/page.tsx` + `[locale]/` | Consolidate to `[locale]` with default `en`; verify redirects |
| P-04 | Corporate token in `localStorage` | `lib/cmsAuth.ts` | Move to memory + HttpOnly/SameSite cookie via Next route handler; keep CSRF protection |
| P-05 | Corporate vendors private design-system copy | `globals.css:1-7` | Consume `shared/design-system` to prevent drift |
| P-06 | Committed logs/build artifacts in corporate app | `nul`, `*.log`, `tsconfig.tsbuildinfo` | Remove and gitignore |

## 4. Commerce and intelligence gaps

| ID | Gap | Evidence | Resolution |
|---|---|---|---|
| M-01 | No commerce core (catalog UI, cart, checkout, orders) | `shopmart` shell; no Java entities | Deferred per owner decision (intelligence + IAM first) |
| M-02 | No analytics data source | empty `analytics` package; no sales/orders | Confirm ERP/POS/order feed; define ingestion contract; else BLOCKED |
| M-03 | Dashboards show hardcoded values | `web-app/.../dashboard/page.tsx` | Replace with real endpoints after M-02 |
| M-04 | Supplier module missing | empty `suppliers` package; web-app stub | Implement controller or descope |

## 5. Identity gaps

| ID | Gap | Evidence | Resolution |
|---|---|---|---|
| I-01 | No provider abstraction | Keycloak calls embedded in `auth/**` | Introduce `IdentityProvider` SPI; Keycloak adapter |
| I-02 | No native IdP | no native provider | Deferred; design documented |
| I-03 | Tenant claim semantics undefined | `PHASE_00_OWNER_DECISIONS_AND_BLOCKERS.md:13` | Owner decision; validate membership in DB |

## 6. Deployment/observability gaps

| ID | Gap | Evidence | Resolution |
|---|---|---|---|
| D-01 | No K8s/Helm | empty `infrastructure/deployment` | Author manifests/Helm |
| D-02 | No monitoring stack | empty `infrastructure/monitoring` | Prometheus/Grafana/OTel |
| D-03 | No CI/CD | no pipeline files | Add pipeline with tests + scans |
| D-04 | Broken Docker healthchecks (curl absent) | `infrastructure/docker/backend/Dockerfile`; `ai-service/.../Dockerfile` | Use wget/`java` healthcheck or install curl |
