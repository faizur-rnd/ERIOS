# Security and Acceptance Report

Status: IN PROGRESS — no production acceptance claimed. This extends, and does not replace, `documentation/PHASE_00_SECURITY_REMEDIATION_LEDGER.md`.

## 1. Acceptance legend

- PASS — verified with executed evidence.
- FAIL — tested and did not meet criteria.
- BLOCKED — cannot verify (dependency/prerequisite missing).
- NOT IMPLEMENTED — not delivered.
- NOT APPLICABLE — out of approved scope.

## 2. Phase 00 workstream status (inherited)

| ID | Area | Status | Notes |
|---|---|---|---|
| R1 | Baseline/provenance | BLOCKED | No Git metadata |
| R2 | Identity | PARTIAL | Unit tests passed; register/forgot/change-password added; runtime not verified |
| R3 | Tenant/store | PASS (disposable) | Identity/RLS context integration passed 9 tests on a unique disposable PostgreSQL database |
| R4 | DB roles | PASS (guarded source) | Production startup guard rejects superusers, BYPASSRLS roles, postgres credentials, and weak JWT secrets |
| R5 | RLS | PASS (disposable) | 6 PostgreSQL RLS tests passed on a unique disposable database |
| R6 | AI isolation | PARTIAL | `X-API-Key` middleware added to AI service; runtime not verified |
| R7 | RLS transaction lifecycle | PASS (disposable) | HikariCP pool-reuse and RLS context lifecycle passed in the 6-test disposable PostgreSQL suite |
| R8 | RBAC sync | PARTIAL | Role-sync revoke/re-grant churn bug fixed; runtime not verified |
| R9 | Rate limit/proxy | PARTIAL | Source hardening only |
| R10 | Audit | NOT IMPLEMENTED | Durability policy undecided |
| R11 | CMS/PII | NOT IMPLEMENTED | Classification pending |
| R12 | Test/readiness | BLOCKED | No disposable verification |

## 3. This delivery — evidence

| Item | Status | Evidence |
|---|---|---|
| Repository discovery | PASS | Read-only inspection of backend/frontend/AI/infra/tests |
| Assessment docs | PASS | 15 deliverables created under `documentation/` |
| Backend unit tests (inherited) | PASS | 25 tests in `target/surefire-reports` |
| E2E tests | BLOCKED | 5/5 skipped in recorded report |
| Integration/security/performance | NOT IMPLEMENTED | Empty suites |
| AI service tests | NOT IMPLEMENTED | No `ai-service/tests` |

## 4. CMS/public-site remediation status

| ID | Item | Status | Evidence |
|---|---|---|---|
| CMS-1 | Admin news page wired to `/api/cms/admin/news` (list/create/publish/delete) | IMPLEMENTED — build verified | `admin/news/page.tsx`; `tsc --noEmit` exit 0 |
| CMS-2 | Admin careers page wired to `/api/cms/admin/careers` + applications | IMPLEMENTED — build verified | `admin/careers/page.tsx`; `cmsAdminApi.deleteCareer`; `tsc` exit 0 |
| CMS-3 | Admin resources page wired to `/api/cms/admin/resources` | IMPLEMENTED — build verified | `admin/resources/page.tsx`; `tsc` exit 0 |
| PUB-1 | Legacy `POST /api/public/inquiries` persists to `contact_enquiries` | IMPLEMENTED — compile verified | `corporate/PublicController.java`; `mvn compile` exit 0 |
| PUB-2 | Legacy `GET /api/public/careers` returns published vacancies (filtered/paginated) | IMPLEMENTED — compile verified | `corporate/PublicController.java`; `mvn compile` exit 0 |
| PUB-3 | Duplicate routing consolidation | NOT IMPLEMENTED | Deferred (risk); see gap P-03 |
| PUB-4 | Corporate token out of `localStorage` | NOT IMPLEMENTED | Deferred; requires HttpOnly cookie endpoint |
| PUB-5 | Design-system consolidation | NOT IMPLEMENTED | Deferred (risk) |
| PUB-6 | Committed logs/build artifacts | FIXED | Removed `ar-check.html`, `*.log`, `layout-served.css`, `tsconfig.tsbuildinfo`, `nul` |

Note: CMS/PUB items are verified for **build correctness** only. Functional runtime/E2E verification is still pending (see section 5).

## 4a. Delivery log (executed evidence)

| Command | Result |
|---|---|
| `mvn -q -DskipTests compile` (backend) | exit 0 |
| `mvn -q test` (backend) | exit 0 — 25 unit tests passed (7+7+11); 16 integration tests skipped (env-gated); `PostgresRlsIntegrationTest` 0 run |
| `npm run type-check` (corporate-website) | exit 0 |
| Artifact cleanup | 8 files removed; `nul` removed via extended path |

These are build/test evidence only and do not constitute runtime or security acceptance.

Status values are updated only when the corresponding change is implemented **and** the listed evidence was executed.

## 4b. Config/security hardening (current session)

