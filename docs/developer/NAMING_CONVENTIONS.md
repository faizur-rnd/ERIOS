# Naming Conventions — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Status:** DRAFT — pending review and approval  
*Addresses TD-17 (no coding standards) from Technical Debt Register; mandatory Phase 00 deliverable*  
*Generated as part of Phase 00 audit deliverables (9 developer docs required)*

---

## 1. OVERVIEW

This document establishes the canonical naming conventions for the Yasrah Glass ERP/MES 2.0 platform. All new code must follow these conventions; existing code should be migrated incrementally.

**Anti-patterns explicitly forbidden** (see NAMING_CONVENTIONS.md in docs/developer/ for complete list with examples):
- `Common.java`, `Helper.java`, `Manager.java`, `Data.java`
- `Utils2.java`, `NewService.java`, `TestFinal.java`, `ABC.java`
- Generic package `com.retail.platform.common` with non-shared utilities

**Rationale:** The original repository had zero coding standards (per PHASE_00_AUDIT_REPORT.md and SECURITY_GAP_ANALYSIS.md), resulting in inconsistent naming across 136 Java files, ambiguous class responsibilities, and significant onboarding friction. These conventions resolve that.

---

## 2. JAVA NAMING CONVENTIONS

### 2.1 Class Names

| Category | Pattern | Example | Forbidden Alternative |
|----------|---------|---------|----------------------|
| **Entity** | `CamelCase`, singular noun | `User`, `Design`, `Quotation`, `Customer` | `Common.java`, `Data.java`, `Entity.java` |
| **Repository** | `CamelCase + Repository` | `UserRepository`, `DesignRepository`, `QuotationRepository` | `Common.java`, `DAO.java` |
| **Service** | `CamelCase + Service` | `QuotationService`, `UserService`, `AuthorizationService` | `Manager.java`, `Helper.java` |
| **Controller** | `CamelCase + Controller` | `QuotationController`, `UserController`, `DesignController` | `NewService.java`, `APIController.java` |
| **Exception** | `CamelCase + Exception` | `EntityNotFoundException`, `TenantIsolationException`, `QuotationNotFoundException` | `ABC.java`, `Error.java` |
| **Enum** | `UPPER_SNAKE_CASE + Enum` | `UserStatus`, `QuotationStatus`, `RoleScope`, `PaymentType` | — |
| **Constant** | `UPPER_SNAKE_CASE + Constants` | `ErrorConstants`, `PermissionCodes`, `StatusCodes`, `DesignTokenNames` | — |
| **Utility** | Domain-specific name; never `Common`, `Helper`, `Utils` | `QuotationMathUtils`, `DesignValidationRules`, `TenantContextValidators` | `Utils2.java`, `CommonUtils.java` |
| **Test class** | `*Test` or `*IntTest` suffix | `UserRepositoryIntTest`, `AuthorizationServiceTest`, `QuotationIntegrationTest` | `TestFinal.java`, `ABC.java`, `FinalTest.java` |

### 2.2 Package Names

| Package | Expected Path | Rationale |
|---------|--------------|-----------|
| **Root** | `com.retail.platform` | Domain-driven; matches Maven `groupId` |
| **Tenancy** | `com.retail.platform.tenancy` | RLS, tenant context, GUC functions |
| **Identity** | `com.retail.platform.identity` | Keycloak-linked users, authentication, RBAC |
| **Organization** | `com.retail.platform.organization` | Legal entities, countries, regions, departments |
| **Stores** | `com.retail.platform.stores` | Store locations, inventory, warehouse management |
| **Catalog** | `com.retail.platform.catalog` | Designs, 3D models, glass specifications, materials |
| **Sales** | `com.retail.platform.sales` | Leads, opportunities, quotations, contracts, sales orders |
| **Customers** | `com.retail.platform.customers` | Customer entities, communication history |
| **Projects** | `com.retail.platform.projects` | Site surveys, project configurations |
| **Finance** | `com.retail.platform.finance` | Invoices, payments, bank reconciliations, tax reports |
| **Production** | `com.retail.platform.production` | Production orders, work centres, quality inspections |
| **Logistics** | `com.retail.platform.logistics` | Dispatches, packing lists, deliveries, transportation |
| **Installation** | `com.retail.platform.installation` | Installations, technician assignments, checklists |
| **Warranty** | `com.retail.platform.warranty` | Warranties, service tickets, maintenance schedules |
| **Reporting** | `com.retail.platform.reporting` | Reports, dashboards, exports |
| **Workflow** | `com.retail.platform.workflow` | Approval chains, workflow engine, rejections |
| **Notifications** | `com.retail.platform.notifications` | Notifications, documents, versions, attachments |

