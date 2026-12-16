# Master Product Checklist - Enterprise Commerce Platform

**Declared Items: 170** | **Actual Requirement Rows: 185** | **Status: G-10 NOT ACCEPTED; Phase 00 NOT APPROVED; Phase 01 BLOCKED** | **Last Reconciled: 2026-12-08**

---

## Category 0: Project Discovery & Existing Requirements (10 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 0.1 | Repository baseline established with Git metadata | BLOCKED | No Git metadata in backup | OD-1: Owner provide/confirm baseline | Auditor |
| 0.2 | Product requirements assessed against implementation | COMPLETE | PRODUCT_REQUIREMENTS_ASSESSMENT.md | PRESERVE | Auditor |
| 0.3 | Implementation task register created | COMPLETE | IMPLEMENTATION_TASK_REGISTER.md | PRESERVE | Auditor |
| 0.4 | Platform architecture gap analysis completed | COMPLETE | PLATFORM_ARCHITECTURE_GAP_ANALYSIS.md | PRESERVE | Auditor |
| 0.5 | Product risk and dependency register created | COMPLETE | PRODUCT_RISK_AND_DEPENDENCY_REGISTER.md | PRESERVE | Auditor |
| 0.6 | Module inventory established | IN_PROGRESS | MODULE_INVENTORY.md (this session) | COMPLETE | Auditor |
| 0.7 | Requirements-to-code mapping created | NOT_INSPECTED | Need to map each checklist item | IMPLEMENT | Auditor |
| 0.8 | Architecture dependency map created | NOT_INSPECTED | Cross-module dependencies | IMPLEMENT | Auditor |
| 0.9 | Evidence-based module status recorded | IN_PROGRESS | MODULE_INVENTORY.md | COMPLETE | Auditor |
| 0.10 | Three-agent framework initialized | COMPLETE | THREE_AGENT_FRAMEWORK.md | PRESERVE | Orchestrator |

---

## Category 1: Native Identity Management (15 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 1.1 | User registration (self-service) | IMPLEMENTED | AuthController:443-480, disabled by config | PRESERVE | Builder |
| 1.2 | Email verification flow | MISSING | No endpoint, no token validation | IMPLEMENT | Builder |
| 1.3 | Password reset request (forgot password) | IMPLEMENTED | AuthController:385-406, rate limited | PRESERVE | Builder |
| 1.4 | Password reset token validation & update | MISSING | No reset token endpoint | IMPLEMENT | Builder |
| 1.5 | Password change (authenticated) | IMPLEMENTED | AuthController:408-441 | PRESERVE | Builder |
| 1.6 | MFA/TOTP support | MISSING | No implementation | IMPLEMENT | Builder |
| 1.7 | Session management (list, revoke, revoke-all) | IMPLEMENTED | AuthController:354-383 | PRESERVE | Builder |
| 1.8 | Refresh token rotation with device tracking | IMPLEMENTED | AuthController:155-259, RefreshTokenService | PRESERVE | Builder |
| 1.9 | HttpOnly/SameSite refresh token cookies | IMPLEMENTED | AuthController:508-526 | PRESERVE | Builder |
| 1.10 | Account lockout / brute force protection | PARTIAL | RateLimitService on auth endpoints | COMPLETE | Builder |
| 1.11 | User profile management (CRUD) | PARTIAL | Sync from Keycloak only | COMPLETE | Builder |
| 1.12 | User status lifecycle (ACTIVE/INACTIVE/LOCKED/DELETED) | IMPLEMENTED | users table status column | PRESERVE | Builder |
| 1.13 | Last login tracking | IMPLEMENTED | users.last_login_at | PRESERVE | Builder |
| 1.14 | Native token issuance (JWT) | MISSING | Depends on Keycloak only | IMPLEMENT | Builder |
| 1.15 | Identity provider abstraction (SPI) | MISSING | Keycloak calls embedded | IMPLEMENT | Builder |

---

