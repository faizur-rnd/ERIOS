# Implementation Task Register

Status: DRAFT. Each task lists problem, value, dependencies, security, complexity, acceptance, testing, phase.

| ID | Task | Problem | Value | Deps | Security | Complexity | Acceptance | Testing | Phase |
|---|---|---|---|---|---|---|---|---|---|
| T-B1 | Bootstrap provisioning | No seed tenant/user/role/store | Enables login/RBAC | Owner membership model | Idempotent; no prod data | M | Fresh DB yields working login | Integration | B |
| T-B2 | Runtime role + RLS | Superuser bypass; policy drift | Real isolation | DBA role evidence | NOBYPASSRLS | L | Cross-scope tests fail closed | Disposable PG | B |
| T-B3 | De-duplicate entities/configs | Schema drift | Maintainability | — | Correct mapping | M | Hibernate validate passes | Build | B |
| T-B4 | Auth lifecycle | No register/reset | Account self-service | Adapter | Secure recovery | L | Recovery E2E passes | Integration | B |
| T-B5 | Config/security hygiene | Default secrets, CORS | Security | — | Secret handling | M | No default creds in runtime | Scan | B |
| T-B6 | Test infrastructure | Tests not executed | Verification | Disposable infra | Guarded cleanup | M | Suites run + recorded | All | B |
| T-C1 | IdentityProvider SPI | No abstraction | Differentiation | — | Provider isolation | L | Provider-swap test | Unit/Integration | C |
| T-C2 | Keycloak adapter | Embedded calls | Replaceability | T-C1 | Token validation | L | Existing login unchanged | Integration | C |
| T-CMS1 | Admin news page | Placeholder | CMS completeness | CMS API | RBAC | S | List/create/publish works | Jest/E2E | B/C |
| T-CMS2 | Admin careers page | Placeholder | CMS completeness | CMS API | RBAC | S | List/edit/applications | Jest/E2E | B/C |
| T-CMS3 | Admin resources page | Placeholder | CMS completeness | CMS API | RBAC | S | List/create/delete | Jest/E2E | B/C |
| T-PUB1 | Persist inquiries | No-op stub | Real lead capture | Repo | Validation/rate limit | S | Inquiry persisted | Integration | B/C |
| T-PUB2 | Careers endpoint | Empty stub | Public careers | Repo | Published only | S | Returns published vacancies | Integration | B/C |
| T-PUB3 | Routing consolidation | Duplicate routes | Maintainability | — | — | M | Single localized tree | Build/E2E | C |
| T-PUB4 | Token storage | localStorage XSS | Security | Backend cookie support | HttpOnly/SameSite | L | No token in localStorage | Security | C |
| T-D1 | Data source contract | No sales data | Intelligence | Owner source | Scoped access | L | Documented ingestion + metrics | Integration | D |
| T-D2 | Metrics endpoints | Mock dashboards | Trustworthy admin | T-D1 | Scope checks | L | Traceable metrics | Integration | D |
| T-E1 | AI auth/persistence | In-memory/no auth | Safe AI | T-D2 | JWT + scope | XL | No cross-tenant AI access | Security | E |
| T-F1 | Deployment manifests | No K8s | Enterprise deploy | — | Secrets | L | Deployable | Deploy test | F |
| T-F2 | Monitoring/CI | None | Operability | T-F1 | — | M | Dashboards + pipeline | CI | F |
| T-G1 | Full verification | Unverified | Acceptance | B–F | — | M | Recorded results | All | G |

## Priority
P0: T-B1..B6, T-PUB1, T-PUB2. P1: T-C1, T-C2, T-CMS1..3, T-PUB3. P2: T-D1, T-D2, T-E1. P3: T-F1, T-F2, T-PUB4.

## Rule
Do not report a task complete until its tests are actually executed and evidence recorded.
