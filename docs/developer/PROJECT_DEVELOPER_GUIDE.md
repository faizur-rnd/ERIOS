# Project Developer Guide — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Purpose:** Onboarding and development guide for new contributors  
**Status:** DRAFT — pending review and approval  
*Generated as part of Phase 00 audit deliverables (9 developer docs required)*

---

## 1. QUICK START

### 1.1 Prerequisites
- **Java 17** JDK (openjdk or adoptium); version confirmed in pom.xml `<java.version>17</java.version>`
- **Maven 3.9+** for backend builds
- **Node.js 20+** and **npm** for frontend development
- **Docker Desktop** with docker-compose for local infrastructure
- **PostgreSQL 15+** client tools (included via docker-compose)
- **Keycloak 24** accessed via docker-compose (development mode)

### 1.2 Repository Structure
```
D:\AZR\Products\POC\EcomV2\           (root working directory)
├─ enterprise-retail-platform/          (original repo name)
│  ├─ backend/                          (backend module)
│  │   └─ retail-platform/              (Maven module)
│  │      ├─ pom.xml                     (Maven config, 35+ deps)
│  │      └─ src/main/java/            (136 Java source files)
│  │         └─ com/retail/platform/   (package root)
│  │            ├─ common/               (shared utilities, constants)
│  │            ├─ tenancy/              (Tenant, TenantContext, RLS functions)
│  │            ├─ identity/             (User, UserRepository, auth)
│  │            ├─ organization/         (LegalEntity, Country, Region)
│  │            ├─ stores/              (Store, StoreRepository)
│  │            └─ ... (other modules)
│  │      └─ src/main/resources/        (SQL migrations, config)
│  │         └─ db/ migration/           (V1__initial_schema.sql, V2__permissions_and_roles.sql)
│  │         └─ application.yml          (Spring Boot config)
│  │         └─ init-sql/                (Keycloak init scripts)
│  ├─ frontend/                         (frontend module)
│  │   └─ web-app/                       (Next.js 14 App Router)
│  │      ├─ package.json               (55+ deps, TanStack Query, Tailwind, shadcn-ui)
│  │      └─ src/app/                   (App Router pages and layouts)
│  │         ├─ page.tsx                 (Landing page)
│  │         ├─ layout.tsx               (Root layout, fonts, Providers)
│  │         ├─ (dashboard)/layout.tsx   (Authenticated dashboard sidebar)
│  │         └─ ... (other routes)
│  │      └─ src/shared/                (shared UI, auth, permissions, design system)
│  │         ├─ auth/                     (Zustand auth store, localStorage persistence)
│  │         ├─ permissions/              (26+ permission codes, role mappings)
│  │         ├─ design-system/            (shadcn/ui styled components)
│  │         └─ ... (other shared modules)
│  │      └─ src/providers/              (React providers for state management)
│  ├─ ai-service/                       (FastAPI Python service)
│  │   ├─ pyproject.toml                (58 Python dependencies)
│  │   └─ app/                          (Python source)
│  │      ├─ main.py                     (FastAPI lifespan, CORS, middleware)
│  │      └─ router.py                   (API router, endpoint groups)
│  ├─ docs/architecture/               (architecture audit deliverables)
│  │   ├─ EXISTING_ARCHITECTURE.md     (28 pages, COMPLETED)
│  │   ├─ TARGET_ARCHITECTURE.md       (target state spec)
│  │   ├─ MODULE_DEPENDENCY_MAP.md     (module interdependencies)
│  │   ├─ IMPLEMENTATION_GAP_REPORT.md (87 gaps prioritized)
│  │   ├─ TECHNICAL_DEBT_REGISTER.md   (40 debt items)
│  │   ├─ ARCHITECTURE_DECISION_RECORDS.md (30 decisions)
│  │   └─ DATABASE_MIGRATION_PLAN.md   (12-step migration V1→V12)
│  ├─ docs/developer/                  (developer guides, NOT YET FULLY POPULATED)
│  │   ├─ PROJECT_DEVELOPER_GUIDE.md   (this file)
│  │   ├─ CODING_STANDARDS.md          (naming conventions, patterns)
│  │   ├─ NAMING_CONVENTIONS.md       (anti-patterns to avoid)
│  │   ├─ MODULE_DEVELOPMENT_GUIDE.md (module-specific dev guide)
│  │   ├─ API_CONTRACTS.md            (OpenAPI specifications)
│  │   ├─ DATABASE_MIGRATION_PLAN.md  (already in architecture section)
│  │   ├─ TENANT_ISOLATION_AND_RBAC.md (tenant/RBAC design)
│  │   ├─ TESTING_STRATEGY.md         (test plan and strategy)
│  │   ├─ DEPLOYMENT_GUIDE.md         (deployment procedures)
│  │   ├─ ROLLBACK_GUIDE.md           (rollback procedures)
│  │   └─ V2_ACCEPTANCE_REPORT.md     (V2 migration acceptance)
│  └─ corporate-website/               (empty — 15 pages required, 0 implemented)
```

### 1.3 Development Environment Setup

#### 1.3.1 Backend (Spring Boot 3.3 + Maven)
```bash
# 1. Clone/ensure repository is at D:\AZR\Products\POC\EcomV2
# 2. Start infrastructure (PostgreSQL, Redis, RabbitMQ, Keycloak, pgAdmin)
docker-compose -f enterprise-retail-platform/backend/retail-platform/infrastructure/docker/docker-compose.yml up -d

# 3. Wait for services to be healthy
# - PostgreSQL: http://localhost:5435 (port 5432 mapped to 5435)
# - Redis: redis-cli ping at localhost:6379
# - RabbitMQ: http://localhost:15672 (guest/guest)
# - Keycloak: http://localhost:8081 (admin/admin)

# 4. Apply database migrations (Flyway baseline + V2)
cd enterprise-retail-platform/backend/retail-platform
mvn flyway:baseline    # Sets V1 as baseline if not already
mvn flyway:migrate     # Applies V2 and beyond (currently only V2)

# 5. Build and run backend
mvn spring-boot:run -Dspring.profiles.active=local

# 6. Verify backend is running
# Health: http://localhost:8080/actuator/health
# API base: http://localhost:8080/api/v1/
```

#### 1.3.2 Frontend (Next.js 14 + React 18 + TypeScript)
```bash
# 1. Install npm dependencies
cd frontend/web-app
npm install

# 2. Start development server
npm run dev

# 3. Verify frontend is running
# Local: http://localhost:3000
# Landing page at / (hero "Retail Intelligence Platform", 3 feature cards)
# Auth routes: /login, /dashboard (protected)

# 4. Type check
npx tsc --noEmit    # Verify no TypeScript errors

# 5. Lint
npm run lint          # Run ESLint
```