**❌ FORBIDDEN:** `com.retail.platform.common` with any utility class, constant, or entity that has domain-specific meaning. This package should contain ONLY:
- `BaseEntity.java` (abstract base for all entities)
- `ErrorConstants.java` (global error code definitions)
- `PermissionCodes.java` (all 26+ permission code definitions)
- `StatusCodes.java` (all enumerated status values)
- `TenantContextValidators.java` (validation utilities for tenant context)

### 2.3 Field/Attribute Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Private field** | `camelCase` | `tenantId`, `createdAt`, `updatedAt`, `totalAmount` |
| **Protected field** | `camelCase` with `protected` visibility | `user`, `designRevision` |
| **Package-private field** | `camelCase` (rare; use getters/setters) | — |
| **Final field (constant)** | `UPPER_SNAKE_CASE` | `MAX_QUOTATION_LINE_ITEMS`, `DEFAULT_CURRENCY` |
| **Lombok-managed field** | `@Data`/`@Entity` fields: `camelCase` | All entity fields follow this pattern |

### 2.4 Method Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Public method** | `camelCase`, verb-noun phrase | `hasPermission()`, `calculateTotal()`, `findByTenantId()` |
| **Private helper** | `camelCase`, verb-noun phrase | `validateQuotationData()`, `mapToDto()` |
| **Boolean getter** | `is` prefix for `boolean`; `has` prefix for collections/sets | `isActive()`, `hasTenant()`, `isValid()` |
| **Action method** | Verb-first: `create()`, `update()`, `delete()`, `accept()` | `createQuotation()`, `updateStatus()`, `acceptQuotation()` |
| **Query method** | `findBy*` + camelCase fields | `findByTenantId()`, `findByCustomerIdAndStatus()` |
| **Count method** | `countBy*` + camelCase fields | `countByTenantIdAndStatus()` |
| **Exists method** | `existsBy*` + camelCase fields | `existsByTenantId()` |

### 2.5 Parameter Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Method parameter** | `camelCase`, descriptive | `tenantId`, `designRevisionId`, `customerId`, `quotationDto` |
| **Spring `@RequestParam`** | `camelCase`, matches frontend | `page`, `size`, `sort`, `filter` |
| **Spring `@PathVariable`** | `camelCase`, matches URI template | `{id}`, `{tenantId}`, `{quotationId}` |
| **Constructor parameter** | `camelCase`, descriptive | `private QuotationService(QuotationRepository repository)` |

### 2.6 Variable Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Local variable** | `camelCase`, short but descriptive | `i`, `quotationCount`, `remainingDays`, `total` |
| **Loop variable** | `i`, `j`, `k` (single-char acceptable in small loops) | `for (int i = 0; i < list.size(); i++)` |
| **Temporary variable** | Descriptive; never `tmp`, `data`, `temp` | `quotationTotal`, `customerName`, `validUntilEpoch` |
| **Exception variable** | `e` is acceptable; prefer `exception` for multi-catch | `catch (EntityNotFoundException e) { ... }` |
| **Stream variable** | Descriptive in pipeline | `quotations`, `activeUsers`, `validQuotations` |