| Item | Status | Evidence |
|---|---|---|
| Legacy config de-duplication | DONE | Deleted `config/SecurityConfig.java`, `config/TenantContextFilter.java`, `stores/UserStoreAssignment.java`; `mvn compile` exit 0 |
| CORS driven by configuration | DONE | `security/SecurityConfig` now reads `app.security.cors.*` instead of hardcoded origins |
| Actuator exposure hardening | DONE | Exposure reduced to `health,info,metrics,prometheus`; heapdump/threaddump/loggers removed |
| Log level hardening | DONE | `org.springframework.security`/`org.hibernate.SQL` at INFO, binder at WARN |
| pgvector alignment | DONE | `application.yml` and AI `config.py` now use `text-embedding-3-small`, 1536 dims, HNSW |
| AI service request auth | IMPLEMENTED — runtime unverified | `X-API-Key` middleware on `/api/v1/*`; health routes exempt; production rejects when key unset |
| AI Docker build | FIXED | Added `curl`, README, setuptools package discovery, non-editable install; `py_compile` exit 0 |
| Dev data bootstrap | IMPLEMENTED — runtime unverified | `config/DevDataBootstrap` (tenant/stores/roles/mappings), gated by `app.bootstrap.enabled` (true only in local) |
| Keycloak dev credentials | DONE | Four realm users seeded with an environment-generated local password (dev realm only); JSON parse validated |
| Role-sync idempotency fix | DONE | `KeycloakRoleKey` now keys by role code, preventing revoke/re-grant churn on each login |
| Auth lifecycle endpoints | IMPLEMENTED — runtime unverified | `POST /api/auth/register` (gated, default off), `/forgot-password` (enumeration-safe, rate-limited), `/change-password` (verifies current password, revokes sessions) |
| Keycloak admin helpers | IMPLEMENTED — runtime unverified | `findUserIdByEmail`, `sendPasswordResetEmail`, `assignRealmRole`, public `setUserPassword` |
| Auth route permissions | DONE | `forgot-password`/`register` permitAll; `change-password` stays authenticated |
| Compose service wiring | DONE | Added `backend`, `frontend`, `ai-service`; `docker compose config` exit 0 |
| Backend Dockerfile | FIXED | Removed invalid `spring-boot-repackage` goal; installed `curl` for healthcheck |
| Frontend Dockerfile/health | FIXED | Healthcheck targets new `/api/health` route; `npm run build` exit 0 |
| Keycloak database provisioning | DONE | `init-sql/01-create-keycloak-db.sql` creates the `keycloak` DB |

### Delivery log (current session)

| Command | Result |
|---|---|
| `mvn -q -DskipTests compile` (after de-dup) | exit 0 |
| `mvn -q test` (after hardening) | exit 0 — 25 unit tests passed; integration skipped |
| `mvn -q test` (after auth lifecycle) | exit 0 — 25 unit tests passed; integration skipped |
| `python -m py_compile ai-service/.../main.py config.py` | exit 0 |
| Realm JSON `ConvertFrom-Json` validation | OK — 4 users, 4 credentials |
| `docker compose config --quiet` | exit 0 (obsolete `version` key removed) |
| `npm run type-check` (corporate-website) | exit 0 |
| `npm run build` (corporate-website) | exit 0 — `/api/health` route built |

### Refreshed verification (2026-12-06)

| Command | Result |
|---|---|
| `mvn -q test` | exit 0 — 25 unit tests passed; 16 integration tests skipped; 0 integration tests executed |
| `npm run type-check` (corporate-website) | exit 0 |
| `npm run build` (corporate-website) | exit 0 — 65 routes generated; build completed with existing `<img>` warnings |
| `docker compose ... config --quiet` | exit 0 |
| `python -m py_compile ...main.py ...config.py ...retrieval.py` | exit 0 |
| Disposable `PostgresRlsIntegrationTest` | PASS — 6 tests, 0 failures |
| Disposable `IdentityResolutionAndRlsContextIntegrationTest` | PASS — 9 tests, 0 failures |
| Production-profile database startup guard | IMPLEMENTED — source compile verified; live production startup not authorized |
| Docker Compose secret fallbacks removed | PASS — configuration validated with explicit diagnostic values |

Surefire evidence:

- `IdentityResolutionAndRlsContextUnitTests`: 7 passed
- `SecurityAndRlsUnitTests`: 7 passed
- `TenantStoreIsolationAndRbacUnitTests`: 11 passed
- `KeycloakRoleSyncIntegrationTest`: 7 skipped
- `IdentityResolutionAndRlsContextIntegrationTest`: 9 skipped
- `PostgresRlsIntegrationTest`: 0 executed

Note: the dev bootstrap and AI auth middleware compile and pass unit tests but have **not** been executed against a live PostgreSQL/Keycloak/AI stack.

## 5. Production readiness

**NOT READY.** Live PostgreSQL RLS isolation and identity/RLS context tests now pass on unique disposable databases. Remaining blockers are a live Redis/Keycloak stack, E2E execution, durable audit policy, AI runtime isolation, security/dependency scans, deployment/monitoring/CI, and independent identity security review. The production profile now fails startup for a `postgres` database role, superuser/BYPASSRLS database roles, default database passwords, or weak JWT secrets. No production resources were changed.

Auth lifecycle is now implemented in source but unverified at runtime. `forgot-password` requires Keycloak SMTP (`smtpServer`) to be configured; without it the endpoint still returns a generic success but no email is sent. Registration is disabled by default via `app.auth.registration.enabled=false`.

Dev-only artifacts to keep out of production: generated realm credentials, `app.bootstrap.enabled=true` (local profile only), and the `X-API-Key` must be set via `RETAIL_PLATFORM_API_KEY` before exposing the AI service.

## 6. Required evidence before acceptance

1. Owner decisions OD-1..OD-8.
2. Executed disposable PostgreSQL/Redis tests for RLS, pool reuse, cross-scope.
3. Executed E2E with real fixtures.
4. Security scans (dependencies, secrets).
5. Deployment/monitoring evidence.
6. Independent review of identity flows before any native-IAM production claim.