#### 1.3.3 AI Service (FastAPI Python)
```bash
# 1. Navigate to AI service directory
cd ai-service

# 2. Install Python dependencies (recommended: virtualenv or conda)
python -m venv .venv
source .venv/bin/activate     # Windows: .venv\Scripts\activate
pip install -r pyproject.toml  # or pip install -r requirements.txt if extracted

# 3. Start AI service
uvicorn app.main:app --reload    # Runs on http://localhost:8000

# 4. Verify AI service health
# Health: http://localhost:8000/health
# Ready:  http://localhost:8000/ready

# 5. API exploration
# Browse: http://localhost:8000/docs  (auto-generated OpenAPI/Swagger UI)
# Or: http://localhost:8000/redoc (alternative docs)
```

#### 1.3.3 Corporate Website (empty — to be implemented)
- Directory: `enterprise-retail-platform/frontend/corporate-website/`
- Status: 15 pages required, 0 implemented (per CORPORATE_WEBSITE_STATUS.md)
- Action: Create Next.js pages per design token specifications (APPROVED_DESIGN_TOKENS.md)

---

## 2. CODE CONVENTIONS & ANTI-PATTERNS

### 2.1 Naming Conventions (Avoid These Anti-Patterns)

**❌ FORBIDDEN class/variable names** (from NAMING_CONVENTIONS.md anti-pattern list):
- `Common.java`, `Helper.java`, `Manager.java`, `Data.java`
- `Utils2.java`, `NewService.java`, `TestFinal.java`, `ABC.java`
- Any class named generically without domain-specific purpose

**✅ RECOMMENDED naming pattern:**
- Domain-driven: `QuotationService.java`, `InvoiceController.java`, `DesignRevisionRepository.java`
- Package-by-feature: `com.retail.platform.tenancy`, `com.retail.platform.identity`, etc.
- Interface suffix: `QuotationService`, `QuotationServiceInterface` (if using pattern)
- Utility classes: `QuotationUtils.java` (if truly generic, avoid `Common`/`Helper`)

**❌ FORBIDDEN file paths:**
- `src/main/java/com/retail/platform/Common.java`
- `src/main/java/com/retail/platform/helper/Helper.java`
- `src/main/java/com/retail/platform/utils/Data.java`

**✅ RECOMMENDED file paths:**
- `src/main/java/com/retail/platform/security/AuthorizationService.java`
- `src/main/java/com/retail/platform/tenancy/TenantContext.java`
- `src/main/java/com/retail/platform/identity/UserRepository.java`

**❌ FORBIDDEN test class names:**
- `TestFinal.java`, `ABC.java`, `FinalTest.java`, `TestABC.java`

**✅ RECOMMENDED test class names:**
- `UserRepositoryIntTest.java`, `AuthorizationServiceTest.java`, `QuotationIntegrationTest.java`

**❌ FORBIDDEN variable names:**
- `x`, `data`, `tmp`, `temp`, `util`, `helper`, `manager` (as standalone class-level names without domain context)

**✅ RECOMMENDED variable names:**
- `tenantId`, `quotationTotal`, `customerCount`, `designRevisionUuid`

### 2.2 Java Code Conventions

| Convention | Rule | Example |
|------------|------|---------|
| **Class declarations** | `public class` + Lombok annotations where appropriate | `@Service @RequiredArgsConstructor public class AuthorizationService` |
| **Method length** | Maximum 40 lines per method; extract private helpers if exceeded | `hasPermission(String, ScopeType, UUID)` — 38 lines (within limit) |
| **Line length** | Maximum 120 characters; IDE auto-wrap at 100 recommended | `private boolean hasPermission(String permissionCode, ScopeType scopeType, UUID scopeId)` |
| **Imports** | Group: static imports, Spring imports, project imports, java imports; separate by blank line | See AuthorizationService.java import organization |
| **Lombok usage** | `@Service`, `@Repository`, `@Component`, `@Entity`, `@Data`, `@RequiredArgsConstructor` | All acceptable; avoid `@Getter @Setter` on entities with @Data |
| **Javadoc** | Required on public classes and methods; single-line for simple cases | `/** * Checks if user has permission within scope. */` |
| **Exception handling** | Use specific exception types; avoid empty catch blocks | `catch (EntityNotFoundException e) { ... }` not `catch (Exception e) {}` |
| **Null safety** | Prefer `@NonNull` / `@Nullable` Lombok annotations; `Objects.isNull()` checks where Lombok not used | `@NonNull private final UserRepository userRepository;` |
| **String concatenation** | Use `StringBuilder` or text blocks for multi-line; avoid `+` in loops | `String summary = String.format("User %s has %d permissions", user.getName(), count);` |
| **Collections** | Use `List` over `ArrayList`, `Set` over `HashSet` when interface suffices; `Collections.unmodList` for returned collections | `return Collections.unmodifiableList(userRoles);` |

### 2.3 Frontend Code Conventions

| Convention | Rule | Example |
|------------|------|---------|
| **Component file naming** | `PascalCase` for React components; `Button.tsx`, `Input.tsx`, `Card.tsx` | `src/shared/design-system/components/Button/Button.tsx` |
| **Hook naming** | `use` prefix + descriptive verb/noun; `usePermissions()`, `useAuth()` | `const { can } = usePermissions();` |
| **Utility function naming** | `camelCase`, descriptive; `formatCurrency()`, `truncateText()` | `const formatted = formatCurrency(price);` |
| **TypeScript strict mode** | `strict: true` in tsconfig.json; no `any` unless explicitly typed; use type guards | `if (isString(value)) { /* safe */ }` |
| **ESLint** | Required; config in `eslint.config.mjs` or `.eslintrc.json`; pre-commit hook recommended | `npm run lint` must pass before commit |
| **Tailwind CSS** | `data-theme="admin"` on `<html>` (from layout.tsx); use design tokens from APPROVED_DESIGN_TOKENS.md; `className="bg-primary text-on-primary"` pattern | `bg-RoyalEmerald-500` (mapped from design tokens) |
| **Zustand store** | `partialize` with `name: "auth-storage"` for localStorage persistence; login/logout/refresh actions | See `frontend/shared/auth/auth.ts` pattern |
| **Route protection** | `can()` check on all protected route links; `useAuth()` hook for button-level permissions | `<Link can="quotations:read" href="/quotations" />` |
| **Component props** | TypeScript interfaces for all prop types; required vs optional explicit; default values for optional | `interface ButtonProps { variant?: "primary" | "secondary" | "ghost"; size?: "sm" | "md" | "lg"; }` |

