# EXISTING ARCHITECTURE — Enterprise Retail Intelligence Platform

**Date:** 2026-12-04  
**Source:** `enterprise-retail-platform/` repository  
**Audit Phase:** Phase 00 — Pre-Foundation Engineering

---

## 1. EXECUTIVE SUMMARY

The Enterprise Retail Intelligence Platform is a **modular monolith** built with **Spring Boot 3.3 (Java 21)** on the backend and **Next.js 14 (React 18, TypeScript)** on the frontend. The platform uses **PostgreSQL 15** with **Row-Level Security (RLS)** for multi-tenant isolation, **Redis** for caching, **RabbitMQ** for messaging, and **Keycloak 24** for OIDC authentication. An **AI service** layer is provided via **Python FastAPI** with OpenAI, pgvector, and LangChain integrations.

**Overall Status:** The core platform architecture (database schema, tenancy, organization hierarchy, AI service) is well-implemented and functional. However, critical gaps exist in backend controllers, authentication endpoints, authorization enforcement, and the corporate website.

---

## 2. TECHNOLOGY STACK

| Layer | Technology | Version |
|-------|-----------|---------|
| **Frontend Framework** | Next.js | 14 (App Router) |
| **Frontend Language** | TypeScript | 5.x |
| **UI Components** | shadcn/ui, Radix UI | Latest |
| **Styling** | Tailwind CSS | 3.x |
| **State Management** | Zustand + TanStack Query | Latest |
| **Backend Framework** | Spring Boot | 3.3.0 |
| **Backend Language** | Java | 21 |
| **Database** | PostgreSQL | 15 |
| **Vector Search** | pgvector | 0.4.0 |
| **AI Service** | FastAPI | 0.110+ |
| **AI Language** | Python | 3.11+ |
| **Cache** | Redis | 7 |
| **Messaging** | RabbitMQ | 3 |
| **Identity Provider** | Keycloak | 24 (OIDC) |
| **Storage** | MinIO | S3-compatible |
| **Migration Tool** | Flyway | 10.18.1 |
| **Monitoring** | OpenTelemetry, Prometheus, Grafana | Latest |

---

## 3. PROJECT STRUCTURE

```
enterprise-retail-platform/
├── frontend/
│   ├── corporate-website/     # EMPTY — No implementation
│   ├── web-app/              # Main web application (landing page only)
│   │   ├── src/app/          # Next.js App Router pages
│   │   └── package.json
│   └── shared/               # Shared components, API client, auth, permissions
│       ├── api-client/       # Axios-based API client with interceptors
│       ├── auth/             # Zustand auth store with JWT handling
│       ├── permissions/      # Permission system with roles
│       └── design-system/    # Basic UI components (Button, Input, Card, Table)
├── backend/
│   └── retail-platform/      # Spring Boot monolith
│       ├── common/           # BaseEntity
│       ├── config/           # SecurityConfig, TenantContextFilter, DatabaseConfig
│       ├── tenancy/          # Tenant entity, repository, TenantContext
│       ├── identity/         # User entity, repository
│       ├── organization/     # Country, LegalEntity, Region*, Department* entities
│       ├── stores/           # Store entity, repository
│       └── catalog/          # Category, Brand, Product entities
├── ai-service/               # Python FastAPI service
│   └── app/
│       ├── core/             # Config, database, Redis
│       ├── services/         # Ingestion, embeddings, retrieval, forecasting, agents
│       └── api/v1/           # REST endpoints
├── infrastructure/
│   ├── docker/               # Docker Compose, Dockerfiles
│   └── scripts/              # Deployment scripts
├── tests/                    # EMPTY — No tests implemented
└── documentation/            # ADRs, API specs, deployment guides
```

**Note:** `Region` and `Department` entities exist as database tables but **not** as Java JPA entities.

---

## 4. BACKEND MODULES (Spring Boot)

### 4.1 `common`
- **File:** `BaseEntity.java` — Provided `created_at`, `updated_at`, `created_by`, `updated_by` fields
- **File:** `ApiResponse.java` — Standard API response wrapper
- **File:** `PageResponse.java` — Pagination response wrapper

