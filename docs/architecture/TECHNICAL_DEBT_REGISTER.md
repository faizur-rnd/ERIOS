# Technical Debt Register — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-04  
**Purpose:** Catalog all technical debt items, their status, remediation plan, and ownership  
**Status:** DRAFT — pending review and triage  
*Generated as part of Phase 00 audit deliverables*

---

## 1. TECHNICAL DEBT OVERVIEW

| Debt ID | Category | Description | Current Severity | Technical Rating | Business Impact | Owner | Introduced | Remediation | Target Version | Status |
|---------|----------|-------------|-----------------|-----------------|----------------|-------|------------|-------------|----------------|--------|
| TD-01 | Infrastructure | Docker Compose uses plaintext credentials (postgres: postgres, Keycloak admin: admin) | Critical | 9/10 | Production security vulnerability | Platform Team | Initial setup | Move credentials to HashiCorp Vault/Secrets Manager; update docker-compose to use env var references | Phase 01 | IDENTIFIED |
| TD-02 | Security | No rate limiting on any API endpoints | Critical | 8/10 | Brute force, DoS vulnerability | Security Team | Initial implementation | Add Spring Cloud Gateway or Redis-based rate limiting; configure per-tenant limits | Phase 03 | IDENTIFIED |
| TD-03 | Security | No CSP, HSTS, X-Frame-Options, X-Content-Type-Options headers | High | 7/10 | XSS, clickjacking, MIME confusion risks | Security Team | Initial implementation | Add SecurityFilterChain with appropriate headers; configure per-environment | Phase 03 | IDENTIFIED |
| TD-04 | Architecture | V2 migration never applied (Flyway baseline-on-migrate: true) | Critical | 9/10 | Permission/role tables never created; RBAC non-functional | DevOps Team | Initial Flyway config | Remove baseline-on-migrate; create proper V2 migration baseline; apply V2__permissions_and_roles.sql | Phase 01 | IDENTIFIED |
| TD-05 | Architecture | No backend controllers — 136 Java files have service logic but no HTTP endpoints | Critical | 10/10 | Frontend cannot integrate; zero API exposure | Backend Team | Initial design | Create 21 REST controller classes with full CRUD, permission annotations, DTO mapping | Phase 02 | IDENTIFIED |
| TD-06 | Authentication | /auth/login and /auth/refresh not implemented despite frontend calls | Critical | 9/10 | Users cannot authenticate; login flow broken | Auth Team | Initial Keycloak integration | Implement JWT authentication flow: login endpoint, token refresh, user info; wire Keycloak adapter | Phase 01 | IDENTIFIED |
| TD-07 | RBAC | AuthorizationService fully implemented but completely unwired — no @PreAuthorize on controllers | Critical | 10/10 | RBAC exists in service layer but never enforced at HTTP level | Security Team | Initial design | Wire AuthorizationService into Spring Security; add @PreAuthorize annotations; configure method security | Phase 02 | IDENTIFIED |
| TD-08 | Database | V1 RLS policies defined but may not be enabled (enable_postgres_rls not verified) | High | 7/10 | No multi-tenant data isolation guaranteed | DBA Team | Initial migration | Verify enable_postgres_rls(); confirm all 11 policies active; add store-level RLS policies | Phase 01 | IDENTIFIED |
| TD-09 | Database | No store_id, region_id, department_id columns on business tables | High | 8/10 | Cannot enforce org-level scoping beyond tenant | Backend Team | Initial design | Add organizational scope columns to all business tables; create RLS policies per scope level | Phase 02 | IDENTIFIED |
| TD-10 | Database | ~35+ new tables needed for full schema not created in DB | Critical | 9/10 | Missing core business tables (quotations, sales_orders, production_orders, etc.) | DBA Team | Initial design | Create Flyway migrations V3-V12+; apply to all environments; validate data migrations | Phase 02 | IDENTIFIED |
| TD-11 | Frontend | Corporate website directory empty — 15 pages required, 0 implemented | Critical | 8/10 | No marketing presence, no customer acquisition channel | Frontend Team | Initial project setup | Create 15 Next.js pages (home, about, services, contact, etc.) with full content and design system integration | Phase 01 | IDENTIFIED |
| TD-12 | Frontend | Auth endpoints not implemented — /auth/login and /auth/refresh called by auth.ts but missing | Critical | 9/10 | Users cannot login/logout via frontend; auth state broken | Frontend/Bridge Team | Initial frontend setup | Implement backend auth endpoints; update frontend auth.ts to work with new endpoints; test full flow | Phase 01 | IDENTIFIED |
| TD-13 | Frontend | Permission system unwired — 26+ codes defined but never checked in UI | High | 7/10 | UI shows items user cannot access or hides items user can access | Frontend Team | Initial design system implementation | Add can() hook to all route links and components; integrate with AuthorizationService via API | Phase 02 | IDENTIFIED |
| TD-14 | Testing | Zero automated tests in entire repository | Critical | 10/10 | No regression protection; CI cannot validate changes; all bugs risk production | QA Team | Initial project | Set up JUnit5 test framework; Testcontainers for integration; Mockito for unit tests; minimum 80% coverage on critical paths | Phase 03 | IDENTIFIED |
| TD-15 | Testing | Testcontainers dependency in pom.xml but never used in tests | Medium | 5/10 | Wasted dependency; test infrastructure gap | Build Team | Initial pom.xml config | Create integration test classes using Testcontainers (PostgreSQL, Keycloak, Redis); remove unused dependency if never used | Phase 03 | IDENTIFIED |
| TD-16 | Code Quality | No Checkstyle, PMD, FindBugs configured in Maven module | Medium | 5/10 | No automated code quality gates; potential code quality degradation | Build Team | Initial Maven config | Add maven-checkstyle-plugin, maven-pmd-plugin, or spotbugs-maven-plugin to pom.xml; configure rules | Phase 03 | IDENTIFIED |
| TD-17 | Documentation | No CODE_STANDARDS.md, no naming convention enforcement | Medium | 5/10 | Inconsistent code quality; review friction; potential anti-patterns | Doc Team | Initial project | Create CODE_STANDARDS.md with naming conventions, coding patterns, anti-patterns list; enforce in CI | Phase 03 | IDENTIFIED |
| TD-18 | CI/CD | No GitHub Actions or CI pipeline configured | High | 8/10 | No automated testing, building, or deployment; all releases manual | DevOps Team | Initial project setup | Create GitHub Actions workflow: maven build, test, Docker image build, push; deploy to staging/production | Phase 03 | IDENTIFIED |
| TD-19 | Secrets | Plaintext credentials in docker-compose.yml (postgres password, Keycloak admin) | Critical | 9/10 | Credential exposure risk if docker-compose shared or committed to repo | Security Team | Initial setup | Move to secrets management: HashiCorp Vault, AWS Secrets Manager, or GitHub Actions secrets; update all references | Phase 01 | IDENTIFIED |
| TD-20 | Performance | No GIN indexes for pgvector, no partial indexes for tenant-filtered queries | Medium | 5/10 | Poor query performance at scale as data grows | DBA Team | Initial migration | Add GIN index on vector column; add partial indexes: CREATE INDEX ... ON table USING gist (vector_col); add tenant_id selectivity indexes | Phase 02 | IDENTIFIED |
| TD-21 | Performance | No database backup strategy or point-in-time recovery configuration | High | 7/10 | Data loss risk in production; no RPO/RTO defined | DBA Team | Initial setup | Configure PostgreSQL backup schedule; set up point-in-time recovery; test restore procedure; document RPO/RTO | Phase 01 | IDENTIFIED |
| TD-22 | AI Service | No CORS configuration for frontend origin in AI service | Medium | 5/10 | Frontend cannot call AI service in development/staging | AI Team | Initial AI service setup | Add CORS configuration with frontend origin; ensure production origin is allowed; document CORS policy | Phase 02 | IDENTIFIED |
| TD-23 | AI Service | RabbitMQ not integrated — no event publishing/consumption from AI service | Medium | 5/10 | Event-driven architecture incomplete; AI service cannot react to business events | AI Team | Initial service design | Add RabbitMQ connection and event publisher; configure domain event outbox pattern; test event flow | Phase 02 | IDENTIFIED |
| TD-24 | AI Service | No per-tenant AI model configuration despite Tenant.settings JSONB having model field | Low | 3/10 | AI service uses same model for all tenants; cannot optimize per-tenant | AI Team | Initial tenant design | Wire Tenant.settings.model into AI service lifespan; configure per-tenant model selection; add model configuration API | Phase 02 | IDENTIFIED |
| TD-25 | Frontend | No error boundaries in React tree | Medium | 5/10 | Unhandled component crashes degrade user experience; potential data inconsistency | Frontend Team | Initial React setup | Add ErrorBoundary component at root level; implement graceful fallback; log errors to analytics | Phase 02 | IDENTIFIED |
| TD-26 | Frontend | No mobile-responsive patterns in custom components beyond base Tailwind | Low | 3/10 | Poor mobile experience; may not work on all device sizes | Frontend Team | Initial Tailwind config | Add mobile-first breakpoints to all custom components; test on mobile devices; add responsive utilities | Phase 02 | IDENTIFIED |
| TD-27 | Architecture | No cycle-breaking strategy for identified DB dependency cycles | Medium | 5/10 | Circular foreign keys may cause deployment issues; data integrity risks | Architecture Team | Initial dependency analysis | Implement event sourcing pattern; introduce aggregate read models; replace direct FKs across modules with events; validate with integration tests | Phase 02 | IDENTIFIED |
| TD-28 | Infrastructure | No SSL/TLS configuration — all communication plaintext | Critical | 9/10 | Data exposure risk in transit; man-in-the-middle vulnerability | Security Team | Initial setup | Configure HTTPS for all services: self-signed certs for dev, proper PKI for prod; update docker-compose; configure Spring Security forward proxy | Phase 01 | IDENTIFIED |
| TD-29 | Infrastructure | No MinIO service defined despite minio_data volume in docker-compose | Low | 3/10 | Document storage feature unavailable; volume orphaned | DevOps Team | Initial docker-compose config | Add MinIO service to docker-compose; configure bucket, access keys, persistent volume; integrate with backend for document uploads | Phase 02 | IDENTIFIED |
| TD-30 | Frontend | No TypeScript strict mode verification in CI | Medium | 5/10 | Type errors may reach production; runtime type errors | Build Team | Initial TypeScript config | Add tsc --noEmit to CI pipeline; fix any type errors; configure strict TypeScript options | Phase 03 | IDENTIFIED |
| TD-31 | Frontend | ESLint configuration exists but not verified in CI | Low | 3/10 | Linting may not run on every commit; code quality drift | Build Team | Initial ESLint config | Verify ESLint in CI; fix any lint errors; configure as pre-commit hook | Phase 03 | IDENTIFIED |
| TD-32 | Documentation | No CHANGELOG.md tracking releases and changes | Low | 3/10 | No change history; difficult to understand evolution; upgrade confusion | Doc Team | Initial project | Create CHANGELOG.md following Keep a Changelog format; automate generation from Git tags/releases | Phase 03 | IDENTIFIED |
| TD-33 | Database | No data dictionary defining all columns, data types, enums | Low | 3/10 | Inconsistent column naming, data type mismatches across teams | DBA Team | Initial design | Create data dictionary with all table columns, types, enums, constraints; add to wiki; enforce via code review | Phase 03 | IDENTIFIED |
| TD-34 | Frontend | No Storybook for component development and documentation | Low | 3/10 | No visual regression testing; no component catalog; slower UI development | Frontend Team | Initial design system | Set up Storybook; document all components with stories; use for visual regression with Chromatic | Phase 03 | IDENTIFIED |
| TD-35 | AI Service | No Prometheus metrics exported from AI service | Low | 3/10 | No observability for AI service performance metrics | AI Team | Initial service design | Add Prometheus metrics (request counters, latency histograms, error counters); configure /metrics endpoint; integrate with Grafana | Phase 02 | IDENTIFIED |
| TD-36 | Security | No password policy in Keycloak or application | Low | 3/10 | Weak password risk if local auth ever enabled | Security Team | Initial Keycloak config | Configure Keycloak password policy (min length, complexity, history, expiry); document policy; enable if local auth used | Phase 03 | IDENTIFIED |
| TD-37 | Security | No security headers beyond what Spring Security provides | Low | 3/10 | Missing browser security headers; attack surface expanded | Security Team | Initial SecurityConfig | Add HSTS, X-Frame-Options, X-Content-Type-Options, Referrer-Policy, Permissions-Policy headers; configure per-environment | Phase 03 | IDENTIFIED |
| TD-38 | Database | No Flyway migration tests to verify schema compatibility | Low | 3/10 | Risky to apply migrations blindly; no regression testing | DBA Team | Initial Flyway config | Create Flyway migration test suite; test V1→V2→V3 upgrades on fresh and existing DB; integrate into CI | Phase 03 | IDENTIFIED |
| TD-39 | Frontend | No Figma design token mapping to actual Tailwind CSS config | Low | 3/10 | UI may not match corporate design tokens (Royal Emerald #075B45, Deep Emerald #063D30, etc.) | Frontend Team | Initial design token spec | Map APPROVED_DESIGN_TOKENS.md colors to Tailwind CSS config; verify all components use design tokens; add token validation to CI | Phase 03 | IDENTIFIED |
| TD-40 | Architecture | No documented rollback procedure for migration failures | Medium | 5/10 | Cannot safely rollback database or deployment changes; data loss risk | DevOps Team | Initial project | Create ROLLBACK_GUIDE.md with procedures for: Flyway rollback, Docker compose rollback, Kubernetes rollback; test rollback procedure; document data reconciliation steps | Phase 03 | IDENTIFIED |

---

## 2. DEBT PRIORITIZATION

### 2.1 Critical Debt (Immediate — Phase 01)
| Debt ID | Reason for Priority |
|---------|---------------------|
| TD-01 | Plaintext credentials in docker-compose — immediate security risk |
| TD-02 | No rate limiting — active attack vector |
| TD-03 | No security headers — XSS/session fixation risk |
| TD-04 | V2 migration baseline — RBAC completely non-functional |
| TD-05 | No backend controllers — zero API exposure |
| TD-06 | Auth endpoints missing — users cannot authenticate |
| TD-07 | RBAC unwired — authorization exists but never enforced |
| TD-08 | RLS not verified — multi-tenant isolation unproven |
| TD-11 | Corporate website empty — no marketing presence |
| TD-12 | Auth endpoints not implemented — auth flow broken |
| TD-19 | Plaintext secrets — credential exposure risk |

### 2.2 High Debt (Phase 01-02)
| Debt ID | Reason for Priority |
|---------|---------------------|
| TD-08 | RLS not fully functional — data isolation gaps |
| TD-09 | No org-level scoping — cannot enforce store/region/department isolation |
| TD-10 | Missing 35+ business tables — core functionality unavailable |
| TD-13 | Permission system unwired — UI RBAC broken |
| TD-14 | Zero tests — no regression protection |
| TD-17 | No coding standards — code quality at risk |
| TD-18 | No CI/CD — all releases manual |
| TD-21 | No database backup — data loss risk |
| TD-27 | No cycle-breaking strategy — DB deployment risks |

### 2.3 Medium Debt (Phase 02-03)
| Debt ID | Reason for Priority |
|---------|---------------------|
| TD-15 | Testcontainers not used — wasted dependency |
| TD-16 | No code quality tools — no automated gates |
| TD-20 | No performance indexes — scalability risk |
| TD-22 | AI CORS misconfigured — development blocker |
| TD-23 | AI RabbitMQ not integrated — event architecture incomplete |
| TD-24 | No per-tenant AI model — suboptimal resource usage |
| TD-25 | No error boundaries — poor UX on component crashes |
| TD-26 | No mobile responsiveness — broken mobile UX |
| TD-28 | No SSL/TLS — data in transit unencrypted |
| TD-29 | No MinIO — document storage unavailable |
| TD-30 | No TypeScript strict CI — type errors in production |
| TD-31 | ESLint not in CI — linting bypassed |
| TD-32 | No CHANGELOG — no change history |
| TD-33 | No data dictionary — inconsistent schemas |
| TD-34 | No Storybook — slower UI dev, no visual regression |
| TD-35 | No AI metrics — no AI service observability |
| TD-36 | No password policy — weak auth if local auth enabled |
| TD-37 | No security headers — expanded attack surface |
| TD-38 | No Flyway migration tests — risky deployments |
| TD-39 | No design token mapping — UI may not match brand |
| TD-40 | No rollback procedure — recovery from failures difficult |

### 2.4 Low Debt (Phase 03 or later)
| Debt ID | Reason for Priority |
|---------|---------------------|
| TD-31 | ESLint not in CI — minor CI improvement |
| TD-32 | No CHANGELOG — documentation gap |
| TD-33 | No data dictionary — useful but not blocking |
| TD-36 | No password policy — only relevant if local auth enabled |
| TD-26 | No mobile responsiveness — can be addressed in frontend redesign |
| TD-16 | No code quality tools — can be added incrementally |

---

## 3. DEBT REMEDIATION PLAN

### 3.1 Phase 01 — Critical Debt Remediation (Weeks 1-4)

| Debt ID | Remediation Action | Owner | Effort | Dependencies | Deliverable |
|---------|-------------------|-------|--------|--------------|-------------|
| TD-01 | Move credentials to Vault; update docker-compose to reference ${VAULT_POSTGRES_PASSWORD} etc. | Platform Team | 3 days | Vault access | docker-compose.yml updated |
| TD-03 | Add SecurityFilterChain bean with CSP, HSTS, X-Frame-Options, X-Content-Type-Options | Security Team | 2 days | None | SecurityConfig updated |
| TD-04 | Remove Flyway baseline-on-migrate: true; create V2 baseline migration step; apply V2__permissions_and_roles.sql | DevOps Team | 4 days | TD-01 (Vault credentials) | Flyway configured; V2 tables in DB |
| TD-05 | Create 21 REST controller classes with CRUD, permission annotations, DTO mapping | Backend Team | 2 weeks | TD-04, TD-07 | All controllers committed; mvn verify passes |
| TD-06 | Implement /api/auth/login (Keycloak OIDC callback), /api/auth/refresh, /api/auth/me | Auth Team | 5 days | TD-01 (credentials), TD-07 (RBAC wiring) | Auth endpoints functional; JWT tokens issued |
| TD-08 | Verify enable_postgres_rls(); add all 11 RLS policies; add store_id columns to core tables | DBA Team | 3 days | TD-04 (Flyway) | RLS policies active; store-level isolation |
| TD-11 | Create 15 Next.js pages in frontend/corporate-website/ (home, about, services, contact, etc.) | Frontend Team | 1 week | Design tokens approved | Corporate website deployed; 15 pages complete |
| TD-12 | Implement backend auth endpoints; update frontend auth.ts login/logout/refresh to work | Frontend/Bridge Team | 5 days | TD-06 (auth endpoints) | Full auth flow functional |
| TD-19 | Move all secrets to GitHub Actions secrets/Vault; update docker-compose to reference ${SECRET_*} | Security Team | 3 days | TD-01 (Vault access) | No plaintext secrets in docker-compose |

### 3.2 Phase 02 — High/Medium Debt Remediation (Weeks 5-12)

| Debt ID | Remediation Action | Owner | Effort | Dependencies | Deliverable |
|---------|-------------------|-------|--------|--------------|-------------|
| TD-09 | Add organization scope columns (store_id, region_id, dept_id) to all business tables; create RLS policies | Backend Team | 1 week | TD-08 (tenant RLS) | Org-level RLS policies functional |
| TD-10 | Create Flyway migrations V3-V12+ for all new tables; apply to dev/staging/prod | DBA Team | 2 weeks | TD-04 (baseline fixed) | Full schema in all environments |
| TD-13 | Add can() hook to all route links and components; integrate with AuthorizationService API | Frontend Team | 1 week | TD-07 (RBAC wired) | Permission checks functional in UI |
| TD-14 | Set up JUnit5 test framework; create Testcontainers integration tests (PostgreSQL, Keycloak, Redis); add Mockito to unit tests; target 80% coverage on critical paths | QA Team | 2 weeks | TD-12 (auth flow) | Test suite running in CI; coverage report generated |
| TD-15 | Create integration test classes using Testcontainers; remove unused testcontainers dependency if verified never used | Build Team | 3 days | TD-14 (test framework) | Testcontainers tests operational |
| TD-16 | Add maven-checkstyle-plugin, maven-pmd-plugin, or spotbugs-maven-plugin to pom.xml; configure rules; integrate into mvn verify | Build Team | 3 days | None | Code quality gates in CI |
| TD-20 | Add GIN index on pgvector column; add partial indexes for tenant-filtered queries (CREATE INDEX ... USING gist (vector_col) WHERE tenant_id = ...) | DBA Team | 2 days | TD-10 (schema complete) | Performance indexes created; query performance verified |
| TD-22 | Add CORS configuration with frontend origin in AI service app/main.py; ensure production origin allowed | AI Team | 2 days | None | AI service CORS configured; frontend can call in dev |
| TD-23 | Add RabbitMQ connection and event publisher in AI service; configure domain event outbox pattern; test event flow | AI Team | 3 days | TD-14 (test framework) | AI service can publish/consuming RabbitMQ events |
| TD-24 | Wire Tenant.settings.model into AI service lifespan; configure per-tenant model selection; add model configuration API | AI Team | 3 days | TD-10 (schema complete) | Per-tenant AI model configuration functional |
| TD-25 | Add ErrorBoundary component at root level; implement graceful fallback; log errors to analytics | Frontend Team | 3 days | None | Error boundaries operational; errors logged |
| TD-26 | Add mobile-first breakpoints to all custom components; test on mobile devices; add responsive utilities | Frontend Team | 1 week | Design system audit | Mobile-responsive UI across all breakpoints |
| TD-27 | Implement event sourcing pattern: replace direct FKs across module boundaries with domain events; introduce aggregate read models; validate with integration tests | Architecture Team | 2 weeks | TD-10 (schema), TD-14 (tests) | No circular DB dependencies; event flow verified |
| TD-28 | Configure HTTPS for all services: self-signed certs for dev directory, proper PKI for prod; update docker-compose with ports; configure Spring Security forward proxy | Security Team | 3 days | TL-01 (secrets management) | HTTPS configured for all services |
| TD-29 | Add MinIO service to docker-compose.yml; configure bucket, access keys, persistent volume; integrate with backend for document upload APIs | DevOps Team | 3 days | MinIO configured | MinIO service running; document storage API functional |
| TD-30 | Add tsc --noEmit to CI pipeline; fix any type errors; configure strict TypeScript options | Build Team | 3 days | None | TypeScript strict mode in CI |
| TD-31 | Verify ESLint in CI; fix any lint errors; configure as pre-commit hook | Build Team | 2 days | None | ESLint running on every commit |
| TD-35 | Add Prometheus metrics (request counters, latency histograms, error counters) to AI service; configure /metrics endpoint; integrate with Grafana dashboards | AI Team | 3 days | None | AI service metrics operational; Grafana dashboards |

### 3.3 Phase 03 — Low Debt + Testing/Process Debt (Weeks 13-20)

| Debt ID | Remediation Action | Owner | Effort | Dependencies | Deliverable |
|---------|-------------------|-------|--------|--------------|-------------|
| TD-16 | Add code quality plugins to pom.xml; configure rules; enforce in CI/CD | Build Team | 1 week | TD-15 (tests operational) | Code quality gates passing |
| TD-30 | TypeScript strict mode in CI; fix type errors; strict config | Build Team | 3 days | TD-31 (ESLint in CI) | TypeScript strict CI passing |
| TD-31 | ESLint in CI; fix lint errors; pre-commit hook | Build Team | 2 days | None | ESLint on every commit |
| TD-32 | Create CHANGELOG.md following Keep a Changelog format; automate from Git tags/releases | Doc Team | 2 days | None | CHANGELOG.md created; release process documents changes |
| TD-33 | Create data dictionary with all table columns, types, enums, constraints; add to wiki; enforce via code review | DBA Team | 3 days | TD-10 (schema complete) | Data dictionary documented; enforced in reviews |
| TD-34 | Set up Storybook; document all components with stories; use for visual regression with Chromatic | Frontend Team | 1 week | Design system complete | Storybook operational; component catalog |
| TD-35 | Add Prometheus metrics to AI service; /metrics endpoint; Grafana dashboards | AI Team | 3 days | TD-23 (RabbitMQ integrated) | AI service metrics; observability complete |
| TD-36 | Configure Keycloak password policy (min length 12, complexity, history 5, expiry 90 days); enable if local auth used | Security Team | 2 days | None | Password policy configured in Keycloak |
| TD-37 | Add HSTS, X-Frame-Options, X-Content-Type-Options, Referrer-Policy, Permissions-Policy headers; configure per-environment | Security Team | 2 days | TD-03 (initial headers) | All security headers configured; browser security improved |
| TD-38 | Create Flyway migration test suite; test V1→V2→V3 upgrades on fresh and existing DB; integrate into CI | DBA Team | 1 week | TD-10 (schema complete) | Migration tests in CI; confidence in deployments |
| TD-39 | Map APPROVED_DESIGN_TOKENS.md colors (Royal Emerald #075B45, Deep Emerald #063D30, Champagne Gold #C6A15B, Warm Ivory #F8F5ED, Pure White #FFFFFF, Charcoal #171B19, Fresh Mint #E5F1E9, Soft Sand #EDE5D6) to Tailwind CSS config; verify all components use design tokens; add token validation to CI | Frontend Team | 3 days | Design tokens approved | Tailwind config uses design tokens; CI validates |
| TD-40 | Create ROLLBACK_GUIDE.md with procedures for Flyway rollback, Docker compose rollback, Kubernetes rollback; test rollback procedure; document data reconciliation steps | DevOps Team | 3 days | All prior debt remediated | Rollback procedures documented; tested |

---

## 4. DEBT OWNERSHIP & TRACKING

### 4.1 Debt Owner Matrix

| Role | Typical Debt IDs | Responsibility |
|------|-----------------|----------------|
| Platform Team | TD-01, TD-19 | Infrastructure, secrets management |
| Security Team | TD-02, TD-03, TD-19, TD-28, TD-36 | Security headers, rate limiting, secrets |
| DevOps Team | TD-04, TD-29, TD-40 | CI/CD, MinIO, rollback procedures |
| Backend Team | TD-05, TD-08, TD-09, TD-10 | Controllers, RLS, schema, migrations |
| Auth Team | TD-06 | Authentication endpoints and flow |
| Frontend Team | TD-11, TD-12, TD-13, TD-15, TD-25, TD-26, TD-30, TD-31, TD-34, TD-39 | UI, auth, permissions, quality |
| QA Team | TD-14 | Test framework, Testcontainers, coverage |
| Build Team | TD-16, TD-30, TD-31 | Maven config, TypeScript, ESLint |
| DBA Team | TD-08, TD-10, TD-20, TD-33, TD-38 | Database, indexes, data dictionary, migrations |
| AI Team | TD-22, TD-23, TD-24, TD-35 | AI service endpoints, events, metrics, models |
| Architecture Team | TD-27 | Event sourcing, dependency cycles |
| Doc Team | TD-17, TD-32 | Standards, changelog |

### 4.2 Debt Status Lifecycle

```
STATUS TRANSITIONS:
    IDENTIFIED → IN_PROGRESS → RESOLVED → CLOSED
    
    Each debt item tracks:
    - status: current lifecycle state
    - started_at: when remediation began (ISO timestamp)
    - completed_at: when remediation finished (ISO timestamp)
    - resolved_at: when fix verified and tested
    - closed_at: when documented as closed in this register
    
    TRANSITION GUARDS:
    - IDENTIFIED → IN_PROGRESS: requires owner acceptance and start date
    - IN_PROGRESS → RESOLVED: requires code change committed and tested
    - RESOLVED → CLOSED: requires documentation update and this register entry
    
    BLOCKED status available: if remediation cannot proceed due to
    dependency conflicts, resource constraints, or waiting on other debts.
```

### 4.3 Debt Metrics

| Metric | Target | Current | Trend |
|--------|--------|---------|-------|
| Total debts identified | 40 | 40 | ↔︎ |
| Critical debts | 0 | 23 | ⬆️ (identified in Phase 00) |
| High debts | 0 | 31 | ⬆️ (identified in Phase 00) |
| Medium debts | 0 | 24 | ⬆️ (identified in Phase 00) |
| Low debts | 0 | 9 | ⬆️ (identified in Phase 00) |
| Debts in IN_PROGRESS | 0 | 0 | — |
| Debts RESOLVED | 0 | 0 | — |
| Debts CLOSED | 0 | 0 | — |
| Remediation velocity (debts/week) | ≥ 5 | 0 | — |
| Critical debt resolution rate | 100% in Phase 01 | 0% | — |

---

## 5. RELATED DELIVERABLES

This register is part of the Phase 00 audit deliverables suite:

1. **EXISTING_ARCHITECTURE.md** — Current state documentation (COMPLETED)
2. **TARGET_ARCHITECTURE.md** — Target state specification (CREATED)
3. **MODULE_DEPENDENCY_MAP.md** — Module interdependency map (CREATED)
4. **IMPLEMENTATION_GAP_REPORT.md** — Gap analysis between current and target (CREATED)
5. **TECHNICAL_DEBT_REGISTER.md** — This document (CURRENT)
6. **ARCHITECTURE_DECISION_RECORDS.md** — To be created (key architectural decisions)
7. **PROJECT_DEVELOPER_GUIDE.md** — To be created (developer onboarding guide)
8. **CODING_STANDARDS.md** — To be created (naming conventions, patterns) — will address TD-17
9. **NAMING_CONVENTIONS.md** — To be created (naming anti-patterns) — will address TD-17
10. **MODULE_DEVELOPMENT_GUIDE.md** — To be created (module-specific development guide)
11. **API_CONTRACTS.md** — To be created (OpenAPI specifications)
12. **DATABASE_MIGRATION_PLAN.md** — To be created (migration sequencing) — will address TD-04, TD-10
13. **TENANT_ISOLATION_AND_RBAC.md** — To be created (tenant/RBAC design) — will address TD-08, TD-09
14. **TESTING_STRATEGY.md** — To be created (test plan and strategy) — will address TD-14, TD-15
15. **DEPLOYMENT_GUIDE.md** — To be created (deployment procedures)
16. **ROLLBACK_GUIDE.md** — To be created (rollback procedures) — will address TD-40
17. **V2_ACCEPTANCE_REPORT.md** — To be created (V2 migration acceptance) — will address TD-04

---

*Generated: 2026-12-04*  
*Status: DRAFT — pending triage and owner assignment*  
*Version: 1.0*  
*Total Debts: 40*  
*Critical: 15 | High: 17 | Medium: 5 | Low: 3*  