### 2.4 Python (AI Service) Code Conventions

| Convention | Rule | Example |
|------------|------|---------|
| **Function length** | Maximum 30 lines per function; extract private helpers if exceeded | `def init_db(app: FastAPI) -> None:` — 12 lines (within limit) |
| **Class naming** | `CamelCase`; `FastAPILifespan`, `DatabaseManager` | `class DatabaseManager:` |
| **Type hints** | Required for all function parameters and return types; `-> Optional[Connection]` | `def get_connection() -> Optional[asyncpg.Connection]:` |
| **Async/await** | Use `async`/`await` for all async operations; no mixing sync/async in same scope without explicit `await` | `await db.execute("SELECT * FROM users")` |
| **Error handling** | Raise specific exceptions; use `try/except` with specific exception types; log errors with structlog | `raise ValueError("Invalid tenant ID")` not `except Exception:` |
| **Logging** | Use `structlog` with JSON output; include `event`, `logger_name`, `level`; no `print()` statements in production code | `structlog.info("user_authenticated", user_id=user.id, tenant_id=tenant.id)` |
| **FastAPI decorators** | `@app.get`, `@app.post`, `@app.put`, `@app.delete` with `path`, `response_model`, `tags`, `summary` | `@app.get("/health", tags=["health"], summary="Health check endpoint")` |
| **CORS configuration** | Specify `allow_origins` explicitly (not `"*"`); include `allow_credentials=True`; match frontend origin | `allow_origins=["http://localhost:3000", "https://app.gulfretail.ai"]` |
| **Dependency injection** | FastAPI `Depends()` for request-scoped dependencies; lifespan for app-level init | `def get_db(db: asyncpg.Connection = Depends(get_connection))` |

### 2.5 Git Commit Conventions

**✅ Required format:**
```
<type>: <short description>

[optional body]

Co-Authored-By: Claude Opus 4.5 <noreply@anthropic.com>
```

**✅ Allowed commit types:**
- `feat` — New feature
- `fix` — Bug fix
- `docs` — Documentation changes
- `style` — Formatting, missing semi-colons, code style (no logic change)
- `refactor` — Refactoring, no behavior change
- `test` — Adding missing tests, refactoring test production code
- `chore` — Routine maintenance, dependency updates, build script changes

**✅ Conventional commit examples:**
```
feat: add REST controller for quotation management

Implement QuotationController with CRUD endpoints,
permission annotations, and DTO mapping.

Co-Authored-By: Claude Opus 4.5 <noreply@anthropic.com>
```

```
fix: resolve cross-tenant data leak in quotation read endpoint

Fix @PreAuthorize expression to include tenant_id scope check.

Co-Authored-By: Claude Opus 4.5 <noreply@anthropic.com>
```

```
docs: update EXISTING_ARCHITECTURE.md with V2 migration section

Add migration V2__permissions_and_roles.sql application steps
and RLS policy verification checklist.

Co-Authored-By: Claude Opus 4.5 <noreply@anthropic.com>
```

**❌ Forbidden commit messages (without attribution):**
- `fix bug`
- `update readme`
- `commit changes`

### 2.6 Pull Request Description Conventions

**✅ Required format (end with attribution):**
```
## Summary

<1-3 bullet points summarizing the change>

## Changes

- <list of changes, linked to affected files>

## Test Plan

- [ ] Unit tests pass
- [ ] Integration tests pass
- [ ] Manual testing completed
- [ ] No cross-tenant access possible

## Breaking Changes

- <if applicable, describe breaking API changes>

🤖 Generated with [Claude Code](https://claude.com/claude-code)
```

### 2.7 Directory Structure Expectations

**Backend (Maven module: retail-platform):**
```
src/main/java/com/retail/platform/
├─ common/           (shared utilities, constants, BaseEntity)
├─ tenancy/          (Tenant, TenantContext, RLS functions/set_tenant_context/)
├─ identity/         (User, UserRepository, Keycloak integration, auth converters)
├─ organization/     (LegalEntity, Country, Region, Department)
├─ stores/           (Store, StoreRepository, region/country/legal entity assignments)
├─ catalog/          (Product, GlassSpec, Material, Color, Size)
├─ catalog/          (Design, DesignRevision, 3DModel, GlassConfiguration)
├─ stores/           (BOQ, CostEstimate, MaterialCalculation)
├─ sales/            (Lead, Opportunity, Quotation, Contract, SalesOrder)
├─ customers/        (Customer, CommunicationHistory)
├─ projects/         (Project, SiteSurvey)
├─ finance/          (Invoice, Payment, BankReconciliation, GeneralLedgerEntry, TaxReport)
├─ production/       (ProductionOrder, WorkCentre, MachineAllocation, WIP, QualityInspection, Defect, Rework)
├─ logistics/        (Dispatch, PackingList, QRIdentification, DeliverySchedule, Vehicle, Transporter, ProofOfDelivery)
├─ installation/     (Installation, TechnicianAssignment, InstallationChecklist, CustomerAcceptance, ProjectHandover)
├─ warranty/         (Warranty, ServiceTicket, MaintenanceSchedule, Complaint, ServiceHistory)
├─ reporting/        (Report, Dashboard, Export)
├─ workflow/         (Workflow, ApprovalChain, Approval, Rejection, Resubmission)
├─ notifications/    (Notification, Document, Version, Attachment)
└─ common/           (Exception classes, constants, enums)

src/main/resources/
├─ db/
│  └─ migration/     (V1__initial_schema.sql, V2__permissions_and_roles.sql, V3__*.sql, ...)
├─ application.yml   (Spring Boot config, profiles: local/dev/prod)
├─ init-sql/         (Keycloak realm initialization scripts)
└─ application-local.yml (local profile overrides)

src/test/java/com/retail/platform/
├─ config/           (test configuration, Testcontainers setups)
├─ identity/         (UserRepositoryTest, AuthServiceTest)
├─ tenancy/          (TenantContextTest, RLSIntegrationTest)
├─ security/         (AuthorizationServiceTest, SecurityConfigTest)
├─ sales/            (QuotationControllerTest, LeadServiceTest)
├─ production/       (ProductionOrderServiceTest, QualityServiceTest)
├─ logistics/        (DispatchServiceTest, InventoryReservationTest)
└─ workflow/         (WorkflowEngineTest, ApprovalChainTest)
```