### 4.2 `tenancy`
- **Entity:** `Tenant.java` — Tenant configuration with AI assistant, knowledge hub, forecasting, inventory intelligence, procurement intelligence, executive intelligence, store operations, AI agents, integrations, and audit settings
- **Repository:** `TenantRepository.java`
- **Context:** `TenantContext.java` — ThreadLocal-based tenant context for RLS
- **Filter:** `TenantContextFilter.java` — Sets tenant context from HTTP headers
- **Key Features:**
  - `code` (unique, max 50 chars)
  - `name` (max 255 chars)
  - AI assistant configuration (model, temperature, max tokens, system prompt)
  - Knowledge hub configuration (embedding model, chunk size, overlap, similarity threshold)
  - Forecasting configuration (model, horizon, frequency, confidence interval, auto-retrain)
  - Inventory intelligence configuration
  - Procurement intelligence configuration
  - Executive intelligence configuration
  - Store operations configuration
  - AI agents configuration
  - Integrations configuration (ERP, POS, WMS)
  - Audit & compliance settings
  - `settings` JSONB and `branding` JSONB
  - Enum: `Status` (ACTIVE, INACTIVE, SUSPENDED, ARCHIVED)

### 4.3 `identity`
- **Entity:** `User.java` — Keycloak-linked user with external_id, email, username, names, phone, avatar, locale, timezone, status
- **Repository:** `UserRepository.java` — Custom queries for store/region/country/legal entity assignments
- **Entity:** `Role.java` — Role definition with code, name, description, system flag
- **Entity:** `Permission.java` — Permission code, name, description, category, resource, action, system flag
- **Entity:** `RolePermission.java` — Many-to-many role-permission mapping with scope
- **Entity:** `UserRole.java` — User-role assignment with scope and expiry
- **Entity:** `UserStoreAssignment.java` — User-store assignment with role and default flag
- **Entity:** `CrossStorePermission.java` — Cross-store explicit permissions
- **Repositories:** `UserRepository`, `RoleRepository`, `PermissionRepository`, `RolePermissionRepository`, `CrossStorePermissionRepository`, `UserRoleRepository`, `UserStoreAssignmentRepository`

**Key Repository Queries:**
- `isUserAssignedToStore(userId, storeId)` — Checks direct store assignment
- `isUserAssignedToRegion(userId, regionId)` — Checks region assignment via stores
- `isUserAssignedToCountry(userId, countryId)` — Checks country assignment via stores
- `isUserAssignedToLegalEntity(userId, legalEntityId)` — Checks legal entity assignment via stores
- `getUserStoreAssignments(userId)` — Gets all stores user is assigned to
- `getUserRegionAssignments(userId)` — Gets all regions user is assigned to
- `getUserCountryAssignments(userId)` — Gets all countries user is assigned to
- `getUserLegalEntityAssignments(userId)` — Gets all legal entities user is assigned to
- `getStoresInRegion(regionId)` — Gets all active stores in a region
- `getStoresInCountry(countryId)` — Gets all active stores in a country
- `getStoresInLegalEntity(legalEntityId)` — Gets all active stores in a legal entity
- `getAllStoresInTenant(tenantId)` — Gets all active stores in a tenant

### 4.4 `organization`
- **Entity:** `Country.java` — Country configuration per tenant (ISO codes, currency, language, timezone, tax, date format)
- **Entity:** `LegalEntity.java` — Company within a country (registration, tax IDs, addresses)
- **Entity:** `Region.java` — Geographic grouping within a legal entity (manager, settings)
- **Entity:** `Department.java` — Functional grouping (parent department, manager, cost center)
- **Note:** Database tables exist but **no Java JPA entities** are generated for `Region` and `Department`