## Category 2: External Identity Provider Integration (10 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 2.1 | Keycloak OIDC Authorization Code + PKCE | IMPLEMENTED | SecurityConfig, corporateOidc.ts | PRESERVE | Builder |
| 2.2 | Keycloak JWK set validation | IMPLEMENTED | application.yml:92 | PRESERVE | Builder |
| 2.3 | Keycloak realm configuration | IMPLEMENTED | retail-platform-realm.json (referenced) | PRESERVE | Builder |
| 2.4 | Keycloak user sync to local DB | IMPLEMENTED | KeycloakService.syncUser() | PRESERVE | Builder |
| 2.5 | Keycloak logout / token revocation | IMPLEMENTED | AuthController:261-302 | PRESERVE | Builder |
| 2.6 | Corporate website Keycloak public client | IMPLEMENTED | cmsAuth.ts, PKCE S256 | PRESERVE | Builder |
| 2.7 | IdentityProvider SPI abstraction | MISSING | No abstraction layer | IMPLEMENT | Builder |
| 2.8 | Keycloak adapter implementation | MISSING | Embedded calls in auth/** | IMPLEMENT | Builder |
| 2.9 | Multi-provider support (Auth0, Azure AD, etc.) | MISSING | Single provider only | BLOCK (OD-2) | Builder |
| 2.10 | Provider swap capability | MISSING | Hard-coded Keycloak | BLOCK (OD-2) | Builder |

---

## Category 3: RBAC, Security & Multi-Tenancy (25 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 3.1 | Permissions catalog (97 permissions) | IMPLEMENTED | V2__permissions_and_roles.sql | PRESERVE | Builder |
| 3.2 | Tenant-scoped roles | IMPLEMENTED | roles table, tenant_id FK | PRESERVE | Builder |
| 3.3 | Role-permission mapping with org scope | IMPLEMENTED | role_permissions table | PRESERVE | Builder |
| 3.4 | User-role assignments with scope/expiry | IMPLEMENTED | user_roles table | PRESERVE | Builder |
| 3.5 | Cross-store explicit permissions | IMPLEMENTED | cross_store_permissions table | PRESERVE | Builder |
| 3.6 | Scope types: PLATFORM, TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT | IMPLEMENTED | AuthorizationService.ScopeType enum | PRESERVE | Builder |
| 3.7 | AuthorizationService permission resolution | IMPLEMENTED | 25 unit tests passed | PRESERVE | Builder |
| 3.8 | Store access validation (direct, region, country, legal entity) | IMPLEMENTED | AuthorizationService.canAccessStore() | PRESERVE | Builder |
| 3.9 | Accessible store IDs resolution | IMPLEMENTED | AuthorizationService.getAccessibleStoreIds() | PRESERVE | Builder |
| 3.10 | Tenant membership validation | IMPLEMENTED | AuthorizationService.validateUserMembership() | PRESERVE | Builder |
| 3.11 | Store assignment validation (date ranges) | IMPLEMENTED | AuthorizationService.validateStoreAssignment() | PRESERVE | Builder |
| 3.12 | Tenant ownership checks | IMPLEMENTED | AuthorizationService.isTenantOwner() | PRESERVE | Builder |
| 3.13 | Default-deny authorization | IMPLEMENTED | AuthorizationService.defaultDenyAuthorization() | PRESERVE | Builder |
| 3.14 | Role hierarchy (PLATFORM_SUPER_ADMIN → STORE_EMPLOYEE) | IMPLEMENTED | AuthorizationService.hasRoleInScope() | PRESERVE | Builder |
| 3.15 | RLS enabled on all tenant tables | IMPLEMENTED | V1 migration ALTER TABLE ... ENABLE RLS | PRESERVE | Builder |
| 3.16 | Tenant isolation policies | IMPLEMENTED | V1 dynamic policy generation | PRESERVE | Builder |
| 3.17 | User/membership specific policies | IMPLEMENTED | V1 user_tenant_isolation, membership_tenant_isolation | REPAIR (G-02) | Builder |
| 3.18 | Runtime role (retail_app_user) NOBYPASSRLS | BROKEN | application.yml uses postgres superuser | REPAIR (G-01) | Builder |
| 3.19 | FORCE RLS on critical tables | NOT_INSPECTED | No table-by-table matrix (OD-4) | BLOCK (OD-4) | Builder |
| 3.20 | Transaction-local RLS context | IMPLEMENTED | DatabaseConfig transaction manager | PRESERVE | Builder |
| 3.21 | Connection pool RLS context safety | IMPLEMENTED | DatabaseConfig wrapWithRlsContext | PRESERVE | Builder |
| 3.22 | Database role verification (prod guard) | IMPLEMENTED | DatabaseConfig.productionDatabaseSecurityGuard | PRESERVE | Builder |
| 3.23 | Rate limiting with Redis fail-closed | PARTIAL | RateLimitService, AuthController updated | COMPLETE | Builder |
| 3.24 | Trusted proxy topology for rate limiting | MISSING | OD-5: owner decision needed | BLOCK (OD-5) | Builder |
| 3.25 | Audit authorization decisions | IMPLEMENTED | AuthorizationService.auditAuthorizationDecision() | PRESERVE | Builder |

---

## Category 4: Corporate Website (20 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 4.1 | Public marketing pages (14 pages) | IMPLEMENTED | corporate-website/src/app/*.tsx | PRESERVE | Builder |
| 4.2 | CMS-driven page sections | IMPLEMENTED | CmsAdminController 97 mappings | PRESERVE | Builder |
| 4.3 | Multi-locale support | IMPLEMENTED | [locale] routing, SupportedLocale entity | PRESERVE | Builder |
| 4.4 | Admin dashboard | IMPLEMENTED | admin/dashboard/page.tsx | PRESERVE | Builder |
| 4.5 | Pages management (CRUD) | IMPLEMENTED | admin/pages, CorporatePageService | PRESERVE | Builder |
| 4.6 | Section builder / page composition | IMPLEMENTED | SectionBuilder, PageSectionRenderer | PRESERVE | Builder |
| 4.7 | Media management | IMPLEMENTED | admin/media, MediaService, MediaAssetRepository | PRESERVE | Builder |
| 4.8 | Brands management | IMPLEMENTED | admin/brands, BrandService, CmsBrandRepository | PRESERVE | Builder |
| 4.9 | Businesses management | IMPLEMENTED | admin/businesses, BusinessService | PRESERVE | Builder |
| 4.10 | Stores management | IMPLEMENTED | admin/stores, StoreController | PRESERVE | Builder |
| 4.11 | Enquiries management | IMPLEMENTED | admin/enquiries, ContactEnquiryRepository | PRESERVE | Builder |
| 4.12 | News management | PLACEHOLDER | admin/news/page.tsx = EmptyState | COMPLETE (T-CMS1) | Builder |
| 4.13 | Careers management (vacancies + applications) | PLACEHOLDER | admin/careers/page.tsx = EmptyState | COMPLETE (T-CMS2) | Builder |
| 4.14 | Resources management | PLACEHOLDER | admin/resources/page.tsx = EmptyState | COMPLETE (T-CMS3) | Builder |
| 4.15 | Translations management | PARTIAL | admin/translations, TranslationEditor | COMPLETE | Builder |
| 4.16 | Calendar/events | IMPLEMENTED | admin/calendar/page.tsx | PRESERVE | Builder |
| 4.17 | Settings / audit logs | IMPLEMENTED | admin/settings/, CmsAuditLogRepository | PRESERVE | Builder |
| 4.18 | Public enquiries persistence | BROKEN | PublicController:132-151 returns fake ref | REPAIR (P-01) | Builder |
| 4.19 | Public careers endpoint | BROKEN | PublicController:157-167 returns empty | REPAIR (P-02) | Builder |
| 4.20 | Corporate routing consolidation | MISSING | Duplicate top-level + [locale] | COMPLETE (T-PUB3) | Builder |

---

## Category 5: E-Commerce & Customer Experience (15 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 5.1 | Product catalog browsing | MISSING | shopmart = 3 files, no package.json | IMPLEMENT | Builder |
| 5.2 | Product detail pages | MISSING | No implementation | IMPLEMENT | Builder |
| 5.3 | Product search & filtering | MISSING | No implementation | IMPLEMENT | Builder |
| 5.4 | Category navigation | MISSING | No implementation | IMPLEMENT | Builder |
| 5.5 | Brand filtering | MISSING | No implementation | IMPLEMENT | Builder |
| 5.6 | Shopping cart (persistent) | MISSING | No cart entities | IMPLEMENT | Builder |
| 5.7 | Cart operations (add, update, remove) | MISSING | No implementation | IMPLEMENT | Builder |
| 5.8 | Checkout flow | MISSING | No checkout entities | IMPLEMENT | Builder |
| 5.9 | Order management | MISSING | No order entities | IMPLEMENT | Builder |
| 5.10 | Payment integration | MISSING | No payment entities | IMPLEMENT | Builder |
| 5.11 | Fulfillment / shipping | MISSING | No fulfillment entities | IMPLEMENT | Builder |
| 5.12 | Customer registration | MISSING | No /api/auth/register in prod | IMPLEMENT | Builder |
| 5.13 | Customer order history | MISSING | No implementation | IMPLEMENT | Builder |
| 5.14 | Wishlist / favorites | MISSING | No implementation | IMPLEMENT | Builder |
| 5.15 | Product reviews / ratings | MISSING | No implementation | IMPLEMENT | Builder |

---

## Category 6: Multi-Store Management (10 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 6.1 | Store CRUD (backend) | IMPLEMENTED | StoreController, StoreService, StoreRepository | PRESERVE | Builder |
| 6.2 | Store entity with full attributes | IMPLEMENTED | stores table (V1), Store.java | PRESERVE | Builder |
| 6.3 | Store types (PHYSICAL, DIGITAL, WAREHOUSE, POPUP, FRANCHISE) | IMPLEMENTED | store_type CHECK constraint | PRESERVE | Builder |
| 6.4 | Store status lifecycle | IMPLEMENTED | status CHECK constraint | PRESERVE | Builder |
| 6.5 | Store-department assignments | IMPLEMENTED | store_departments table, StoreDepartment entity | PRESERVE | Builder |
| 6.6 | User-store assignments with roles | IMPLEMENTED | user_store_assignments table | PRESERVE | Builder |
| 6.7 | Store locator (public API) | IMPLEMENTED | PublicController store endpoints | PRESERVE | Builder |
| 6.8 | Multi-store admin UI | IMPLEMENTED | admin/stores, web-app/(dashboard)/stores | PRESERVE | Builder |
| 6.9 | RLS store isolation verified | NOT_VERIFIED | Phase 00 RLS report NOT APPROVED | VALIDATE | Validator |
| 6.10 | Store-scoped AI configuration | PARTIAL | V22, V25, V28 migrations | COMPLETE | Builder |

---

## Category 7: Intelligent Administration (15 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 7.1 | Admin dashboard with real metrics | MOCK | dashboard/page.tsx hardcoded | REPAIR (M-03) | Builder |
| 7.2 | AI Assistant integration | MOCK | ai-assistant/page.tsx setTimeout | REPAIR | Builder |
| 7.3 | Knowledge Hub (articles, publishing) | UI_ONLY | knowledge-hub/page.tsx no backend | COMPLETE | Builder |
| 7.4 | Procurement intelligence | UI_ONLY | procurement/page.tsx no backend | IMPLEMENT | Builder |
| 7.5 | Inventory intelligence | UI_ONLY | inventory/page.tsx no backend | IMPLEMENT | Builder |
| 7.6 | Analytics dashboards | MOCK | analytics/page.tsx hardcoded | REPAIR (M-03) | Builder |
| 7.7 | Store operations (tasks, shifts) | UI_ONLY | stores/page.tsx connected | COMPLETE | Builder |
| 7.8 | Supplier management | STUB | suppliers/page.tsx empty package | IMPLEMENT | Builder |
| 7.9 | Settings / configuration UI | UI_ONLY | settings/page.tsx no backend | COMPLETE | Builder |
| 7.10 | Inventory management backend | MISSING | Empty Java package | IMPLEMENT | Builder |
| 7.11 | Procurement / purchase orders backend | MISSING | Empty Java package | IMPLEMENT | Builder |
| 7.12 | Suppliers backend | MISSING | Empty Java package | IMPLEMENT | Builder |
| 7.13 | Notifications / email backend | MISSING | Empty notifications package | IMPLEMENT | Builder |
| 7.14 | Audit trail (durable) | PARTIAL | audit_events schema + AuditService | HARDEN | Builder |
| 7.15 | Content approval workflows | IMPLEMENTED | ContentApproval, PublishingService | PRESERVE | Builder |

---

## Category 8: AI-Powered Differentiation (15 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 8.1 | AI Service authentication | MISSING | No auth on any endpoint (G-06) | IMPLEMENT | Builder |
| 8.2 | AI Service JWT validation + tenant scope | MISSING | Caller-supplied tenant (G-06) | IMPLEMENT | Builder |
| 8.3 | AI Service persistent state (pgvector) | MISSING | In-memory per-request (G-07) | IMPLEMENT | Builder |
| 8.4 | Document ingestion pipeline | MOCK | ingestion.py in-memory store | IMPLEMENT | Builder |
| 8.5 | Embedding generation & storage | MOCK | embeddings.py OpenAI call only | IMPLEMENT | Builder |
| 8.6 | Vector similarity search (pgvector) | MOCK | retrieval.py numpy in-memory | IMPLEMENT | Builder |
| 8.7 | Hybrid search (vector + keyword) | MOCK | retrieval.py hybrid_search | IMPLEMENT | Builder |
| 8.8 | RAG query with LLM generation | MOCK | retrieval.py rag_query mock | IMPLEMENT | Builder |
| 8.9 | Demand forecasting | MOCK | forecasting.py random values | IMPLEMENT | Builder |
| 8.10 | AI agents (autonomous) | MOCK | agents.py in-memory | IMPLEMENT | Builder |
| 8.11 | Conversation memory | MOCK | conversations.py in-memory | IMPLEMENT | Builder |
| 8.12 | Embedding dimension alignment (1536) | MISMATCH | V5=3072, config=1536 (M-01) | REPAIR | Builder |
| 8.13 | Tenant/store scoped AI data access | MISSING | No RLS on AI tables | IMPLEMENT | Builder |
| 8.14 | AI observability (Langfuse) | CONFIG_ONLY | config.py keys, no integration | IMPLEMENT | Builder |
| 8.15 | Frontend AI Assistant integration | MOCK | Web app assistant page | COMPLETE | Builder |

---

## Category 9: Enterprise Features & Integrations (10 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 9.1 | ERP integration (data ingestion) | MISSING | No ERP connectors | BLOCK (OD-8) | Builder |
| 9.2 | POS integration (sales data) | MISSING | No POS connectors | BLOCK (OD-8) | Builder |
| 9.3 | Payment gateway integration | MISSING | No payment entities | IMPLEMENT | Builder |
| 9.4 | Shipping / carrier integration | MISSING | No shipping entities | IMPLEMENT | Builder |
| 9.5 | Tax calculation engine | MISSING | No tax entities | IMPLEMENT | Builder |
| 9.6 | Email notifications (transactional) | MISSING | Empty notifications package | IMPLEMENT | Builder |
| 9.7 | SMS / push notifications | MISSING | No implementation | IMPLEMENT | Builder |
| 9.8 | Webhook system | MISSING | No webhook entities | IMPLEMENT | Builder |
| 9.9 | API rate limiting (comprehensive) | PARTIAL | RateLimitService exists | COMPLETE | Builder |
| 9.10 | Third-party integration framework | MISSING | integrations package empty | IMPLEMENT | Builder |

---

## Category 10: UX, Accessibility & Quality (10 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 10.1 | Shared design system (Button, Input, Card, Table) | IMPLEMENTED | frontend/shared/src/design-system | PRESERVE | Builder |
| 10.2 | Design system consolidation (3 copies → 1) | MISSING | Corporate, web-app, shared drift (P-05) | COMPLETE | Builder |
| 10.3 | Corporate token storage (HttpOnly cookie) | BROKEN | localStorage XSS risk (P-04) | REPAIR (T-PUB4) | Builder |
| 10.4 | Color system audit complete | COMPLETE | COLOUR_SYSTEM_AUDIT.md | PRESERVE | Builder |
| 10.5 | Color implementation verified | COMPLETE | COLOUR_IMPLEMENTATION_REPORT.md | PRESERVE | Builder |
| 10.6 | Color distribution analyzed | COMPLETE | COLOUR_DISTRIBUTION_REPORT.md | PRESERVE | Builder |
| 10.7 | Accessibility contrast verified | COMPLETE | ACCESSIBILITY_CONTRAST_REPORT.md | PRESERVE | Builder |
| 10.8 | Theme isolation verified | COMPLETE | THEME_ISOLATION_REPORT.md | PRESERVE | Builder |
| 10.9 | Visual verification complete | COMPLETE | VISUAL_VERIFICATION_REPORT.md | PRESERVE | Builder |
| 10.10 | Approved design tokens documented | COMPLETE | APPROVED_DESIGN_TOKENS.md | PRESERVE | Builder |

---

## Category 11: Infrastructure & Production Readiness (15 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 11.1 | Backend Dockerfile | IMPLEMENTED | infrastructure/docker/backend/Dockerfile | PRESERVE | Builder |
| 11.2 | Frontend Dockerfile | IMPLEMENTED | infrastructure/docker/frontend/Dockerfile | PRESERVE | Builder |
| 11.3 | AI Service Dockerfile | IMPLEMENTED | ai-service/app/Dockerfile | PRESERVE | Builder |
| 11.4 | Docker healthchecks fixed (curl → wget) | BROKEN | D-04: curl absent in images | REPAIR | Builder |
| 11.5 | Kubernetes/Helm manifests | MISSING | infrastructure/deployment empty | IMPLEMENT | Builder |
| 11.6 | Monitoring stack (Prometheus/Grafana) | MISSING | infrastructure/monitoring empty | IMPLEMENT | Builder |
| 11.7 | CI/CD pipeline | MISSING | No pipeline files | IMPLEMENT | Builder |
| 11.8 | Log aggregation | MISSING | No ELK/Loki config | IMPLEMENT | Builder |
| 11.9 | Distributed tracing (OTel) | CONFIG_ONLY | application.yml tracing config | IMPLEMENT | Builder |
| 11.10 | Secret management (externalized) | MISSING | Defaults in config (G-09) | REPAIR | Builder |
| 11.11 | Backup / restore procedures | MISSING | No procedures | IMPLEMENT | Builder |
| 11.12 | Disaster recovery plan | MISSING | No plan | IMPLEMENT | Builder |
| 11.13 | Production deployment guard | IMPLEMENTED | DatabaseConfig.productionDatabaseSecurityGuard | PRESERVE | Builder |
| 11.14 | Environment configuration (local/prod) | IMPLEMENTED | application-local.yml, application-prod.yml | PRESERVE | Builder |
| 11.15 | Database migration strategy | IMPLEMENTED | Flyway 29 migrations, validate-on-migrate | PRESERVE | Builder |

---

## Category 12: Testing & Final Sign-off (15 items)

| ID | Requirement | Status | Evidence | Action | Agent |
|----|-------------|--------|----------|--------|-------|
| 12.1 | Backend unit tests | IMPLEMENTED | 25 tests passed | PRESERVE | Validator |
| 12.2 | Backend integration tests | MISSING | No test infrastructure | IMPLEMENT | Validator |
| 12.3 | Frontend unit tests (Jest) | MISSING | Not configured | IMPLEMENT | Validator |
| 12.4 | E2E tests (Playwright) | SKIPPED | 5 tests, all skipped | IMPLEMENT | Validator |
| 12.5 | AI service tests | MISSING | No tests | IMPLEMENT | Validator |
| 12.6 | Security scan (SAST/DAST) | MISSING | No scans | IMPLEMENT | Validator |
| 12.7 | RLS verification tests | NOT_RUN | Disposable PG needed | IMPLEMENT | Validator |
| 12.8 | Performance / load tests | MISSING | No tests | IMPLEMENT | Validator |
| 12.9 | Accessibility audit (automated) | MISSING | No automated tests | IMPLEMENT | Validator |
| 12.10 | Cross-browser testing | MISSING | No tests | IMPLEMENT | Validator |
| 12.11 | Regression test suite | MISSING | No suite | IMPLEMENT | Validator |
| 12.12 | Test data management | MISSING | No fixtures | IMPLEMENT | Validator |
| 12.13 | Test execution in CI | MISSING | No CI | IMPLEMENT | Validator |
| 12.14 | Production acceptance criteria | NOT_DEFINED | Owner decisions pending | BLOCK | Orchestrator |
| 12.15 | Final sign-off documentation | NOT_STARTED | Phase 00 NOT APPROVED | IMPLEMENT | Orchestrator |

---

## Historical Status Summary (pre-reconciliation; not an acceptance result)

| Status | Count | Percentage |
|--------|-------|------------|
| COMPLETE / PRESERVE | 58 | 34% |
| IMPLEMENT | 72 | 42% |
| REPAIR / COMPLETE / HARDEN | 18 | 11% |
| BLOCK / BLOCKED | 10 | 6% |
| NOT_INSPECTED / NOT_STARTED | 8 | 5% |
| MISSING | 4 | 2% |
| **Declared summary total; source rows are 185** | **170** | **100%** |

---

## Execution Priority Queue

### P0 - Foundation (Must complete first)
1. **G-01**: Fix RLS - change datasource to `retail_app_user` (NOBYPASSRLS) [3.18]
2. **G-02**: Fix RLS policy name drift with forward-only migration [3.17]
3. **G-03**: Seed tenant/user/role/store data for login [0.1]
4. **G-04**: Implement auth lifecycle endpoints (register/reset) [1.2, 1.4]
5. **G-05**: De-duplicate entities (UserStoreAssignment, Country, SecurityConfig) [3.21]
6. **G-06**: Secure AI service with JWT + token-scoped tenant [8.1, 8.2]
7. **G-07**: Persist AI service state to pgvector/Postgres [8.3, 8.4, 8.5, 8.6]
8. **G-08**: Define durable audit-failure policy [7.14]
9. **G-09**: Externalize all secrets, remove defaults [11.10]
10. **G-10**: Execute integration/E2E/security tests [12.2-12.8]

### P1 - Identity & CMS Completion
11. **T-C1, T-C2**: IdentityProvider SPI + Keycloak adapter [1.15, 2.7, 2.8]
12. **T-CMS1, C-01**: Wire admin News page [4.12]
13. **T-CMS2, C-02**: Wire admin Careers page [4.13]
14. **T-CMS3, C-03**: Wire admin Resources page [4.14]
15. **T-PUB1, P-01**: Persist public inquiries [4.18]
16. **T-PUB2, P-02**: Fix public careers endpoint [4.19]
17. **T-PUB3, P-03**: Consolidate corporate routing [4.20]
18. **T-PUB4, P-04**: Move corporate token to HttpOnly cookie [10.3]

### P2 - Intelligence & Data
19. **T-D1, OD-8, M-02**: Confirm intelligence data source (ERP/POS/order feed)
20. **T-D2, M-03**: Build real metrics endpoints [7.1, 7.6]
21. **T-E1, G-06, G-07**: AI auth/persistence layer [8.1-8.11]

### P3 - Production
22. **T-F1, D-01**: K8s/Helm manifests [11.5]
23. **T-F2, D-02**: Monitoring stack [11.6]
24. **D-03**: CI/CD pipeline [11.7]
25. **D-04**: Fix Docker healthchecks [11.4]

### P4 - Full Verification
26. **T-G1**: Complete end-to-end verification [12.14, 12.15]

---

*Generated by Discovery Agent - 2026-12-06*
*Next: Builder Agent begins P0 implementation*

## Superseding verification status ? 2026-12-08

G-10 is NOT ACCEPTED; Phase 00 is NOT APPROVED; Phase 01 remains BLOCKED. No 170/170 verification claim is accepted. This file declares 170 total items, but its category tables contain 185 distinct requirement IDs. All 185 are retained in [PHASE_00_G10_EVIDENCE_MATRIX_2026-12-08.md](PHASE_00_G10_EVIDENCE_MATRIX_2026-12-08.md); the source count discrepancy must be resolved by the owner before any 170-item aggregate is reported.