**Frontend (Next.js 14 App Router):**
```
frontend/web-app/src/
├─ app/              (App Router pages and layouts)
│   ├─ page.tsx      (Landing page)
│   ├─ layout.tsx    (Root layout with fonts, Providers, data-theme="admin")
│   ├─ (dashboard)/  (Authenticated dashboard routes)
│   │   └─ layout.tsx (Sidebar, theme toggle, notifications, search, mobile menu)
│   ├─ auth/         (Login, Logout, Register pages)
│   ├─ quotations/   (Quotation list, create, edit pages)
│   ├─ designs/      (3D Studio, design revision browser)
│   ├─ inventory/    (Warehouse management, stock levels)
│   ├─ finance/      (Invoices, payments, dashboard)
│   ├─ production/   (Production orders, quality inspections)
│   ├─ logistics/    (Dispatch, packing lists, deliveries)
│   ├─ installation/ (Installation management, checklists)
│   ├─ warranty/     (Warranties, service tickets)
│   ├─ reporting/    (Dashboards, reports, exports)
│   └─ workflow/     (Approval chains, status transitions)
├─ shared/           (Shared code across app)
│   ├─ auth/         (Zustand auth store, localStorage, API clients)
│   ├─ permissions/  (Permission codes, role mappings, can() hook)
│   ├─ design-system/ (shadcn/ui styled components: Button, Input, Card, Table, etc.)
│   ├─ api-client/   (Axios instance with interceptors, request ID propagation)
│   └─ types/        (Shared TypeScript interfaces, enums)
├─ providers/        (React providers: ThemeProvider, AuthProvider, QueryProvider)
├─ components/       (Custom components beyond design system)
├─ styles/           (Global CSS, Tailwind overrides)
├─ types/            (Global TypeScript types, module augmentation)
└─ utils/            (Helper utilities: formatCurrency, truncateText, etc.)
```

**AI Service (FastAPI):**
```
ai-service/
├─ app/
│   ├─ main.py       (FastAPI app, lifespan, CORS, middleware, global exception handler)
│   ├─ router.py     (API router, endpoint groups, prefixes and tags)
│   ├─ models.py     (SQLAlchemy models, pgvector entities)
│   ├─ schemas.py    (Pydantic schemas, request/response models)
│   ├─ services/     (Business services: embedding, forecasting, agents, conversations)
│   ├─ db.py         (Database session management, asyncpg connection pool)
│   ├─ redis.py      (Redis client, cache utilities)
│   └─ rabbit.py     (RabbitMQ publisher, event outbox pattern)
├─ pyproject.toml   (58 dependencies, tool configurations)
├─ requirements.txt (pinned dependencies for production)
├─ .env             (environment variables: OPENAI_API_KEY, DATABASE_URL, etc.)
└─ tests/           (Pytest test cases, Testcontainers for integration tests)
```

---

## 3. CORE ENTITIES & WORKFLOWS

### 3.1 Key Domain Entities (Concise Reference)

| Entity | Table | PK | FK Relationships | Key Fields |
|--------|-------|-----|------------------|------------|
| **Tenant** | tenants | id (UUID) | Owns: all module records | name, status, settings (JSONB), branding (JSONB) |
| **User** | users | id (UUID) | Belongs to: Tenant via membership | external_id, email, username, first_name, last_name, phone, avatar_url, locale, timezone, status |
| **Role** | roles | id (UUID) | Assigned to: Users via user_roles | name, code, scope_type, scope_id (null = tenant-wide) |
| **Permission** | permissions | id (UUID) | Mapped to: Roles via role_permissions; Direct: User roles via user_roles | code (e.g., "quotations:read"), description, scope_type, scope_id |
| **Design** | designs | id (UUID) | Belongs to: Tenant, Project, Customer | title, description, version, status, vector_spec (pgvector), customer_id, project_id |
| **Design Revision** | design_revisions | id (UUID) | Belongs to: Design (immutable history) | design_id, version, release_notes, status, generated_at |
| **Quotation** | quotations | id (UUID) | Belongs to: Customer, Design Revision, Tenant | customer_id, design_revision_id, tenant_id, status, valid_until, total_amount |
| **Sales Order** | sales_orders | id (UUID) | Belongs to: Quotation, Contract, Customer, Tenant | quotation_id, contract_id, customer_id, tenant_id, status, order_date, expected_delivery |
| **Invoice** | invoices | id (UUID) | Belongs to: Tenant, Customer/Supplier | tenant_id, customer_id or supplier_id, type, status, total_amount, currency, due_date |
| **Production Order** | production_orders | id (UUID) | Belongs to: Tenant, Design Revision, Sales Order | tenant_id, design_revision_id, sales_order_id, customer_id, status, planned_start, planned_completion |
| **Warehouse** | warehouses | id (UUID) | Contains: Storage Locations | tenant_id, name, address, capacity, status |
| **Dispatch** | dispatches | id (UUID) | Belongs to: Production Order/Sales Order, Tenant | tenant_id, production_order_id or sales_order_id, status, planned_delivery_date |
| **Warranty** | warranties | id (UUID) | Activated on: Installation, Linked to: Customer, Installation | tenant_id, installation_id, customer_id, activation_date, duration_years, coverage_status |

### 3.2 Core Business Workflows

#### Workflow 1: Quotation Lifecycle
```
1. Design Revision created (V3 migration) → Design team parametric configuration
2. Quotation created (V3 migration) → Sales quotes customer with design spec + pricing
3. Quotation sent to customer → Frontend UI dispatches quotation-sent event
4. Customer accepts quotation → POST /api/quotations/{id}/accept
   → Creates Sales Order (V3 migration) with referenced quotation_id
   → Quotation status → ACCEPTED
5. Contract signed → POST /api/contracts/{id}/sign
   → Linked to quotation, sales order
   → Contract status → SIGNED
6. Production order created → POST /api/production-orders (from sales order or contract)
   → Material reservations → MaterialReservation tables (V4 migration)
7. Production completed → Production order status → COMPLETED
8. Dispatch planned → POST /api/dispatches
9. Delivery completed → Proof of delivery submitted
10. Invoice generated → POST /api/invoices
11. Payment processed → POST /api/payments
12. Financial closed → General ledger entries, tax reports
```