### 4.5 `stores`
- **Entity:** `Store.java` — Physical/digital retail location with geolocation, opening hours, POS/ERP config
- **Repository:** `StoreRepository.java`
- **Key Fields:**
  - `store_type` (PHYSICAL, DIGITAL, WAREHOUSE, POPUP, FRANCHISE)
  - `status` (ACTIVE, INACTIVE, OPENING, CLOSING, CLOSED, RENOVATING)
  - Latitude/longitude, timezone, currency_code
  - Opening hours JSONB, POS config JSONB, ERP config JSONB
  - Region and legal entity associations

### 4.6 `catalog`
- **Entity:** `Category.java` — Hierarchical product categorization (parentCategory support)
- **Entity:** `Brand.java` — Brand with logo and website
- **Entity:** `Product.java` — Full product with SKU, barcode, attributes, tags, images, SEO data
- **Entity:** `ProductVariant.java` — Product variants (size, color) with separate SKU
- **Repository:** `BrandRepository.java`, `CategoryRepository.java`, `ProductRepository.java`
- **Table:** `product_store_pricing` — Per-store product pricing with effective dates

---

## 5. FRONTEND MODULES (Next.js + React)

### 5.1 `shared/api-client`
- **File:** `client.ts` — Axios-based API client with JWT auth interceptor, tenant context interceptor, error handling

### 5.2 `shared/auth`
- **File:** `auth.ts` — Zustand auth store with persistent localStorage, login/logout/refresh flows
- **Interface:** `User`, `Tenant`, `AuthState`
- **Features:** Token management, tenant selection, auto-refresh

### 5.3 `shared/permissions`
- **File:** `permissions.ts` — Permission catalog with 26+ permissions across categories (tenants, users, stores, products, inventory, procurement, suppliers, analytics, AI, documents, workflows, admin)
- **Role definitions:** OWNER (all), ADMIN (20), MANAGER (15), STAFF (10), VIEWER (7)

### 5.4 `shared/design-system`
- **Components:** Button, Input, Card, Table — Basic shadcn/ui-styled Radix components

### 5.5 `web-app/src/app`
- **`page.tsx`** — Landing page with hero, feature cards, CTAs to dashboard/login
- **`layout.tsx`** — Root layout with font providers, admin theme
- **`providers.tsx`** — Application providers (theme, notifications)
- **`(dashboard)/layout.tsx`** — Authenticated dashboard with sidebar navigation, tenant context, user profile
- **`globals.css`** — Global Tailwind styles

### 5.6 `web-app/src/app/(dashboard)/`
- Multiple feature modules: dashboard, analytics, inventory, procurement, knowledge-hub, ai-assistant, suppliers, stores, settings
- Sidebar navigation with permission filtering (`filteredNavigation.map((item) => !item.permission || can(item.permission))`)
- Top bar with theme toggle, notifications, search
- Mobile menu overlay

---

## 6. DATABASE SCHEMA (PostgreSQL + Flyway)

### 6.1 Migration Status
- **Flyway:** Configured with `baseline-on-migrate: true`
- **Current Migration:** Only `V1__initial_schema.sql` has been applied
- **DDL Auto:** `validate` (production-safe)

### 6.2 Core Tables with RLS