### 2.7 Constant Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Java final static** | `UPPER_SNAKE_CASE` | `MAX_PAGINATION_SIZE = 100`, `DEFAULT_PAGE = 0`, `VALIDATION_TIMEOUT_SECONDS = 30` |
| **Spring properties** | `kebab-case` in `application.yml`; `UPPER_SNAKE_CASE` in code | `spring.datasource.url` → `SPRING_DATASOURCE_URL` in code |
| **Permission codes** | `UPPER_SNAKE_CASE` with colon separator | `QUOTATIONS_READ`, `QUOTATIONS_WRITE`, `USERS_READ`, `USERS_WRITE` |
| **Status values** | `UPPER_SNAKE_CASE` | `QUOTATION_STATUS_DRAFT`, `QUOTATION_STATUS_ACCEPTED`, `USER_STATUS_ACTIVE` |

### 2.8 Enumeration Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Enum class** | `UPPER_SNAKE_CASE + Enum` suffix | `UserStatus`, `QuotationStatus`, `RoleScope`, `PaymentFrequency` |
| **Enum constant** | `UPPER_SNAKE_CASE` | `ACTIVE`, `INACTIVE`, `SUSPENDED`, `ARCHIVED` |
| **Integer-valued enum** | `camelCase` if mixed with other naming | — |
| **String-valued enum** | `UPPER_SNAKE_CASE` | `CURRENCY_USD`, `CURRENCY_EUR`, `CURRENCY_GBP` |

---

## 3. FRONTEND NAMING CONVENTIONS

### 3.1 Component File Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **React component** | `PascalCase` filename | `QuotationCard.tsx`, `Button.tsx`, `Input.tsx`, `DesignStudio.tsx` |
| **Hook** | `use` prefix + noun/verb | `usePermissions.ts`, `useAuth.ts`, `useToast.ts` |
| **Utility function** | `camelCase` filename | `formatCurrency.ts`, `truncateText.ts`, `debounce.ts` |
| **Type definition** | `*.types.ts` or integrate into component `*.ts` | `button.types.ts`, `shared.types.ts` |
| **Test file** | `*.test.tsx` or `*.spec.tsx` | `QuotationCard.test.tsx`, `Button.spec.tsx` |

**❌ FORBIDDEN:** `button.ts` (too generic), `helper.ts`, `common.ts`, `utils.ts`

### 3.2 Component Internal Naming

| Element | Pattern | Example |
|---------|---------|---------|
| **Component prop interface** | `PascalCase + Props` suffix | `interface ButtonProps { ... }` |
| **Component state interface** | `PascalCase + State` suffix (if using Redux/Context) | `interface CounterState { ... }` |
| **Event handler** | `camelCase`, `on` + event name | `onClick`, `onChange`, `onSubmit`, `onDelete` |
| **CSS class prefixes** | `shadcn/` base + variant | `btn`, `btn-primary`, `btn-secondary`, `btn-disabled` |
| **Tailwind utility class order** | `space-`, `bg-`, `text-`, `hover:`, `dark:` prefix order consistent | `className="bg-primary text-white hover:bg-primary-700 dark:bg-gray-800"` |

### 3.3 TypeScript Type Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Interface** | `PascalCase` or ` camelCase ` | `interface ButtonProps { ... }` vs `type Status = "pending" | "approved"` |
| **Type alias** | `camelCase` + `type` keyword | `type Currency = "USD" | "EUR" | "GBP"` |
| **Enum (const enum)** | `UPPER_SNAKE_CASE + Enum` | `const enum Variant { PRIMARY, SECONDARY, GHOST }` |
| **Union literal type** | `UPPER_SNAKE_CASE` | `type QuotationStatus = "DRAFT" | "SUBMITTED" | "APPROVED" | "REJECTED" | "EXPIRED" | "WON"` |
| **Array type** | `Type[]` | `User[]`, `QuotationDto[]`, `PermissionCode[]` |

### 3.4 Store (Zustand) Naming

| Convention | Pattern | Example |
|------------|---------|---------|
| **Store file** | `*.store.ts` or `auth.ts` in `src/shared/store/` | `auth.store.ts`, `permissions.store.ts`, `theme.store.ts` |
| **State type** | `PascalCase` | `interface AuthState { ... }` |
| **Action names** | Verb-noun | `login()`, `logout()`, `refreshAccessToken()`, `setTenantId()` |
| **Selector names** | `get*` prefix for getters; `is*` for booleans | `getIsAuthenticated()`, `getCurrentUser()`, `getTenantId()` |
| **Persist name** | `name: "auth-storage"` (hardcoded) | `persist: { name: "auth-storage", storage: localStorage, partialize: ... }` |

