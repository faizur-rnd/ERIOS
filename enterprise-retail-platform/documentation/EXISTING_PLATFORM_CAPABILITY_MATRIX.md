# Existing Platform Capability Matrix

Status: DRAFT FOR OWNER REVIEW
Method: static inspection 2026-12-06. Status values: IMPLEMENTED / PARTIAL / DOCUMENTED-ONLY / MISSING. Evidence is a source path; unit-test evidence is called out separately.

## Backend (Spring Boot 3.3, Java 21)

| Capability | Status | Evidence |
|---|---|---|
| Modular monolith bootstrap | IMPLEMENTED | `RetailPlatformApplication.java` |
| CMS domain (pages, sections, brands, businesses, news, careers, enquiries, media, modules, translations, workflow, audit) | PARTIAL→IMPLEMENTED | `cms/**` (78 files); `CmsAdminController` 97 mappings; `CmsPublicController` 35 mappings |
| Authentication (Keycloak OIDC resource server) | IMPLEMENTED | `auth/AuthController`, `security/SecurityConfig`, `security/JwtAuthenticationConverter` |
| Identity resolution (external sub → local UUID) | IMPLEMENTED | `security/IdentityResolutionService`; V19–V21 |
| Dev auth fallback | IMPLEMENTED (off by default) | `auth/DevAuthService`; `application-local.yml:12-15` |
| Refresh tokens | IMPLEMENTED | `auth/RefreshTokenService`; `refresh_tokens` table |
| Rate limiting | PARTIAL | `auth/RateLimitService`, `security/RateLimitFilter`; Redis-outage tests absent |
| RBAC (scoped permissions) | IMPLEMENTED (unit) | `security/AuthorizationService`; `TenantStoreIsolationAndRbacUnitTests` passed |
| Multi-tenancy + RLS | PARTIAL/RISKY | `tenancy/**`, `config/DatabaseConfig`; default superuser datasource bypasses RLS |
| Stores + assignments | PARTIAL | `stores/**`, `StoreController`; duplicate `UserStoreAssignment` entity |
| Organization (countries, legal entities, regions, departments) | PARTIAL | `organization/**` (entities only, no controllers) |
| Catalog (product, brand, category) | PARTIAL | `catalog/**` (entities + repo; no controller) |
| Sales/orders/cart/checkout/payment | MISSING | Empty packages; no entities |
| Inventory / procurement / suppliers | MISSING | Empty packages; `suppliers` table in V5 only |
| Analytics / executive / store-ops | MISSING | Empty packages |
| AI / RAG / agents / forecasting (Java) | MISSING | Empty packages; V5 schema + V2 permissions only |
| Notifications / email | MISSING | Empty package |
| Workflows / compliance / documents / integrations | MISSING | Empty packages |
| Audit | PARTIAL | `audit` schema + `cms/AuditService`; durability policy undecided |
| Public corporate API (tenants, stores, countries) | PARTIAL | `corporate/PublicController`; legacy inquiries/careers stubs |
| Public CMS API (pages, businesses, brands, news, careers, enquiries, search, locations) | IMPLEMENTED | `CmsPublicController` |

## Frontend

| App / Capability | Status | Evidence |
|---|---|---|
| Corporate website (marketing + localized pages) | IMPLEMENTED | `corporate-website/src/app/**` |
| Corporate CMS admin (pages, businesses, brands, stores, media, modules, calendar, enquiries, audit) | IMPLEMENTED | `admin/**` |
| Corporate admin news / careers / resources | MISSING (placeholder) | `admin/{news,careers,resources}/page.tsx` `EmptyState` |
| Corporate admin translations | PARTIAL | `TranslationEditor` component |
| Corporate OIDC (PKCE) | IMPLEMENTED | `lib/corporateOidc.ts`, `lib/cmsAuth.ts` |
| Corporate session security | PARTIAL | token in `localStorage` |
| Web-app dashboard shell | PARTIAL | `web-app/src/app/(dashboard)/**` |
| Web-app dashboard/analytics/inventory/procurement/knowledge-hub | MOCK | hardcoded data in page files |
| Web-app stores/settings | IMPLEMENTED | `storesApi`, `authApi` |
| Web-app suppliers | PLACEHOLDER | "Supplier Directory Unavailable" |
| Web-app AI assistant | MOCK | `setTimeout` + canned responses (`ai-assistant/page.tsx:115-144`) |
| Web-app multi-store switch | IMPLEMENTED | `auth/auth.ts` `currentStore`, `accessibleStores` |
| Web-app route protection | CLIENT-SIDE ONLY | `(dashboard)/layout.tsx:73-93`; no middleware |
| ShopMart storefront | MISSING | `shopmart/src/app` shell only; no `package.json` |
| Shared design system | PARTIAL | `shared/design-system/**`; corporate uses a private copy |
| Shared RBAC/permissions lib | IMPLEMENTED | `shared/permissions/permissions.ts` |

## AI service (FastAPI)

| Capability | Status | Evidence |
|---|---|---|
| App scaffold + routers | IMPLEMENTED | `ai-service/app/app/main.py`, `api/v1/router.py` |
| Document ingestion (PDF/DOCX/XLSX/image/text) | PARTIAL | processors exist; per-request in-memory state |
| Embeddings | PARTIAL | OpenAI when key present, else deterministic mock |
| Retrieval / RAG | PARTIAL | in-memory store; search resets per request |
| Forecasting | MOCK | random values (`services/forecasting.py`) |
| Agents / conversations | PARTIAL | in-memory CRUD; no tools |
| Evaluation / guardrails | MISSING | empty `evaluation/` |
| Auth / tenant scoping | MISSING | caller-supplied `tenant_id`; no JWT |
| pgvector persistence | MISSING | declared, unused; dim mismatch |

## Infrastructure

| Capability | Status | Evidence |
|---|---|---|
| Docker Compose (postgres, redis, rabbitmq, keycloak, pgadmin) | IMPLEMENTED (infra only) | `infrastructure/docker/docker-compose.yml` |
| Backend/frontend/AI in compose | MISSING | not defined |
| Keycloak realm import | PARTIAL | `retail-platform-realm.json`; users have no credentials |
| Kubernetes/Helm | MISSING | `infrastructure/deployment` empty |
| Monitoring (Prometheus/Grafana/OTel) | MISSING | `infrastructure/monitoring` empty |
| Deployment scripts | MISSING | `infrastructure/scripts` empty |
| CI/CD | MISSING | no pipeline files |

## Tests

| Suite | Status | Evidence |
|---|---|---|
| Backend unit tests | PASS (executed) | 25 tests across 3 classes in `target/surefire-reports` |
| Backend integration (RLS/Keycloak) | SKIPPED | require `RLS_TEST_DISPOSABLE=1`; not run |
| E2E (Playwright) | SKIPPED | report shows 5/5 skipped, 0 executed |
| Integration / performance / security | MISSING | empty directories |
| AI service tests | MISSING | no `ai-service/tests` |
| Frontend Jest | NOT EXECUTED | `web-app/src/__tests__` present |