| Table | Key Columns | Indexes | RLS |
|-------|------------|---------|-----|
| `tenants` | id, code, name, status, settings, branding | idx_tenants_code, idx_tenants_status | ✅ Tenant isolation |
| `users` | id, external_id, email, username, status | idx_users_external_id, idx_users_email, idx_users_status | ✅ Tenant membership |
| `tenant_memberships` | id, tenant_id, user_id, role, status | idx_tenant_memberships_tenant, idx_tenant_memberships_user, idx_tenant_memberships_role | ✅ Current tenant only |
| `countries` | id, tenant_id, code, name, currency_code, timezome | idx_countries_tenant, idx_countries_active | ✅ Tenant isolation |
| `legal_entities` | id, tenant_id, country_id, code, legal_name, registration_number | idx_legal_entities_tenant, idx_legal_entities_active | ✅ Tenant isolation |
| `regions` | id, tenant_id, legal_entity_id, code, name | idx_regions_tenant, idx_regions_active | ✅ Tenant isolation |
| `departments` | id, tenant_id, legal_entity_id, code, name, parent_department_id | idx_departments_tenant, idx_departments_active | ✅ Tenant isolation |
| `stores` | id, tenant_id, legal_entity_id, region_id, code, name, store_type, status | idx_stores_tenant, idx_stores_type, idx_stores_status | ✅ Tenant isolation |
| `store_departments` | id, store_id, department_id, is_active | idx_store_departments_store, idx_store_departments_department | ✅ Tenant isolation |
| `user_store_assignments` | id, tenant_id, user_id, store_id, role, is_default, is_active | idx_user_store_assignments_user, idx_user_store_assignments_store, idx_user_store_assignments_active | ✅ Tenant isolation |
| `categories` | id, tenant_id, legal_entity_id, code, name, parent_category_id | idx_categories_tenant, idx_categories_active | ✅ Tenant isolation |
| `brands` | id, tenant_id, legal_entity_id, code, name | idx_brands_tenant, idx_brands_active | ✅ Tenant isolation |
| `products` | id, tenant_id, legal_entity_id, sku, status | idx_products_tenant, idx_products_sku, idx_products_status | ✅ Tenant isolation |
| `product_variants` | id, tenant_id, product_id, sku, is_active | idx_product_variants_tenant, idx_product_variants_sku | ✅ Tenant isolation |
| `product_store_pricing` | id, tenant_id, product_id, variant_id, store_id, price, currency_code | idx_product_store_pricing_product, idx_product_store_pricing_store | ✅ Tenant isolation |

### 6.3 RLS Policies
- **Tenants:** `USING (id = current_setting('app.current_tenant_id', true)::uuid)`
- **Users:** `USING (id IN (SELECT user_id FROM tenant_memberships WHERE tenant_id = current_setting('app.current_tenant_id', true)::uuid))`
- **Tenant Memberships:** `USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid)`
- **All Other Tables:** Automated policy via DO block: `USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid)`
- **Updated_at triggers:** Applied to all tables via `update_updated_at_column()` function

### 6.4 Key Database Functions
- `set_tenant_context(tenant_id uuid)` — Sets `app.current_tenant_id` GUC
- `clear_tenant_context()` — Clears `app.current_tenant_id`
- `update_updated_at_column()` — Trigger function for `updated_at` auto-update

---

## 7. AUTHENTICATION & AUTHORIZATION

### 7.1 Authentication (Keycloak OIDC)
- **Backend:** `SecurityConfig.java` — OAuth2 resource server with JWT validation
  - `NimbusJwtDecoder` with Keycloak JWKS endpoint
  - `JwtAuthenticationConverter` maps `realm_access.roles` to `ROLE_` prefixed authorities
  - Stateless session management (`SessionCreationPolicy.STATELESS`)
  - Public endpoints: `/actuator/health`, `/v3/api-docs`, `/swagger-ui`, `/api/public/**`, `/api/auth/**`, `/api/corporate/public/**`
  - CORS with configurable origins, methods, headers; exposed `X-Tenant-ID`, `X-Request-ID`
  - Tenant context filter sets `app.current_tenant_id` from authenticated user

- **Frontend:** `auth.ts` — Zustand store with JWT, localStorage persistence, login/logout/refresh
- **Login:** Calls `/auth/login` (NOT implemented in backend — **CRITICAL GAP**)
- **Refresh:** Calls `/auth/refresh` (NOT implemented in backend — **CRITICAL GAP**)

### 7.2 Authorization (RBAC)
- **Frontend:** `permissions.ts` — 26+ permission codes organized into categories
- **Role mappings:** OWNER (all), ADMIN (20), MANAGER (15), STAFF (10), VIEWER (7)
- **Backend:** `AuthorizationService.java` — Advanced authorization service with:
  - `hasPermission(permissionCode, scopeType, scopeId)` — Checks user permissions with scope evaluation
  - `hasAnyPermission/hasAllPermissions` — Checks multiple permissions
  - `canAccessStore(storeId)` — Store-level access check with region/country/legal entity traversal
  - `getAccessibleStoreIds()` — Gets all stores user can access
  - `resolvePermissions()` — Resolves all active permissions for current user
  - `hasRoleInScope(roleCode, scopeType, scopeId)` — Role-in-scope check
  - Scope types: PLATFORM, TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT
  - Cross-store explicit permissions
  - Audit logging of authorization decisions

