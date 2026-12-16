# Product Requirements Assessment

Status: DRAFT FOR OWNER REVIEW
Method: read-only static inspection of the repository on 2026-12-06; every claim is tied to source evidence. This document does not assert production acceptance.

## 1. Purpose

Assess the supplied "Enterprise Retail Intelligence Platform" against the requested product vision (corporate website + commerce + multi-store + admin + RBAC + native IAM + AI), and record what is implemented, partial, documented-only, or missing. The supplied Phase 00 reports are the authoritative evidence base and are referenced, not duplicated.

## 2. Headline finding

The implemented product is a **corporate CMS + public corporate site + Keycloak/RBAC/RLS foundation**. The requested **transactional commerce core** (catalog storefront, cart, checkout, orders, payments, fulfillment) and the **native identity provider** are **not implemented**. AI capabilities exist only as a FastAPI scaffold with in-memory state. Phase 00 self-assesses overall status as NOT APPROVED with ~5% completion (`documentation/PHASE_00_FINAL_IMPLEMENTATION_REPORT.md:5`).

## 3. Requirement domains

| Domain | Required capability | Status | Evidence |
|---|---|---|---|
| Corporate website | Public marketing + CMS-driven pages | IMPLEMENTED | `frontend/corporate-website/src/app/**`; `CmsPublicController` |
| Corporate CMS admin | Pages, sections, brands, businesses, stores, media, news, careers, enquiries | PARTIAL | `CmsAdminController` (97 mappings); admin `news`/`careers`/`resources` pages are `EmptyState` placeholders |
| E-commerce storefront | Catalog, product detail, search, cart, checkout | MISSING | `frontend/shopmart` = 3 files, no `package.json`; no order/cart/checkout Java |
| Customer accounts | Register, orders, wishlist, reviews | MISSING | No `/api/auth/register`; no commerce entities |
| Multi-store | Store CRUD, assignments, store locator | PARTIAL | `StoreController`, `StoreService`, `corporate/PublicController`; isolation unverified (Phase 00) |
| RBAC | Roles, permissions, scoped checks | IMPLEMENTED (unit) | `security/AuthorizationService.java`; 25 unit tests passed |
| Tenant/RLS isolation | RLS policies + runtime role | PARTIAL/RISKY | `V1..V29`; default datasource `postgres` bypasses RLS; Phase 00 RLS report NOT APPROVED |
| Keycloak OIDC | Auth code + PKCE, `/api/auth/me` | IMPLEMENTED | `auth/KeycloakService`, `security/SecurityConfig`, `corporateOidc.ts` |
| Native IAM | Own IdP (tokens, MFA, sessions, recovery) | MISSING | No native provider; `DevAuthService` is a dev fallback only |
| Password lifecycle | Register / forgot / reset / verify | MISSING | `KeycloakService` reset helper exists but no controller endpoint |
| AI assistant / copilot | Grounded business Q&A | MOCK | `ai-service` in-memory; web-app assistant `setTimeout` simulation |
| AI forecasting | Demand forecasting | MOCK | `ai-service/app/app/services/forecasting.py` random values |
| Semantic search | pgvector search | DOCUMENTED-ONLY | Schema `V5`; no Java/Python pgvector code; dim mismatch 1536 vs 3072 |
| Analytics dashboard | Real metrics | MOCK | `web-app/src/app/(dashboard)/dashboard/page.tsx` hardcoded |
| Inventory / procurement / suppliers | Operational modules | MISSING | Empty Java packages; web-app pages mock; suppliers stub |
| Notifications / email | Transactional email | MISSING | `notifications` package empty |
| Audit | Durable audit trail | PARTIAL | `audit_events` schema + `AuditService`; durability policy undecided |
| Deployment | K8s/Helm, monitoring, CI | MISSING | `infrastructure/deployment`, `monitoring`, `scripts` empty |
| Tests | Backend/frontend/E2E/AI/security | WEAK | 25 backend unit tests passed; all 5 E2E skipped; no integration/perf/security/AI suites |

## 4. Preserved approved decisions

- Corporate website remains public; no forced authentication for browsing.
- Approved corporate/admin design tokens retained (`documentation/security/APPROVED_DESIGN_TOKENS.md`).
- `corporate-website` Keycloak public client, PKCE S256, `/auth/callback`, `/api/auth/me` retained.
- Existing DB RBAC remains authoritative; no competing IAM RBAC.

## 5. Blockers (owner decisions still required)

- Authoritative repository/baseline (no Git metadata).
- Membership model (single `User.tenant` vs multi-tenant).
- Trusted tenant claim + issuer/audience semantics.
- Table-by-table data-scope matrix and FORCE RLS scope.
- Trusted ingress/proxy topology; Redis-outage and audit-failure policy.
- Confirmed data source for multi-store intelligence (ERP/POS/order feed).

## 6. CMS and public-site defects (added to scope by owner)

| ID | Defect | Severity | Evidence |
|---|---|---|---|
| CMS-1 | Admin `news` page is `EmptyState`; backend `/api/cms/admin/news` exists | High | `admin/news/page.tsx:16-20`; `CmsAdminController` `listNews` |
| CMS-2 | Admin `careers` page is `EmptyState`; backend `/api/cms/admin/careers` exists | High | `admin/careers/page.tsx:16-20` |
| CMS-3 | Admin `resources` page is `EmptyState`; backend `/api/cms/admin/resources` exists | High | `admin/resources/page.tsx:16-20` |
| PUB-1 | Legacy `POST /api/public/inquiries` does not persist; returns fabricated reference | High | `corporate/PublicController.java:132-151` |
| PUB-2 | Legacy `GET /api/public/careers` always returns empty page | High | `corporate/PublicController.java:157-167` |
| PUB-3 | Duplicate corporate routing (top-level + `[locale]`) | Medium | `corporate-website/src/app/page.tsx` + `[locale]/` |
| PUB-4 | Corporate session token stored in `localStorage` | Medium | `lib/cmsAuth.ts` `STORAGE_KEY` |
| PUB-5 | Corporate vendors a private copy of `shared/design-system` (drift risk) | Medium | `corporate-website/src/app/globals.css:1-7` |

## 7. Next actions

See `PRODUCT_EVOLUTION_ROADMAP.md`, `PLATFORM_ARCHITECTURE_GAP_ANALYSIS.md`, `PRODUCT_RISK_AND_DEPENDENCY_REGISTER.md`, and `IMPLEMENTATION_TASK_REGISTER.md`. Foundation remediation (P0) gates all differentiation work.