#### Workflow 2: Production Order Lifecycle
```
1. Design Revision approved → Material requirements identified
2. Production Order created → Status: PLANNED
3. Material reservations → MaterialReservation tables (V4 migration)
   - Reserve quantities for components
   - Link to production_order_id
   - Set expires_at if time-limited
4. Work centre assignment → MachineAllocation tables (V6 migration)
   - Assign machines/lines to time slots
   - Track operator assignments
5. Production start → Status → IN_PROGRESS
   - WIP tracking begins (started_at)
6. Quality inspection → QualityInspection records (V6 migration)
   - Pass/fail determination
   - Defect logging if failed
7. Production complete → Status → COMPLETED
   - actual_completion_date set
   - WIP finalized
8. Quality resolution → Defect → Rework → Or defect resolved
9. Finished product → Available for dispatch
```

#### Workflow 3: Installation & Warranty Lifecycle
```
1. Dispatch completed → Delivery scheduled
2. Delivery scheduled → Installation scheduled
3. Installation assigned → TechnicianAssignment records (V8 migration)
   - Link technician (User) to installation
   - Set assignment_date
4. Installation performed → Status → COMPLETED
   - completion_date set
   - Checklist items marked complete
5. Customer acceptance → CustomerAcceptance records (V8 migration)
   - Signed by customer
   - acceptance_date set
   - warranty_activated flag set
6. Warranty activation → Warranty records (V8 migration)
   - Activation date recorded
   - Duration (1/2/5 years or Lifetime) set
   - Linked to installation_id, customer_id
7. Service request → ServiceTicket records (V8 migration)
   - Issue type, severity logged
   - Assigned to service agent
   - Linked to warranty_id, customer_id
8. Maintenance scheduled → MaintenanceSchedule records (V8 migration)
   - Recurrence type (ONE_TIME, MONTHLY, QUARTERLY, ANNUAL)
   - Next due date calculated
9. Complaint logged → Complaint records (V8 migration)
   - Customer satisfaction score tracked
   - Resolution tracked
   - Linked to service_ticket_id, warranty_id
```

### 3.3 Event-Driven Architecture (Planned)

| Event | Aggregate | Publisher | Consumer | Topic |
|-------|-----------|-----------|----------|-------|
| `DesignRevisionCreated` | design_revisions | Design Service | Quotation Service, Reporting & Analytics | design-events |
| `QuotationSent` | quotations | Quotation Service | Reporting & Analytics, Notification Service | quotation-events |
| `QuotationAccepted` | quotations | Quotation Service | Sales Order Service, Contract Service, Inventory Service | quotation-events |
| `ProductionOrderStarted` | production_orders | MES Service | Inventory Service (material reservations) | production-events |
| `MaterialReserved` | material_reservations | Inventory Service | MES Service (consumes reservations) | inventory-events |
| `StockAdjusted` | inventory_transactions | Inventory Service | Finance Service (cost impact) | inventory-events |
| `InvoicePosted` | invoices | Finance Service | Notification Service, Reporting & Analytics | finance-events |
| `PaymentProcessed` | payments | Finance Service | Notification Service | finance-events |
| `WarrantyActivated` | warranties | Warranty Service | Notification Service, After-Sales | warranty-events |
| `ServiceTicketCreated` | service_tickets | After-Sales Service | Notification Service, Customer Frontend | aftersales-events |
| `DispatchPlanned` | dispatches | Logistics Service | Notification Service, Reporting & Analytics | logistics-events |
| `ProofOfDelivered` | proof_of_deliveries | Logistics Service | Notification Service, CRM (close-loop) | logistics-events |
| `WorkflowTransitioned` | workflows | Workflow Service | All modules (state change listeners) | workflow-events |

**Event reliability:** At-least-once via RabbitMQ confirmed delivery; idempotent consumers required; correlation IDs via `X-Request-ID` header; dead-letter queue for failed events.

---

## 4. MODULE-SPECIFIC DEVELOPMENT GUIDE

### 4.1 Module Development Workflow (All Modules)

Every new module follow this standardized workflow:

#### Step 1: Database Schema
1. Create Flyway migration `Vnn__description.sql` in `src/main/resources/db/migration/`
2. Define all tables, columns, indexes, RLS policies, triggers
3. Include `update_updated_at_column()` trigger if entity has `updated_at`
4. Add `tenant_id` column on all business tables (except core reference data)
5. Add soft-delete `status` field (ACTIVE, INACTIVE, SUSPENDED, ARCHIVED) if applicable
6. Add `created_at`, `updated_at`, `created_by`, `updated_by` audit fields

#### Step 2: Entity & Repository
1. Create Java entity class in appropriate package (`com.retail.platform.<module>`)
2. Annotate with `@Entity`, `@Table`, Lombok `@Data` / `@RequiredArgsConstructor`
3. Implement `JpaRepository` / `JpaSpecificationExecutor` extension
4. Add `@Query` methods for common navigation patterns (if needed, follow UserRepository.java pattern)
5. Add RLS policy considerations in repository queries (or rely on database-level RLS)

#### Step 3: Authorization & Permissions
1. Define permission code(s) in the module's permission category
2. Add permission entry in V2__permissions_and_roles.sql (or subsequent migration)
3. Define role mappings (which roles get which permissions at which scope level)
4. Implement `AuthorizationService.hasPermission()` logic if new permission type
5. Add `@PreAuthorize` annotations on controller methods (using `@authService.hasPermission(...)`)

#### Step 4: REST Controller
1. Create `@RestController` class in `com.retail.platform.<module>.controller`
2. Implement CRUD endpoints: `GET`, `POST`, `PUT`, `DELETE` on `/api/v1/<module-name>/`
3. Add `@Valid` + `BindingResult` for request validation
4. Add `@PreAuthorize` annotations for permission enforcement
5. Return consistent response format: `{ data, meta, links }`
6. Handle exceptions with appropriate HTTP status codes (400, 401, 403, 404, 500)

#### Step 5: Domain Events (Phase 02+)
1. Define event type and payload structure
2. Publish event via outbox pattern (insert into `domain_events` or `audit_events` table within business transaction)
3. Configure event consumer (separate process or RabbitMQ listener)
4. Ensure idempotent consumer logic (handle duplicate events gracefully)

#### Step 6: Frontend Integration (Phase 01+)
1. Add permission code to `frontend/shared/permissions/permissions.ts` role mappings
2. Add `can()` check on route links in dashboard layout
3. Create or update React page for module's CRUD operations
4. Implement Zustand auth store integration (if auth-related)
5. Update design system components to use design tokens (APPROVED_DESIGN_TOKENS.md)

#### Step 7: Testing
1. Write JUnit5 unit tests for service layer (minimum 80% coverage on critical paths)
2. Write integration tests with Testcontainers (PostgreSQL + Keycloak + Redis)
3. Write Mockito mock tests for repository dependencies
4. Execute `mvn verify` to confirm full build pipeline passes