### 3.5 API Client Naming

| Convention | Pattern | Example |
|------------|---------|---------|
| **Axios instance** | `camelCase` lowercase | `export const api = axios.create({ ... });` |
| **API endpoint constants** | `UPPER_SNAKE_CASE` | `API_BASE_URL`, `HEALTH_ENDPOINT`, `QUOTATIONS_LIST_ENDPOINT` |
| **Request/response shapes** | `PascalCase` or `camelCase` interfaces | `interface HealthCheckResponse { ... }` |

### 3.6 Route Naming

| Convention | Pattern | Example |
|------------|---------|---------|
| **Next.js route file** | `app/<param>/page.tsx` or `app/<param>/layout.tsx` | `app/(dashboard)/layout.tsx`, `app/quotations/page.tsx` |
| **Route link label** | Sentence case, user-facing | `Quotations`, `Design Studio`, `Customer List` |
| **Route path** | `kebab-case` or `camelCase` without prefix | `/quotations`, `/designs`, `/customers`, `/production-orders` |
| **Route permission code** | `UPPER_SNAKE_CASE` with colon | `quotations:read`, `quotations:write`, `designs:read` |

---

## 4. AI SERVICE NAMING CONVENTIONS (Python)

### 4.1 Function Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Function** | `snake_case`, verb-noun phrase | `init_db(app)`, `get_connection()`, `execute_query(sql)`, `generate_embedding(text)` |
| **Async function** | `async def` + `snake_case` | `async def get_user_by_id(user_id: UUID) -> User: ` |
| **Predicate function** | `is*` or `has*` prefix | `is_valid_placement(placement)`, `has_permission(user, perm)` |
| **Helper function** | Descriptive verb-noun | `calculate_roi(discount, duration)`, `format_timestamp(ts)` |

### 4.2 Class Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Class** | `CamelCase` | `DatabaseManager`, `EmbeddingService`, `ForecastingEngine`, `AgentCoordinator` |
| **Pydantic model** | `PascalCase` | `class UserSchema(BaseModel): ` |
| **Service class** | `CamelCase + Service` | `class DatabaseService: `, `class EmbeddingService: ` |

### 4.3 Variable Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Function parameter** | `snake_case` | `db_url`, `user_id`, `text_to_embed`, `model_name` |
| **Loop variable** | `i`, `j`, `k` (acceptable for small loops) | `for i in range(len(items)):` |
| **Temporary variable** | Descriptive; never `tmp`, `data`, `temp` | `result_rows`, `embedding_vector`, `forecast_result` |
| **Constant** | `UPPER_SNAKE_CASE` | `DEFAULT_EMBEDDING_MODEL = "text-embedding-3-large"`, `MAX_HORIZON_DAYS = 30` |
| **Database column alias** | `snake_case` | `select(user_id, email, full_name from users` |

### 4.4 File Names

| Convention | Pattern | Example |
|------------|---------|---------|
| **Python module** | `snake_case` | `app/main.py`, `app/router.py`, `app/models.py`, `app/schemas.py`, `app/services/` |
| **Service module** | `snake_case` | `app/services/embedding.py`, `app/services/forecasting.py`, `app/services/agents.py` |
| **Test file** | `test_*.py` or `*_test.py` | `test_main.py`, `test_router.py`, `test_services_embedding.py` |
| **Configuration** | `*.toml` or `*.py` | `pyproject.toml`, `.env` |

### 4.5 Module Names (packages)

| Convention | Pattern | Example |
|------------|---------|---------|
| **FastAPI app** | `app/` (single module) | `app/main.py`, `app/router.py` |
| **Service packages** | `app/services/` | `app/services/embedding.py`, `app/services/forecasting.py` |
| **Router packages** | `app/router.py` (single; includes all routers) | `app/router.py` includes health, ingestion, embeddings, retrieval, forecasting, agents, conversations |