- **Key Gaps:**
  - No `@PreAuthorize` annotations on controllers
  - No permission entities stored in database beyond the V2 migration structure
  - No backend authorization service wired into Spring Security
  - No frontend route guards applying permission checks
  - No store-level RLS beyond tenant-level

---

## 8. AI SERVICE (FastAPI)

### 8.1 Architecture
- **Framework:** FastAPI with structlog JSON logging
- **Lifespan:** Database init, Redis init on startup; cleanup on shutdown
- **CORS:** Configurable origins from settings
- **Request ID:** Added to all responses via middleware
- **Global exception handler:** Logs unhandled exceptions with request ID

### 8.2 Endpoints (`/api/v1`)
| Path | Tags | Description |
|------|------|-------------|
| `/health` | health | Health check |
| `/ready` | health | Readiness check (db, redis) |
| `/ingestion/**` | ingestion | Document ingestion service |
| `/embeddings/**` | embeddings | Embedding generation (pgvector) |
| `/retrieval/**` | retrieval | RAG retrieval service |
| `/forecasting/**` | forecasting | Demand forecasting (Prophet, scikit-learn, xgboost, lightgbm) |
| `/agents/**` | agents | AI agents (LangGraph, conversational) |
| `/conversations/**` | conversations | Conversation management |

### 8.3 Core Services
- **Ingestion:** Document processing (PDF, DOCX, OCR, embeddings)
- **Embeddings:** Sentence-transformers, OpenAI embeddings, pgvector storage
- **Retrieval:** Hybrid search (vector + keyword), RAG pipelines
- **Forecasting:** Prophet, scikit-learn, XGBoost, LightGBM; model training, prediction, accuracy tracking
- **Agents:** LangGraph workflows, tool use, conversation memory
- **Conversations:** Session management, message history, context tracking

### 8.3 Configuration (`app/core/config.py`)
- Pydantic-settings based with environment variables
- OpenAI API key, API base URL
- PostgreSQL DSN, Redis URL
- pgvector similarity threshold
- Redis cache TTL settings
- Celery/RabbitMQ integration
- Langfuse tracing enabled

---

## 9. INFRASTRUCTURE

### 9.1 Docker Services (docker-compose.yml)
| Service | Image | Ports | Dependencies |
|---------|-------|-------|------------|
| PostgreSQL | postgres:15-alpine | 5435:5432 | — |
| Redis | redis:7-alpine | 6379:6379 | — |
| RabbitMQ | rabbitmq:3-management-alpine | 5672:5672, 15672:15672 | — |
| Keycloak | quay.io/keycloak/keycloak:24.0.2 | 8081:8080 | PostgreSQL |
| pgAdmin | dpage/pgadmin4:latest | 5050:80 | PostgreSQL |

### 9.2 Deployment
- **Docker Compose:** All infrastructure services orchestrated
- **Production:** Helm charts and Kubernetes manifests in `infrastructure/deployment/`
- **Migration:** Flyway with `baseline-on-migrate: true` for first-run setups

---

## 10. TESTING STATUS

| Test Type | Status |
|-----------|--------|
| Unit tests | ❌ Missing |
| Spring Modulith module verification | ❌ Missing |
| Module integration tests | ❌ Missing |
| API integration tests | ❌ Missing |
| RBAC tests | ❌ Missing |
| Tenant isolation tests | ❌ Missing |
| Workflow tests | ❌ Missing |
| 3D geometry calculation tests | ❌ Missing |
| BOQ reconciliation tests | ❌ Missing |
| Inventory consistency tests | ❌ Missing |
| Finance reconciliation tests | ❌ Missing |
| Offline synchronization tests | ❌ Missing |
| Performance tests | ❌ Missing |
| Security tests | ❌ Missing |
| Frontend component tests | ❌ Missing |
| Browser-based E2E tests | ❌ Missing |
| Complete business lifecycle tests | ❌ Missing |