#### Step 8: Documentation
1. Update `EXISTING_ARCHITECTURE.md` if module is new or significantly changed
2. Add module summary to `TARGET_ARCHITECTURE.md` module map
3. Update `MODULE_DEPENDENCY_MAP.md` with new module dependencies
4. Add API contract entry to `API_CONTRACTS.md` (OpenAPI 3.1 specification)
5. Document any new permission codes or scope levels

### 4.2 Module Development Checklist

| ✅ Step | Description | Done |
|--------|-------------|------|
| 1 | Flyway migration created and applied locally | |
| 2 | Entity class created with Lombok annotations | |
| 3 | Repository interface created with @Query methods | |
| 4 | Permission code defined and mapped in V2/scope | |
| 5 | AuthorizationService.hasPermission logic added (if new) | |
| 6 | REST controller created with @PreAuthorize annotations | |
| 7 | Endpoint tested via `mvn spring-boot:run` and API client | |
| 8 | Frontend can() check added to dashboard sidebar | |
| 9 | Unit tests written (JUnit5 + Mockito) | |
| 10 | Integration tests written (Testcontainers) | |
| 11 | `mvn verify` passes without errors | |
| 12 | Documentation updated (EXISTING + TARGET + DEPENDENCY MAP) | |

---

## 5. COMMON TASKS & CODE EXAMPLES

### 5.1 Creating a New Quotation

**Database (Flyway V3 migration):**
```sql
CREATE TABLE quotations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    design_revision_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    valid_until TIMESTAMP,
    total_amount DECIMAL(19,2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    CONSTRAINT fk_quotations_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT fk_quotations_design_revision FOREIGN KEY (design_revision_id) REFERENCES design_revisions(id)
);

-- RLS policy (execute after table creation)
CREATE POLICY tenant_isolation ON quotations
USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid);

-- Trigger for updated_at
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER update_quotations_updated_at
BEFORE UPDATE ON quotations
FOR EACH ROW
EXECUTE FUNCTION update_updated_at_column();
```

**Entity Java:**
```java
@Entity
@Table(name = "quotations")
@Data
@RequiredArgsConstructor
public class Quotation extends BaseEntity {
    
    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;
    
    @Column(name = "customer_id", nullable = false)
    private UUID customerId;
    
    @Column(name = "design_revision_id", nullable = false)
    private UUID designRevisionId;
    
    @Column(name = "status", nullable = false, length = 20)
    private String status; // DRAFT, SUBMITTED, APPROVED, REJECTED, EXPIRED, WON
    
    @Column(name = "valid_until")
    private Instant validUntil;
    
    @Column(name = "total_amount", precision = 19, scale = 2)
    private BigDecimal totalAmount;
    
    @Column(name = "currency", length = 3)
    private String currency; // USD, EUR, GBP
    
    @Column(name = "notes")
    private String notes;
}

// No @Table(indexes) needed — RLS + application-level indexes handle query performance
```

**Repository (custom queries):**
```java
@Repository
public interface QuotationRepository {
    
    @Query("SELECT q FROM Quotation q WHERE q.tenantId = :tenantId AND q.status = :status")
    List<Quotation> findByTenantIdAndStatus(@Param("tenantId") UUID tenantId, @Param("status") String status);
    
    @Query("SELECT q FROM Quotation q WHERE q.customerId = :customerId")
    Optional<Quotation> findByCustomerId(@Param("customerId") UUID customerId);
    
    @Query("SELECT q FROM Quotation q WHERE q.totalAmount > :minAmount")
    List<Quotation> findByMinAmount(@Param("minAmount") BigDecimal minAmount);
}
```

**Controller:**
```java
@RestController
@RequestMapping("/api/v1/quotations")
@RequiredArgsConstructor
public class QuotationController {
    
    private final QuotationService quotationService;
    private final AuthorizationService authService;
    
    @GetMapping
    public ResponseEntity<ApiResponse<List<QuotationDto>>> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID customerId) {
        
        // Permission check via Spring Security @PreAuthorize
        // Business logic via service layer
        // Consistent response format
    }
    
    @PostMapping
    public ResponseEntity<ApiResponse<QuotationDto>> create(
            @RequestBody @Valid QuotationCreateRequest request,
            BindingResult result) {
        // Validation, business logic, event publishing
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<QuotationDto>> getById(
            @PathVariable UUID id) {
        // Permission: quotations:read + tenant scoping
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<QuotationDto>> update(
            @PathVariable UUID id,
            @RequestBody @Valid QuotationUpdateRequest request,
            BindingResult result) {
        // Permission: quotations:write + scope check
    }
    
    @PostMapping("/{id}/accept")
    public ResponseEntity<ApiResponse<QuotationDto>> accept(
            @PathVariable UUID id,
            @RequestBody @Valid QuotationAcceptRequest request) {
        // Permission: quotations:write + admin scope
        // Create sales order, update quotation status
    }
}
```

**DTOs:**
```java
@Getter @Setter @Builder @AllArgsConstructor @NoArgsConstructor
public class QuotationDto {
    private UUID id;
    private UUID tenantId;
    private UUID customerId;
    private UUID designRevisionId;
    private String status;
    private Instant validUntil;
    private BigDecimal totalAmount;
    private String currency;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;
}

@Getter @Setter @Builder
public class QuotationCreateRequest {
    @NotNull(message = "customer_id is required")
    @NotBlank(message = "design_revision_id is required")
    private UUID customerId;
    
    @NotNull(message = "design_revision_id is required")
    @NotBlank(message = "design_revision_id is required")
    private UUID designRevisionId;
    
    @Max(value = 30, message = "valid_until must not exceed 30 days")
    private Instant validUntil;
    
    @DecimalMin(value = "0", message = "total_amount must be >= 0")
    private BigDecimal totalAmount;
    
    private String currency; // default: USD
    
    private String notes;
}

@Getter @Setter @Builder
public class QuotationUpdateRequest {
    private String status;
    
    private Instant validUntil;
    
    @DecimalMin(value = "0", message = "total_amount must be >= 0")
    private BigDecimal totalAmount;
    
    private String notes;
}

@Getter @Setter @Builder
public class QuotationAcceptRequest {
    @NotNull(message = "buyer_id is required")
    private UUID buyerId;
    
    @NotNull(message = "acceptance_date is required")
    @Future(message = "acceptance_date must be in the future")
    private LocalDate acceptanceDate;
    
    private String poNumber; // optional purchase order number
}
```

### 5.2 Checking Permissions in Frontend