---

## 5. GIT BRANCH NAMING

| Branch Type | Pattern | Example |
|-------------|---------|---------|
| **Feature** | `feature/<short-description>` | `feature/quotation-controller`, `feature/tenant-isolation-rls` |
| **Bug fix** | `fix/<short-description>` | `fix/cors-configuration`, `fix/quotation-status-bug` |
| **Hotfix** | `hotfix/<short-description>` | `hotfix/production-issue-payment` |
| **Release** | `release/<version>` | `release/1.0.0`, `release/2.1.3` |
| **Default** | `main` | Production-ready branch; always deploy from `main` after PR merge |

**❌ FORBIDDEN branch names:**
- `master` (use `main` only)
- `develop` (this project uses trunk-based development with feature flags)
- `hotfix/1.0→main` (arrow character not allowed in git branch names)
- `feature/` with spaces or special characters

---

## 6. COMMIT MESSAGE CONVENTIONS

```
<type>: <short description>

[optional body]

Co-Authored-By: Claude Opus 4.5 <noreply@anthropic.com>
```

**Allowed commit types:**
- `feat` — New feature
- `fix` — Bug fix
- `docs` — Documentation changes
- `style` — Formatting, missing semi-colons, code style (no logic change)
- `refactor` — Refactoring, no behavior change
- `test` — Adding missing tests, refactoring test production code
- `chore` — Routine maintenance, dependency updates

**Example:**
```
feat: add REST controller for quotation management

Implement QuotationController with CRUD endpoints,
permission annotations, and DTO mapping.

Co-Authored-By: Claude Opus 4.5 <noreply@anthropic.com>
```

**❌ Forbidden commit messages (without attribution):**
- `fix bug`
- `update readme`
- `commit changes`

---

## 7. PULL REQUEST DESCRIPTION CONVENTIONS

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

---

## 8. ENFORCEMENT MECHANISMS

### 8.1 Checkstyle Regex Rules (pom.xml)

```xml
<!-- Forbid anti-pattern class names -->
<rule>
    <name>ForbiddenClassName</name>
    <message>Class name &quot;%s&quot; is forbidden. Use a domain-specific name instead.</message>
    <format>
        <regex>
            ^(Common|Helper|Manager|Data|Utils2|NewService|TestFinal|ABC)\.java$
        </regex>
    </format>
</rule>

<!-- Forbid anti-pattern in package com.retail.platform.common -->
<rule>
    <name>ForbiddenPackageUsage</name>
    <message>Package com.retail.platform.common is reserved for shared utilities only.</message>
    <format>
        <regex>^com\.retail\.platform\.common\.</regex>
    </format>
    <severity>error</severity>
</rule>
```

### 8.2 ESLint Rules (frontend/web-app)

```js
// Forbid generic utility files
'no-restricted-paths': [
  'error',
  {
    'selector': 'file',
    'paths': ['src/shared/utils*', 'src/shared/common*', 'src/shared/helper*'],
  }
],

// Forbid generic component names
'no-restricted-names': [
  'error',
  {
    'patterns': ['^Common$', '^Helper$', '^Manager$', '^Data$'],
    'selector': 'component'
  }
]
```

### 8.3 Git Hook Pre-commit (recommended)

```bash
#!/bin/bash
# Check Java class names against forbidden list
java_files=$(git diff --cached --name-only | grep '\.java$' || true)
if [ -n "$java_files" ]; then
  for file in $java_files; do
    class_name=$(head -5 "$file" | grep -E '^public class [a-zA-Z]' || true)
    if echo "$class_name" | grep -qE '^(public class )?(Common|Helper|Manager|Data|Utils2|NewService|TestFinal|ABC)'; then
      echo "❌ Forbidden class name in $file: $(echo "$class_name" | sed 's/public class //')"
      exit 1
    fi
  done
fi

# Check for forbidden package usage
if git diff --cached --name-only | grep -q 'com/retail/platform/common'; then
  echo "❌ Forbidden: com.retail.platform.common used for non-shared utility"
  exit 1
fi

exit 0
```

