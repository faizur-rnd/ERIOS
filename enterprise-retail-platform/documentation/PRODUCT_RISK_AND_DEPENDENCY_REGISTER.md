# Product Risk and Dependency Register

Status: DRAFT FOR OWNER REVIEW

## 1. Owner decisions (blocking)

| ID | Decision | Blocks | Recommended |
|---|---|---|---|
| OD-1 | Authoritative repo/baseline (no Git metadata) | Release acceptance | Provide/confirm |
| OD-2 | Membership model (single `User.tenant` vs multi-tenant) | Membership schema, tenant selector | Confirm |
| OD-3 | Trusted tenant claim + issuer/audience | Tenant mapping | Define; validate membership in DB |
| OD-4 | Table-by-table data-scope matrix + FORCE RLS | RLS acceptance | Approve matrix |
| OD-5 | Trusted ingress/proxy topology | Rate-limit attribution | Provide |
| OD-6 | Redis-outage policy per route | Auth availability | Fail closed for auth/admin |
| OD-7 | Audit-failure policy | High-impact mutations | Deny-or-outbox |
| OD-8 | Intelligence data source (ERP/POS/order feed) | Stage D metrics | Confirm source |

## 2. Security risks

| ID | Risk | Severity | Evidence | Mitigation |
|---|---|---|---|---|
| R-1 | Default superuser DB bypasses RLS | Critical | `application.yml:14` | Use `retail_app_user` |
| R-2 | AI service unauthenticated, caller-supplied tenant | Critical | `ai-service` endpoints | JWT + token-scoped tenant |
| R-3 | Default/weak secrets | High | compose, config | Externalize secrets |
| R-4 | Corporate token in localStorage | High | `cmsAuth.ts` | HttpOnly cookie + CSRF |
| R-5 | RLS policy-name drift | High | Phase 00 RLS report | Forward-only migration |
| R-6 | Actuator wide exposure | Medium | `application.yml:134` | Restrict endpoints |
| R-7 | No durable audit policy | High | Phase 00 ledger | Owner policy + outbox |
| R-8 | No auth lifecycle / MFA | High | auth package | Implement/plan |

## 3. Product/technical risks

| ID | Risk | Impact | Mitigation |
|---|---|---|---|
| P-1 | Commerce core absent | Cannot compete as commerce platform | Scope deferral documented; revisit |
| P-2 | AI is mock/scaffold | Reputational if marketed | Do not claim AI; fix before exposure |
| P-3 | Mock dashboards | Wrong decisions | Replace with real data or label |
| P-4 | Duplicate entities/configs | Bugs, drift | De-duplicate (B3) |
| P-5 | Design-system duplication | Visual drift | Consolidate (PUB-R5) |
| P-6 | No CI/deployment | Not enterprise-ready | Stage F |

## 4. Dependencies

- Keycloak realm/config and credentials for auth tests.
- Disposable PostgreSQL+pgvector and Redis for RLS/integration tests.
- Confirmed data source for intelligence.
- DBA evidence for runtime role and ownership.

## 5. Assumptions

- Existing Phase 00 reports remain the evidence baseline.
- No production resources will be changed without explicit authorization.
- Owner will provide the decisions above before affected stages are marked PASS.