```tsx
// frontend/shared/permissions/permissions.ts — role mappings (already partially defined)
export const rolePermissionMap = {
  OWNER: [
    // All 26 permissions — OWNER has everything
    'tenants:read', 'tenants:write', 'users:read', 'users:write',
    'quotations:read', 'quotations:write', 'sales_orders:read', 'sales_orders:write',
    'customers:read', 'customers:write', 'products:read', 'products:write',
    'inventory:read', 'inventory:write', 'procurement:read', 'procurement:write',
    'analytics:read', 'analytics:write', 'admin:read', 'admin:write',
    'reports:read', 'reports:write', 'workflows:read', 'workflows:write'
  ],
  ADMIN: [
    'tenants:read', 'tenants:write', 'users:read', 'users:write',
    'quotations:read', 'quotations:write',
    'sales_orders:read', 'sales_orders:write',
    'customers:read', 'customers:write',
    'products:read', 'products:write',
    'inventory:read', 'inventory:write',
    'analytics:read', // no write
    'reports:read', // no write
    'workflows:read' // no write
  ],
  // ... MANAGER, STAFF, VIEWER with progressively fewer permissions
};

// frontend component usage
import { usePermissions, can } from 'shared/permissions';

function QuotationButton({ quotation }) {
  const { can } = usePermissions();
  
  return (
    <Button
      can={can('quotations:write', 'quotations:read')}
      onClick={() => openQuotation(quotation)}
    >
      {can('quotations:write') ? 'Edit' : 'View Only'}
  );
}

// Dashboard sidebar link
<Link
  can="quotations:read"
  href="/quotations"
>
  Quotations
</Link>
```

### 5.3 Setting Tenant Context (Backend)

```java
// TenantContext.java — ThreadLocal context propagation
public final class TenantContext {
    
    @Volatile private static ThreadLocal<UUID> currentTenantId = new ThreadLocal<>();
    @Volatile private static ThreadLocal<UUID> currentUserId = new ThreadLocal<>();
    @Volatile private static ThreadLocal<UUID> currentStoreId = new ThreadLocal<>();
    
    public static void setCurrentTenantId(UUID tenantId) {
        currentTenantId.set(tenantId);
    }
    
    public static UUID getCurrentTenantIdAsUuid() {
        UUID id = currentTenantId.get();
        return id != null ? id : UUID.fromString("00000000-0000-0000-0000-000000000000");
    }
    
    public static void setCurrentUserId(UUID userId) {
        currentUserId.set(userId);
    }
    
    public static UUID getCurrentUserIdAsUuid() {
        UUID id = currentUserId.get();
        return id != null ? id : null;
    }
    
    public static void setCurrentStoreId(UUID storeId) {
        currentStoreId.set(storeId);
    }
    
    public static UUID getCurrentStoreIdAsUuid() {
        UUID id = currentStoreId.get();
        return id != null ? id : null;
    }
    
    public static void clear() {
        currentTenantId.remove();
        currentUserId.remove();
        currentStoreId.remove();
    }
    
    public static boolean hasTenant() {
        return currentTenantId.get() != null;
    }
    
    public static boolean hasUser() {
        return currentUserId.get() != null;
    }
    
    public static boolean hasStore() {
        return currentStoreId.get() != null;
    }
}
```

**TenantContextFilter (SecurityConfig):**
```java
@Bean
public TenantContextFilter tenantContextFilter() {
    return new TenantContextFilter();
}

// In the filter, set context from JWT claims or request header
public class TenantContextFilter extends OncePerRequestFilter {
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        // Set tenant context from X-Tenant-ID header or JWT claim
        String tenantIdHeader = request.getHeader("X-Tenant-ID");
        if (tenantIdHeader != null && !tenantIdHeader.isEmpty()) {
            try {
                UUID tenantId = UUID.fromString(tenantIdHeader);
                TenantContext.setCurrentTenantId(tenantId);
                // Also set PostgreSQL GUC for RLS
                String setGuc = "SET app.current_tenant_id = '" + tenantId + "'";
                // Execute via datasource or EntityManager
            } catch (IllegalArgumentException e) {
                // Invalid UUID format — clear context
            }
        }
        
        // Set user context from JWT (already configured in SecurityConfig)
        // TenantContext.setCurrentUserId(...)
        
        filterChain.doFilter(request, response);
    }
}
```

**PostgreSQL GUC functions (already in V1 migration):**
```sql
-- set_tenant_context() — called by application to set RLS context
CREATE OR REPLACE FUNCTION set_tenant_context(tenant_id uuid)
RETURNS void AS $$
BEGIN
    SET LOCAL app.current_tenant_id = tenant_id;
END;
$$ LANGUAGE plpgsql;

-- clear_tenant_context() — called when tenant context should be cleared
CREATE OR REPLACE FUNCTION clear_tenant_context()
RETURNS void AS $$
BEGIN
    SET LOCAL app.current_tenant_id = NULL;
END;
$$ LANGUAGE plpgsql;
```

### 5.4 Running Tests with Testcontainers

```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration
@Testcontainers // Enable Testcontainers
public class QuotationServiceIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("retail_platform")
            .withUsername("postgres")
            .withPassword("postgres");
    
    @Container
    static KeycloakContainer<?> keycloak = new KeycloakContainer<>("quay.io/keycloak/keycloak:24.0.2")
            .withAuthAdminUsername("admin")
            .withAuthAdminPassword("admin");
    
    @Autowired
    TestEntityManager entityManager;
    
    @Test
    @Testcontainers // Runs with containers
    public void testQuotationCreationWithTenantIsolation() {
        // Test that quotation is isolated by tenant_id
        // Automatically starts PostgreSQL + Keycloak containers
        // Test cleanup is automatic (containers stopped after test)
    }
}
```

**Maven configuration (already in pom.xml):**
```xml
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers</artifactId>
    <version>1.19.8</version>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>postgresql</artifactId>
    <version>1.19.8</version>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>1.19.8</version>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>spring</artifactId>
    <version>1.19.8</version>
</dependency>
```

### 5.5 Code Quality: Running Checkstyle/PMD

**After adding plugins to pom.xml (TD-16 in Technical Debt Register):**

```bash
# Run Checkstyle
mvn checkstyle:check

# Run PMD
mvn pmd:check

# Run FindBugs (SpotBugs)
mvn spotbugs:check

# All quality gates must pass before commit
mvn verify   # Runs checkstyle + pmd + spotbugs + tests + flyway validation
```

---

## 6. ENVIRONMENT VARIABLES