---

## 11. CRITICAL GAPS IDENTIFIED

### 10.1 Priority 1 — Critical (Must Fix for Phase 01)
1. **No backend REST controllers** — Only configuration exists; no `@RestController` classes for any domain
2. **No authentication endpoints** — `/api/auth/login`, `/api/auth/refresh`, `/api/auth/me` not implemented
3. **No backend authorization service** — `AuthorizationService.java` exists but is not wired into Spring Security; no `@PreAuthorize` annotations
4. **No permission entities in active use** — V2 migration creates tables but no data, no repository integration
5. **No store selection API** — No way to set/get current store context with authorization validation
6. **No Region/Department Java entities** — Database tables exist but no JPA entities or repositories
7. **Corporate website completely missing** — `frontend/corporate-website/` is empty
8. **8 critical security gaps** — Cross-tenant access, store-level auth, role-based API auth not enforced

### 10.2 Priority 2 — High (Should Complete)
9. **Build frontend route guards** — Protect authenticated routes with permission checks
10. **Create store selector component** — Authorized store switching with context
11. **Implement user management API** — CRUD for users, roles, assignments
12. **Implement organization hierarchy API** — Countries, legal entities, regions, departments
13. **Add audit logging** — Authorization decisions, sensitive operations
14. **Complete frontend dashboard pages** — Basic dashboard layout with real data

### 10.3 Priority 3 — Medium (Nice to Have)
15. **Add integration configuration API** — ERP, POS, WMS connections
16. **Implement document management API** — Upload, embeddings, retrieval
17. **Add AI module permissions** — Extend permission catalog for AI features
18. **Implement document management** — PDF/DOCX/Excel ingestion with OCR

---

## 12. MIGRATION HISTORY

| Version | Description | Status |
|---------|-------------|--------|
| V1__initial_schema.sql | Core schema: tenants, users, tenant_memberships, countries, legal_entities, regions, departments, stores, store_departments, user_store_assignments, categories, brands, products, product_variants, product_store_pricing | ✅ Applied (baseline) |
| V2__permissions_and_roles.sql | Permissions catalog, roles, role_permissions, user_roles, cross_store_permissions, default seed data | ⚠️ Generated but not applied (Flyway baseline) |
| V3__audit_events_and_cross_store.sql | Audit events (pending) | ❌ Not generated |
| V4__tenant_store_ai_settings.sql | Tenant AI/settings extensions (pending) | ❌ Not generated |
| V5__ai_documents_embeddings.sql | AI document embeddings (pending) | ❌ Not generated |
| V6__store_region_country_rls.sql | Store-level RLS policies (pending) | ❌ Not generated |
| V7__corporate_cms_ecosystem.sql | Corporate CMS (pending) | ❌ Not generated |
| V8__cms_completion.sql | CMS completion (pending) | ❌ Not generated |
| V9__cms_modules_and_section_allowlist.sql | CMS module allowlist (pending) | ❌ Not generated |
| V10__cms_store_profiles.sql | CMS store profiles (pending) | ❌ Not generated |
| V11__login_schema_alignment.sql | Login schema alignment (pending) | ❌ Not generated |
| V12__refresh_token_schema_alignment.sql | Refresh token schema alignment (pending) | ❌ Not generated |

---

## 13. SUMMARY

The Enterprise Retail Intelligence Platform has a **solid core architecture** with well-designed database schema, multi-tenant isolation via PostgreSQL RLS, and an AI service layer. However, **critical gaps** in backend implementation prevent the platform from being functional:

1. **No backend API controllers** — Frontend has no working API to communicate with
2. **No authentication endpoints** — Frontend login flow calls non-existent endpoints
3. **No authorization enforcement** — RBAC defined in frontend only, not backed by backend
4. **No store-level authorization** — RLS only filters by tenant, not by store
5. **No corporate website** — Public-facing site directory is empty
6. **No automated tests** — Testing infrastructure not established

**Next Step:** Phase 01 must address Priority 1 critical gaps before any incremental feature implementation can proceed.