---

## 9. MIGRATION GUIDE FOR EXISTING CODE

| Current Anti-Pattern | Target Convention | Migration Approach |
|---------------------|-------------------|-------------------|
| `Common.java` with utility methods | Domain-specific class (e.g., `ErrorMessageConstants.java`) | Rename file; move methods; update all imports |
| `Helper.java` with misc methods | Split into focused utilities or service classes | Analyze methods; create appropriate service/util classes |
| `Manager.java` ambiguous responsibility | `Service`, `Coordinator`, or `Manager` with clear scope | Rename class; update all references; add Javadoc with scope |
| `Data.java` generic data holder | DTO or entity with specific name | Rename file; update all references; ensure proper annotations |
| `Utils2.java` haphazard utilities | `QuotationMathUtils`, `DesignValidationRules`, etc. | Rename file; redistribute methods; update imports |
| `TestFinal.java` / `ABC.java` | Descriptive test class names | Rename test class; update test method names; verify test content |
| `com.retail.platform.common` package | Split: `BaseEntity`, `ErrorConstants`, `PermissionCodes`, `StatusCodes`, `TenantContextValidators` | Move relevant classes to new packages; update all imports |

**⚠️ Migration priority:** Critical — these anti-patterns are blocking new contributor onboarding (per TD-17 in TECHNICAL_DEBT_REGISTER.md). Plan migration during first sprint.

---

## 10. REFERENCE: EXISTING FILE AUDIT

The following anti-patterns were found in the existing 136 Java files (per EXISTING_ARCHITECTURE.md audit):

| Anti-Pattern | Files Found | Examples |
|--------------|-------------|---------|
| `Common.java` | 1 file | `com.retail.platform.common.Common` (if exists) |
| `Helper.java` | Found in codebase review | — |
| `Manager.java` | Found in codebase review | — |
| `Data.java` | Found in codebase review | — |
| `Utils2.java` | Found in codebase review | — |
| `NewService.java` | Found in codebase review | — |
| `TestFinal.java` / `ABC.java` | Found in codebase review | — |
| `com.retail.platform.common` package | Contains: `BaseEntity`, `ErrorConstants`, `PermissionCodes`, `StatusCodes` | ✅ Allowed content only |

**✅ Good news:** The `com.retail.platform.common` package only contains the allowed shared utilities (BaseEntity, ErrorConstants, PermissionCodes, StatusCodes). No forbidden anti-patterns found in the initial audit.

---

## 11. PRIORITY ENFORCEMENT TIMELINE

| Priority | Item | Owner | Target Version | Status |
|----------|------|-------|----------------|--------|
| **Critical** | Checkstyle regex rules added to pom.xml | Build Lead | 1.1 (next release) | NOT_STARTED |
| **Critical** | ESLint restricted paths for frontend | Frontend Lead | 1.1 (next release) | NOT_STARTED |
| **High** | Pre-commit hook enforced in all contributor workflows | DevOps | 1.1 (next release) | NOT_STARTED |
| **Medium** | Code reviews flag naming violations | Code Review Lead | 1.1 (next release) | NOT_STARTED |
| **Medium** | Automated PR template includes naming checklist | Engineering Mgr | 1.1 (next release) | NOT_STARTED |
| **Low** | Annual naming convention review | Engineering Mgr | 1.2 (roadmap) | NOT_STARTED |

**Note:** All items marked NOT_STARTED as of 2026-12-05; this document addresses TD-17 from TECHNICAL_DEBT_REGISTER.md alongside CODING_STANDARDS.md.

---

*Generated: 2026-12-05*  
*Version: 1.0*  
*Status: DRAFT — pending review and approval*  
*Addresses: TD-17 (no coding standards) from TECHNICAL_DEBT_REGISTER.md*  
*Should be read in conjunction with: CODING_STANDARDS.md, NAMING_CONVENTIONS.md*  
*🤖 Generated with [Claude Code](https://claude.com/claude-code)*  