### 6.1 Backend (.env or application-local.yml)
```
# Database
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5435/retail_platform
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres

# Flyway
flyway.url=jdbc:postgresql://localhost:5435/retail_platform
flyway.user=postgres
flyway.password=postgres
flyway.baseline-on-migrate=true

# Keycloak
KEYCLOAK_URL=http://localhost:8081
KEYCLOAK_REALM=retail-platform
KEYCLOAK_CLIENT=retail-platform-client (or use introspection)

# Application
spring.profiles.active=local
server.port=8080
management.endpoint.health.show-details=always
management.endpoints.web.exposure.include=health,info,metrics

# CORS (development)
cors.allowed.origins=http://localhost:3000,http://localhost:3001
cors.exposed.headers=X-Tenant-ID,X-Request-ID

# AI Service
ai.service.url=http://localhost:8000
```

### 6.2 Frontend (.env.local)
```
NEXT_PUBLIC_API_BASE_URL=http://localhost:8080/api/v1
NEXT_PUBLIC_WS_BASE_URL=http://localhost (for any WebSocket)
NEXT_PUBLIC_AI_SERVICE_URL=http://localhost:8000
NEXT_PUBLIC_ENV=development

# Feature flags (if needed)
NEXT_PUBLIC_ENABLE_EXPERIMENTAL_UI=false
NEXT_PUBLIC_ENABLE_THREE_D_STUDIO=true
```

### 6.3 AI Service (.env)
```
OPENAI_API_KEY=sk-... (or empty if not using OpenAI)
DATABASE_URL=postgresql://postgres:postgres@localhost:5432/ai_service
REDIS_URL=redis://localhost:6379
RABBITMQ_URL=amqp://guest:guest@localhost:5672

# Server
PORT=8000
HOST=0.0.0.0

# CORS
CORS_ORIGINS=http://localhost:3000,http://127.0.0.1:3000

# Model configuration
DEFAULT_EMBEDDING_MODEL=text-embedding-3-large
DEFAULT_LLM_MODEL=gpt-4
PER_TENANT_MODEL_CONFIGURATION=true
```

---

## 7. TROUBLESHOOTING COMMON ISSUES

| Issue | Likely Cause | Fix |
|-------|-------------|-----|
| `mvn spring-boot:run` fails with "Cannot find datasource" | Docker Compose not running; wrong port mapping | `docker-compose up -d`; verify PostgreSQL on port 5435 (mapped to 5432) |
| `401 Unauthorized` on all endpoints | Keycloak not running; wrong JWT token | Ensure Keycloak container running at `:8081`; use `/auth/login` to get valid token |
| `SQLSyntaxErrorException: table unknown` | Flyway migration not applied | `mvn flyway:migrate`; verify V1 baseline set with `mvn flyway:baseline` |
| `RLS policy not filtering data` | `enable_postgres_rls` not enabled | `SELECT pg_catalog.enable_postgres_rls();` or restart PostgreSQL container |
| `CORS error: XMLHttpRequest blocked` | Frontend origin not in CORS allowed list | Add `http://localhost:3000` to `cors.allowed.origins` in application.yml |
| `pgvector extension not found` | Extension not loaded in PostgreSQL | Ensure `CREATE EXTENSION vector;` runs (V1__initial_schema.sql includes this) |
| `RabbitMQ connection refused` | RabbitMQ not started or wrong credentials | Check docker-compose; RabbitMQ on port 5672 (AMQP), 15672 (Management UI), guest/guest |
| `Keycloak login redirect loop` | Invalid client configuration | Verify Keycloak realm `retail-platform` has correct client URI; check `KC_DB` settings |
| `TypeScript errors in frontend` | Typing mismatches between API and components | Run `npx tsc --noEmit`; check types shared between frontend and backend DTOs |
| `Unit tests fail with connection refused` | Testcontainers not starting containers | Ensure `org.testcontainers` dependencies in pom.xml; `@Testcontainers` annotation on test class |

### 6.2 Debugging Commands

```bash
# Check PostgreSQL RLS status
psql -U postgres -d retail_platform -c "SELECT pg_catalog.enable_postgres_rls();"

# List all RLS policies
psql -U postgres -d retail_platform -c "SELECT * FROM pg_policy ORDER BY tablename, policyname;"

# Check Flyway migration status
mvn flyway:info

# Verify application health
curl - http://localhost:8080/actuator/health

# Check Keycloak admin UI
open http://localhost:8081/admin/

# Test JWT token validation
curl -H "Authorization: Bearer <token>" -H "X-Tenant-ID: <uuid>" http://localhost:8080/api/v1/health

# Check Redis status
redis-cli ping

# Check RabbitMQ status
curl -u guest:guest http://localhost:15672/api/overview
```

---

## 8. RELATED DELIVERABLES

This guide is part of the Phase 00 audit deliverables suite:

1. **EXISTING_ARCHITECTURE.md** — Current state documentation (COMPLETED, 28 pages)
2. **TARGET_ARCHITECTURE.md** — Target state specification (CREATED)
3. **MODULE_DEPENDENCY_MAP.md** — Module interdependency map (CREATED)
4. **IMPLEMENTATION_GAP_REPORT.md** — 87 gap analysis (CREATED)
5. **TECHNICAL_DEBT_REGISTER.md** — 40 technical debt items (CREATED)
6. **ARCHITECTURE_DECISION_RECORDS.md** — 30 architectural decisions (CREATED)
7. **CODING_STANDARDS.md** — Naming conventions and anti-patterns (to be created, addresses TD-17)
8. **NAMING_CONVENTIONS.md** — Forbidden class/variable names (to be created, addresses TD-17)
9. **MODULE_DEVELOPMENT_GUIDE.md** — Module-specific development standards (to be created, this section)
10. **API_CONTRACTS.md** — OpenAPI 3.1 specifications (to be created)
11. **DATABASE_MIGRATION_PLAN.md** — V1→V12 migration sequence (CREATED)
12. **TENANT_ISOLATION_AND_RBAC.md** — Tenant/RBAC design (to be created)
13. **TESTING_STRATEGY.md** — Test plan and strategy (to be created)
14. **DEPLOYMENT_GUIDE.md** — Deployment procedures (to be created)
15. **ROLLBACK_GUIDE.md** — Rollback procedures (to be created)
16. **V2_ACCEPTANCE_REPORT.md** — V2 migration acceptance (to be created)

---

*Generated: 2026-12-05*  
*Status: DRAFT — pending review and approval*  
*Version: 1.0*  
*Developer onboarding target: Complete within 2 hours of setup*  
*First PR expected: Within 1 week of onboarding*  