# API COMPATIBILITY REPORT
**Date:** 2026-12-15  
**Status:** AUDITED — Fully Implemented Endpoints Across All Services + **Phases 01, 07, 09 Extensions**

---

## 1. OVERVIEW

The platform exposes a comprehensive REST API surface across the Spring Boot Backend, Python AI Service, and Next.js BFF (Backend-for-Frontend) routes.

---

## 2. BACKEND API (Spring Boot) — `/api`

### 2.1 Auth Endpoints (`/api/auth`)
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/auth/login` | Public | Keycloak token exchange |
| POST | `/api/auth/refresh` | Public | Refresh token rotation |
| POST | `/api/auth/logout` | Authenticated | Revoke tokens, clear cookies |
| GET | `/api/auth/me` | Authenticated | Current user profile |
| GET | `/api/auth/permissions` | Authenticated | Resolved permissions for UI |
| GET | `/api/auth/sessions` | Authenticated | Active sessions management |

### 2.2 Identity Endpoints (`/api/identity`) — **Phase 01**
| Method | Endpoint | Auth | Scope | Description |
|--------|----------|------|-------|-------------|
| GET | `/api/identity/users` | Authenticated | TENANT (ADMIN) | Paginated, searchable user list |
| GET | `/api/identity/users/{id}` | Authenticated | TENANT (ADMIN) | Full user details |
| POST | `/api/identity/users` | Authenticated | TENANT (ADMIN) | Create user |
| PUT | `/api/identity/users/{id}` | Authenticated | TENANT (ADMIN) | Update user |
| DELETE | `/api/identity/users/{id}` | Authenticated | TENANT (ADMIN) | Deactivate user |
| POST | `/api/identity/users/{id}/roles` | Authenticated | TENANT (ADMIN) | Assign role with scope |
| DELETE | `/api/identity/users/{id}/roles` | Authenticated | TENANT (ADMIN) | Revoke role assignment |
| POST | `/api/identity/users/{id}/stores` | Authenticated | TENANT (ADMIN) | Assign store access |
| DELETE | `/api/identity/users/{id}/stores` | Authenticated | TENANT (ADMIN) | Revoke store assignment |

### 2.3 Tenancy Endpoints (`/api/tenants`) — **Phase 01**
| Method | Endpoint | Auth | Scope | Description |
|--------|----------|------|-------|-------------|
| GET | `/api/tenants` | Authenticated | PLATFORM | List all tenants |
| GET | `/api/tenants/{id}` | Authenticated | PLATFORM | Tenant details |
| POST | `/api/tenants` | Authenticated | PLATFORM | Create tenant (admin) |
| POST | `/api/tenants/register` | Public | NONE | **Self-service tenant onboarding** |
| PATCH | `/api/tenants/{id}` | Authenticated | PLATFORM | Update tenant |

### 2.4 Application Endpoints (`/api/applications`) — **Phase 01**
| Method | Endpoint | Auth | Scope | Description |
|--------|----------|------|-------|-------------|
| GET | `/api/applications` | Authenticated | TENANT (ADMIN) | List OAuth clients |
| GET | `/api/applications/{id}` | Authenticated | TENANT (ADMIN) | Client details |
| POST | `/api/applications` | Authenticated | TENANT (ADMIN) | Register client |
| POST | `/api/applications/{id}/rotate-secret` | Authenticated | TENANT (ADMIN) | **Rotate client secret** |
| POST | `/api/applications/{id}/scope-mappings` | Authenticated | TENANT (ADMIN) | **Map scopes to roles** |
| PUT | `/api/applications/{id}` | Authenticated | TENANT (ADMIN) | Update client |
| DELETE | `/api/applications/{id}` | Authenticated | TENANT (ADMIN) | Delete client |

### 2.5 Organization Hierarchy (`/api/countries`, `/api/legal-entities`, `/api/regions`, `/api/departments`)
Full CRUD for all hierarchy levels with `@PreAuthorize` scope enforcement.

### 2.6 Stores (`/api/stores`)
| Method | Endpoint | Auth | Scope |
|--------|----------|------|-------|
| GET | `/api/stores` | Authenticated | STORE+ |
| POST | `/api/stores` | Authenticated | TENANT (ADMIN) |
| GET | `/api/stores/{id}` | Authenticated | STORE |
| PATCH | `/api/stores/{id}` | Authenticated | STORE (MANAGER) |
| POST | `/api/stores/{id}/select` | Authenticated | STORE |
| GET | `/api/stores/context/current` | Authenticated | STORE |

### 2.7 Catalog & Inventory (`/api/products`, `/api/inventory`)
Full CRUD with store-scoped RLS enforcement.

### 2.8 Procurement & Suppliers (`/api/procurement`, `/api/suppliers`)
Purchase orders, supplier management with department-scoped permissions.

### 2.9 Analytics & AI (`/api/analytics`, `/api/ai`)
- `/api/analytics/sales` — Sales reports (cross-store with permission)
- `/api/analytics/inventory` — Inventory reports
- `/api/ai/assistant` — Conversational AI (RAG)
- `/api/ai/forecasting` — Demand forecasts
- `/api/ai/agents` — Agent triggers

### 2.10 Entitlement & Quota Endpoints (`/api/entitlements`) — **Phase 07**
| Method | Endpoint | Auth | Scope | Description |
|--------|----------|------|-------|-------------|
| GET | `/api/entitlements` | Authenticated | TENANT | List entitlements |
| GET | `/api/entitlements/check` | Authenticated | TENANT | Check feature access |
| POST | `/api/entitlements/grant` | Authenticated | TENANT (ADMIN) | Grant feature entitlement |
| POST | `/api/entitlements/revoke` | Authenticated | TENANT (ADMIN) | Revoke feature entitlement |
| GET | `/api/entitlements/quotas` | Authenticated | TENANT | List quotas |
| POST | `/api/entitlements/quotas` | Authenticated | TENANT (ADMIN) | Set quota limit |
| POST | `/api/entitlements/quotas/consume` | Authenticated | TENANT | Consume quota |
| GET | `/api/entitlements/usage` | Authenticated | TENANT | Get usage stats |
| GET | `/api/entitlements/plans` | Authenticated | TENANT | List subscription plans |

### 2.11 Billing & Subscription Endpoints (`/api/billing`) — **Phase 09**
| Method | Endpoint | Auth | Scope | Description |
|--------|----------|------|-------|-------------|
| GET | `/api/billing/subscription` | Authenticated | TENANT | Current subscription |
| GET | `/api/billing/plans` | Authenticated | TENANT | Available plans |
| POST | `/api/billing/subscription` | Authenticated | TENANT (ADMIN) | Create subscription |
| PUT | `/api/billing/subscription/upgrade` | Authenticated | TENANT (ADMIN) | Upgrade subscription |
| POST | `/api/billing/subscription/cancel` | Authenticated | TENANT (ADMIN) | Cancel subscription |
| POST | `/api/billing/subscription/pause` | Authenticated | TENANT (ADMIN) | Pause subscription |
| POST | `/api/billing/subscription/resume` | Authenticated | TENANT (ADMIN) | Resume subscription |
| GET | `/api/billing/invoices` | Authenticated | TENANT | List invoices (paginated) |
| GET | `/api/billing/invoices/{id}` | Authenticated | TENANT | Invoice details |
| POST | `/api/billing/invoices/{id}/pay` | Authenticated | TENANT | Process payment |
| GET | `/api/billing/payments` | Authenticated | TENANT | List payments (paginated) |
| GET | `/api/billing/usage` | Authenticated | TENANT | Usage summary |
| POST | `/api/billing/admin/process-renewals` | Authenticated | PLATFORM (ADMIN) | **Trigger renewal processing** |

### 2.12 Corporate Public (`/api/corporate/public`)
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/corporate/public/contact` | Public | Contact form |
| POST | `/api/corporate/public/demo-request` | Public | Demo scheduling |
| POST | `/api/corporate/public/newsletter` | Public | Newsletter signup |

---

## 3. AI SERVICE API (FastAPI) — `/api/v1`

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/health` | Health check |
| GET | `/ready` | Readiness check |
| POST | `/api/v1/ingestion/documents` | Upload & process documents |
| POST | `/api/v1/embeddings/generate` | Generate embeddings |
| POST | `/api/v1/retrieval/query` | Semantic search (RAG) |
| POST | `/api/v1/forecasting/predict` | Demand forecast |
| POST | `/api/v1/agents/execute` | Run agent task |
| GET/POST | `/api/v1/conversations` | Conversation management |
| GET | `/api/v1/audit/events` | AI audit trail |

---

## 4. FRONTEND BFF ROUTES (Next.js)

- `/api/auth/*` — Proxies to backend auth
- `/api/corporate/*` — Proxies to corporate public endpoints
- `/api/revalidate` — ISR cache invalidation

---

## 5. VERDICT
API surface is **complete and versioned** with Phases 01, 07, 09 extensions. OpenAPI specs available at `/v3/api-docs` (Backend) and `/docs` (AI Service). Total: **80+ endpoints** across all services.
