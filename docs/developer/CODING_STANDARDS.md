# Coding Standards — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Status:** DRAFT — pending review and approval  
*Addresses TD-17 (no coding standards) from Technical Debt Register; mandatory Phase 00 deliverable*  
*Generated as part of Phase 00 audit deliverables (9 developer docs required)*

---

## 1. GENERAL PRINCIPLES

| Principle | Description | Rationale |
|-----------|-------------|-----------|
| **Readability counts** | Code is read far more often than it is written. | Maintainability across 21 modules, multiple contributors over time. |
| **Consistency over cleverness** | Prefer consistent patterns over compact or obscure idioms. | New team members can reason about code without context-switching overhead. |
| **Explicit over implicit** | Favor explicit annotations, configurations, and documentation. | Reduces cognitive load and hidden-behavior bugs (e.g., no "magic" auto-wiring). |
| **Fail fast, fail explicitly** | Prefer early validation with clear error messages over silent degradation. | Easier debugging; prevents cascading failures in production. |
| **One responsibility per unit** | Classes, methods, and functions should have a single well-defined purpose. | Enables targeted testing, simpler refactoring, clearer boundaries. |

---

## 2. JAVA CODING STANDARDS

### 2.1 File Structure

| Element | Standard | Example |
|---------|----------|---------|
| **Package path** | `com.retail.platform.<module>` (all lowercase, dot-separated) | `com.retail.platform.tenancy`, `com.retail.platform.identity` |
| **Class name** | `CamelCase`, singular noun for entities, `Service/Repository/Controller` suffix for beans | `Quotation`, `UserRepository`, `AuthorizationService`, `QuotationController` |
| **Entity class** | `@Entity`, `@Table`, Lombok `@Data` or `@RequiredArgsConstructor` + explicit `@Id` | See `User.java`, `Design.java` patterns |
| **Mappers / DTOs** | Separate class from entity; no Lombok `@Data` on DTOs that overlap with entity fields | `QuotationDto`, `QuotationCreateRequest` |
| **Exception classes** | Extend `RuntimeException` (unchecked) or `Exception` (checked); suffix `Exception` | `EntityNotFoundException`, `InvalidTenantException`, `QuotationNotFoundException` |

### 2.2 Naming Conventions (see also NAMING_CONVENTIONS.md)

| Entity Type | Naming Pattern | Example |
|-------------|---------------|---------|
| **Entity class** | `CamelCase`, singular | `User`, `Design`, `Quotation` |
| **Repository interface** | `CamelCase + Repository` | `UserRepository`, `DesignRepository`, `QuotationRepository` |
| **Service class** | `CamelCase + Service` | `QuotationService`, `UserService`, `AuthorizationService` |
| **Controller class** | `CamelCase + Controller` | `QuotationController`, `UserController`, `DesignController` |
| **Exception class** | `CamelCase + Exception` | `EntityNotFoundException`, `TenantIsolationException` |
| **Constant class** | `UPPER_SNAKE_CASE` + `Constants` suffix | `ErrorConstants`, `PermissionCodes`, `StatusCodes` |
| **Enum class** | `UPPER_SNAKE_CASE` + `Enum` suffix | `UserStatus`, `QuotationStatus`, `RoleScope` |
| **Method name** | `camelCase`, verb-noun phrase | `hasPermission()`, `calculateTotal()`, `findByTenantId()` |
| **Parameter name** | `camelCase`, descriptive | `tenantId`, `designRevisionId`, `customerId` |
| **Field/attribute name** | `camelCase`, private by default | `tenantId`, `createdAt`, `updatedAt` |
| **Local variable name** | `camelCase`, short but descriptive | `i`, `quotationCount`, `remainingDays` |
| **Test class name** | `*Test` or `*IntTest` suffix | `UserRepositoryIntTest`, `AuthorizationServiceTest`, `QuotationIntegrationTest` |
| **Test method name** | `camelCase`, `test*` prefix recommended | `testQuotationCreation`, `testUserTenantIsolation`, `create_quotation_valid_data` |

### 2.3 Forbidden Patterns (strictly prohibited)

| Anti-Pattern | Reason | Required Alternative |
|--------------|--------|---------------------|
| `Common.java` | Too generic; doesn't convey purpose | Create domain-specific class (e.g., `ErrorMessageConstants.java`) |
| `Helper.java` | Vague; often becomes a dumping ground | Split into focused utilities or move logic into relevant classes |
| `Manager.java` | Ambiguous responsibility | Use `Service`, `Manager`, or `Coordinator` with clear scope |
| `Data.java` | Too generic; unclear data type | Use `*Data` only for DTOs; otherwise name by content |
| `Utils2.java` | Number suffix suggests haphazard evolution | Rename to `*Utils` or refactor into focused classes |
| `NewService.java` | "New" prefix indicates undiscovered responsibility | Wait for proper naming during design; never ship as-is |
| `TestFinal.java` / `ABC.java` / `FinalTest.java` | Meaningless names; hinder code navigation | Use descriptive test class names (see table above) |
| Package `com.retail.platform.common` with non-shared utilities | Creates hidden coupling; hard to reason about | Use `com.retail.platform.common` ONLY for truly shared: `BaseEntity`, `Constants`, `enums` |

### 2.4 Code Formatting

| Convention | Rule | Enforcement |
|------------|------|-------------|
| **Line length** | Maximum 120 characters; IDE auto-wrap at 100 recommended | `mvn checkstyle:check` enforces; pre-commit hook recommended |
| **Indentation** | 4 spaces (no tabs) | Checkstyle `LineLength` and `AvoidTabCharacter` rules |
| **Braces** | K&R style (Kernighan & Ritchie); opening brace on same line as declaration | Checkstyle `LeftBrace` rule |
| **Imports** | Group: static imports → Spring imports → project imports → java imports; separate by blank line | Checkstyle `NeedBraces` / `AsteriskImportOrder` |
| **Annotations** | `@Service`, `@Repository`, `@Component` on class declaration; `@RequiredArgsConstructor` from Lombok; `@Data` on entities only | Checkstyle `AnnotationLineLimit` |
| **Javadoc** | Required on all `public` classes and methods; single-line for private/short methods | Checkstyle `JavadocMethod`, `JavadocType` |
| **Empty lines** | Class-level: 1 blank line before first field/method; Between methods: 1 blank line max | Google Java Format / Checkstyle |
| **Whitespace** | No trailing whitespace; no multiple blank lines within methods | Checkstyle `WhitespaceFinal` |
| **Lombok** | `@Data` on entities ONLY; `@Getter @Setter` on DTOs; `@RequiredArgsConstructor` on classes with final fields | Enforce via Checkstyle; review every new entity |

### 2.5 Exception Handling Standards

| Pattern | Rule | Example |
|---------|------|---------|
| **Specific exception types** | Never catch `Exception` empty; always specify type | `catch (EntityNotFoundException e) { ... }` not `catch (Exception e) {}` |
| **Business exceptions** | Extend `RuntimeException` for business rule violations | `public class QuotationAlreadyAcceptedException extends RuntimeException { ... }` |
| **Technical exceptions** | Extend `Exception` for infrastructure/DB errors | `public class DatabaseConnectionException extends Exception { ... }` |
| **HTTP status mapping** | Map exceptions to appropriate codes: 404 for not found, 400 for bad request, 401/403 for auth/authz, 500 for unexpected | `@ExceptionHandler(QuotationNotFoundException.class)` → `404 Not Found` |
| **Error response format** | Consistent JSON: `{ "error": "CODE", "message": "Human readable", "timestamp": "...", "path": "...", "requestId": "..." }` | Global `ExceptionHandler` in Spring Boot config |
| **Logging** | Always log exception with correlation ID; include tenant context if available | `log.error("Quotation creation failed", exception, "requestId", requestId, "tenantId", tenantId)` |

### 2.6 Spring Boot Annotations

| Annotation | When to Use | Example |
|------------|-------------|---------|
| `@Service` | Business logic layer; may have transactional boundaries | `@Service public class QuotationService { ... }` |
| `@Repository` | Data access layer; Spring Data JPA repository interfaces | `@Repository public interface QuotationRepository { ... }` |
| `@Component` | Generic Spring-managed bean; use when `@Service`/`@Repository` not appropriate | ` @Component public class SecurityHelper { ... }` |
| `@RestController` | HTTP endpoint controller; combines `@Controller + @ResponseBody` | `@RestController@RequestMapping("/api/v1/quotations")` |
| `@RequestMapping / @GetMapping / @PostMapping etc.` | HTTP method routing; always specify method and path | `@GetMapping("/{id}")` |
| `@Valid` / `@Validated` | Request validation; always pair with `BindingResult` | `@RequestBody @Valid quotationCreateRequest, BindingResult result` |
| `@PreAuthorize` | Method-level security (Spring Security); use alongside `AuthorizationService` | `@PreAuthorize("@authService.hasPermission('quotations:read', 'tenant_id', #id)}` |
| `@Transactional` | Write operations; read operations can omit for performance | `@Transactional public QuotationDto create(...) { ... }` |
| `@RequiredArgsConstructor` | Lombok; generate constructor from `final` fields | `@RequiredArgsConstructor public class QuotationService { private final QuotationRepository repository; ... }` |

### 2.7 Database & JPA Standards

| Convention | Rule | Example |
|------------|------|---------|
| **Entity naming** | `camelCase` class name → `SCREAMER_CASE` table name (default via Spring NamingStrategy) | Class `Quotation` → table `QUOTATIONS` (or customize with `@Table(name = "quotations")`) |
| **PK type** | `UUID` primary key via `uuid_generate_v4()`; never sequential or numeric | `@Id @Column(name = "id", columnDefinition = "UUID") private UUID id;` |
| **Timestamp fields** | `created_at`, `updated_at` with triggers; never nullable on business tables | `@Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;` |
| **Soft delete** | `status` field with enumerated values; never hard-delete in production | `@Column(name = "status", length = 20) private String status;` |
| **Audit fields** | `created_by`, `updated_by` as `UUID` referencing `users` table | `@Column(name = "created_by", nullable = false) private UUID createdBy;` |
| **Relationships** | `@ManyToOne` side owns the FK; `@OneToMany(mappedBy = ...)` on inverse side | `@ManyToOne @JoinColumn(name = "tenant_id", nullable = false) private Tenant tenant;` |
| **pgvector** | `VECTOR` column type; `L2` or `IP` distance operator for similarity | `@Column(name = "spec_vector", columnDefinition = "vector") private float[] specVector;` |
| **RLS policies** | All business tables must have tenant-scoped RLS policy; use `current_setting('app.current_tenant_id')` | `CREATE POLICY tenant_isolation ON quotations USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid);` |

### 2.8 Test Code Standards

| Convention | Rule | Example |
|------------|------|---------|
| **Test method naming** | `test*` prefix; describe behavior not implementation | `testQuotationCreation_success`, `testUserTenantIsolation_failsOnWrongTenant` |
| **Assertion style** | Use AssertJ over JUnit static asserts; `assertThat().isNotNull()` | `assertThat(quotation.getId()).isNotNull();` |
| **Test isolation** | Each test independent; no shared state; use `@DirtiesContext` if context leaks | `@DirtiesContext(classMode = DirtiesContext.MethodMode.AFTER_METHOD)` |
| **Testcontainers** | Required for integration tests; PostgreSQL + Keycloak containers | See `QuotationServiceIntegrationTest` pattern in PROJECT_DEVELOPER_GUIDE.md |
| **Mockito** | Mock dependencies; prefer real implementations in unit tests when possible | `when(userRepository.findById(any())).thenReturn(Optional.of(user));` |
| **Coverage target** | Minimum 80% on critical paths; 70% overall acceptable for legacy modules | Configure in `pom.xml` surefire reports |
| **Test naming** | One assert per test method when possible; descriptive failure messages | `assertThatExceptionOfType(QuotationAlreadyAcceptedException.class).isThrownBy(() -> ...);` |

---

## 3. FRONTEND CODING STANDARDS

### 3.1 TypeScript Standards

| Convention | Rule | Example |
|------------|------|---------|
| **Strict mode** | `strict: true` in `tsconfig.json`; no `any` unless explicitly typed | `const x: string = "hello";` not `const x: any = ...` |
| **Interface vs Type** | `interface` for object shapes, `type` for unions/intersections | `interface ButtonProps { variant?: string; }` vs `type Status = "pending" | "approved"` |
| **Enum** | `const enum` for compile-time; `type` with literal unions for runtime | `const enum Variant { Primary, Secondary, Ghost }` |
| **Function typing** | Explicit return type annotation; default to `never` for functions that always throw | `function validateQuotation(id: UUID): QuotationDto` |
| **Optional chaining** | `?.` safe access; never `value.prop` when prop may be undefined | `quotation?.status ?? 'DRAFT'` |
| **Nullish coalescing** | `??` for null/undefined default; `||` for falsy default (different semantics) | `totalAmount ?? 0` not `totalAmount || 0` |
| **React prop typing** | Interface for all component props; `required` vs `optional` explicit | `interface ButtonProps { variant?: "primary" | "secondary"; }` |
| **Type guards** | `isString()`, `isNumber()`, custom type guards for discriminant unions | `if (isString(value)) { length: value.length }` |
| **ESLint** | `no-unused-vars`, `no-implicit-any`, `react-hooks/exhaustive-deps` enabled | Run `npm run lint` before commit; CI must pass |

### 3.2 React Component Standards

| Convention | Rule | Example |
|------------|------|---------|
| **Functional components** | `const Component = (...) => ...` only; no class components | `const QuotationCard = ({ quotation }) => { ... }` |
| **Prop destructuring** | Destructure in parameter; no `props.` prefix in body | `{ variant, onClick, children } = props;` not `props.variant` |
| **JSX return** | Single parent element; or fragment `<>...</>` for multiple roots | `<> <Button /> <Button /> </>` or `<div> <Button /> </div>` |
| **Event handlers** | `onClick`, `onChange` etc.; `event.preventDefault()` when needed | `<Button onClick={handleSubmit}>Submit</Button>` |
| **Inline styles** | Avoid; use Tailwind CSS classes instead | `<button className="bg-primary hover:bg-primary-600">` not `<button style={{ color: 'red' }}>` |
| **Component file naming** | `PascalCase`; `QuotationCard.tsx`, `Button.tsx`, `Input.tsx` | `src/shared/design-system/components/QuotationCard/QuotationCard.tsx` |
| **Hook naming** | `use` prefix + verb/noun; `usePermissions()`, `useAuth()` | `const { can } = usePermissions();` |
| **Custom Hook return** | Always return object with clear shape; consistent across hooks | `return { can, isLoading, error }; ` |
| **PropTypes** | Not used (TypeScript provides types); omit PropTypes entirely | Remove any PropTypes from codebase |

### 3.3 Tailwind CSS Standards

| Convention | Rule | Example |
|------------|------|---------|
| **Design tokens** | Reference from `APPROVED_DESIGN_TOKENS.md`; never hard-coded hex values | `bg-RoyalEmerald-500` (mapped from `#075B45`) not `bg-[#075B45]` |
| **Responsive prefixes** | `sm:`, `md:`, `lg:`, `xl:` for breakpoints; `mobile-first` default | `md:text-lg lg:text-xl` |
| **Component variants** | `className` with conditional classes via `clsx` or `tailwind-merge` | `className={cn('btn', { 'btn-primary': variant === 'primary' })}` |
| **Dark mode** | `data-theme="admin"` on `<html>`; `dark:` prefix for dark variants | `<html data-theme="admin" />` ... `<div className="dark:bg-gray-800">` |
| **Prefix mapping** | See Tailwind config in `frontend/web-app/tailwind.config.js`; custom tokens mapped | `RoyalEmerald-500` → `#075B45`, `DeepEmerald-600` → `#063D30` |
| **Component library** | Use shadcn/ui primitives; extend via `tailwind-merge` for variant merging | `<Button className="btn btn-primary">` (shadcn/ui base) |

### 3.4 Zustand Store Standards

| Convention | Rule | Example |
|------------|------|---------|
| **Store file naming** | `*.store.ts` or `*.ts` in `src/shared/store/` | `src/shared/auth/auth.ts` |
| **Partialize** | `name: "auth-storage"` for localStorage persistence; `partialize` for selective hydration | `persist` config: `{ name: "auth-storage", storage: localStorage, partialize: ... }` |
| **Action naming** | Verb-noun; `login()`, `logout()`, `refreshAccessToken()`, `setTenantId()` | `authStore.actions.login(credentials)` |
| **Selector naming** | `get*` prefix for getters; `is*` for booleans | `getIsAuthenticated()`, `getCurrentUser()` |
| **Middleware** | Thunk or logger middleware for async actions; no side effects in pure reducers | `logger: (store) => next => action => { console.log(action); return next(action); }` |
| **Store persistence** | `persist` middleware only for auth store; other stores stay in-memory | See `frontend/shared/auth/auth.ts` for full pattern |
| **Type safety** | Store state typed via `type`; `InferState<typeof authStore>` pattern | `type AuthState = { user: User | null; token: string | null; ... }` |

### 3.5 API Client Standards (Axios)

| Convention | Rule | Example |
|------------|------|---------|
| **Instance creation** | Single axios instance with base URL, timeouts, interceptors | `export const api = axios.create({ baseURL: process.env.NEXT_PUBLIC_API_BASE_URL, timeout: 10000 });` |
| **Request interceptor** | Add `X-Request-ID`; attach auth token; propagate tenant context | `api.interceptors.request.use(config => { config.headers['X-Request-ID'] = uuidv4(); ... return config; });` |
| **Response interceptor** | Handle 401 (token refresh), 403 (forbidden), normalize response shape | `api.interceptors.response.use(response => response.data, handleApiError);` |
| **Error handling** | Specific error types from response; user-friendly messages | `if (error.response.status === 401) { refreshToken().then(...); }` |
| **Base URL** | `NEXT_PUBLIC_API_BASE_URL` env var; different for dev/stage/prod | `http://localhost:8080/api/v1` dev; `https://api.gulfretail.ai/v1` prod |
| **Timeout** | 10 seconds default; configurable per-endpoint if needed | `api.get('/health', { timeout: 5000 });` |
| **Cancel tokens** | Not used; rely on abort controller or let requests complete | Remove any `CancelToken` usage from codebase |

---

## 4. GIT & VERSION CONTROL STANDARDS

### 4.1 Commit Message Format

```
<type>: <short description>

[optional body]

Co-Authored-By: Claude Opus 4.5 <noreply@anthropic.com>
```

**Allowed commit types:**
- `feat` — New feature
- `fix` — Bug fix
- `docs` — Documentation changes
- `style` — Formatting, semi-colons, missing semi-colons (no logic change)
- `refactor` — Refactoring, no behavior change
- `test` — Adding missing tests, refactoring test code
- `chore` — Routine maintenance, dependency updates

**Example:**
```
feat: add REST controller for quotation management

Implement QuotationController with CRUD endpoints,
permission annotations, and DTO mapping.

Co-Authored-By: Claude Opus 4.5 <noreply@anthropic.com>
```

### 4.2 Pull Request Description Format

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

### 4.3 Branch Naming Convention

| Branch Type | Naming Pattern | Example |
|-------------|---------------|---------|
| **Feature branch** | `feature/<short-description>` | `feature/quotation-controller`, `feature/tenant-isolation-rls` |
| **Bug fix branch** | `fix/<short-description>` | `fix/cors-configuration`, `fix/quotation-status-bug` |
| **Hotfix branch** | `hotfix/<short-description>` | `hotfix/production-issue-payment` |
| **Release branch** | `release/<version>` | `release/1.0.0`, `release/2.1.3` |
| **Hotfix from release** | `hotfix/<version>→<target>` | `hotfix/1.0.1→main` |
| **Default branch** | `main` (production-ready) | Always deploy from `main` after PR merge |

### 4.4 Pull Request Workflow

1. **Create feature branch** from `main` (or `develop` if using gitflow)
2. **Implement changes** following coding standards above
3. **Write tests** (minimum 80% coverage on affected paths)
4. **Run quality gates**: `mvn checkstyle:check`, `mvn pmd:check`, `mvn spotbugs:check`, `npm run lint`
5. **Push branch** and open PR against `main`
6. **Address review comments** — no `force-push`; create new commits instead
7. **Wait for CI checks** (Flyway migration validation, unit + integration tests, linting, security scans)
8. **Merge PR** via squash or merge commit (never rebase public history)
9. **Delete feature branch** after merge

### 4.5 Code Review Checklist

| ✅ Check | Description |
|----------|-------------|
| **Functional correctness** | Feature works as specified; no regressions in existing functionality |
| **Security** | No new permission escalation vectors; RLS policies enforced; auth flow intact |
| **Performance** | No N+1 query patterns; indexes where needed; pagination on list endpoints |
| **Testing** | Unit tests cover happy path; integration tests with Testcontainers; Mockito mocks where appropriate |
| **Standards** | No forbidden anti-patterns (Common.java, Helper.java, etc.); naming conventions followed |
| **Documentation** | Javadoc on public API; README updated if module structure changed; OpenAPI spec if API changed |
| **RBAC** | Permissions correctly mapped; role-based access works as designed; no missing scope checks |
| **Error handling** | All exceptions mapped to HTTP status codes; consistent error response format |
| **Type safety** (frontend) | TypeScript compilation passes; no `any` types introduced; prop types consistent |
| **Accessibility** (frontend) | `alt` text on images; semantic HTML; color contrast meets WCAG AA; keyboard navigation |
| **Cross-tenant isolation** | All endpoints verify tenant context; no data leakage between tenants; RLS policies functional |

---

## 5. DOCUMENTATION STANDARDS

### 5.1 Javadoc Requirements

| Element | Required? | Example |
|---------|-----------|---------|
| **Class** | Yes, all public classes | `/** * Manages quotation lifecycle operations including creation, acceptance, and reporting. */` |
| **Method** | Yes, all public methods; single-line for simple private methods | `/** * Creates a new quotation for the specified customer and design revision. */` |
| **Field** | No (discouraged); use Lombok `@Getter @Setter` or explicit comments | — |
| **Constructor** | Yes, if class has required args (via `@RequiredArgsConstructor`) | `/** * Constructs quotation service with injected dependencies. */` |
| **Annotation** | Yes, on `@Service`, `@Repository`, `@RestController` classes | `/** * Service layer for quotation business operations. */` |

**Javadoc template:**
```java
/**
 * <summary in present tense, third person>
 * 
 * <optional detailed description of behavior, parameters, return value, exceptions>
 * 
 * @param <parameter-name> description of parameter
 * @return description of return value (if not void)
 * @throws <Exception-Class> <description of when thrown>
 * @see <related-class-or-method>
 */
```

### 5.2 Markdown Documentation Standards

| Convention | Rule | Example |
|------------|------|---------|
| **Headings** | `##` for main sections; `###` for subsections; no `###` without parent `##` | `# Title` / `## Section` / `### Subsection` |
| **Code blocks** | Fenced with ``` language; syntax highlighting enabled | ```java ``` ```typescript ``` ```sql ``` |
| **Tables** | Markdown tables for structured data; consistent formatting | See standards tables in this document |
| **Links** | Relative links within repo; absolute URLs with `https://` protocol | `[QuotationController.java](../backend/retail-platform/src/main/java/...)` |
| **Images** | Not applicable in developer docs; use diagrams as SVG/PlantUML embedded | — |
| **Front matter** | YAML front matter for version, date, status at top of each doc | ```yaml ``` ```yaml ``` |
| **Attribution** | End with `🤖 Generated with [Claude Code](https://claude.com/claude-code)` | Required on all auto-generated documents |
| **Versioning** | `Version: 1.0` at top of each doc; increment on significant changes | `Version: 1.0`, `Version: 1.1` |

### 5.3 Document Metadata Template

```markdown
---
name: {{doc-title-kebab}}
description: {{one-line purpose summary}}
metadata:
  type: developer-document
  version: 1.0
  created: 2026-12-05
  author: Development Team
  status: DRAFT | APPROVED | DEPRECATED
  tags: [java, spring-boot, frontend, typescript, etc.]
---
```

Place at very top of each developer document (after the `---` YAML delimiters).

---

## 6. ENFORCEMENT & TOOLING

### 6.1 Checkstyle Configuration (pom.xml)

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-checkstyle-plugin</artifactId>
    <version>3.3.0</version>
    <configuration>
        <configLocation>checkstyle/checkstyle.xml</configLocation>
        <encoding>UTF-8</encoding>
        <violationSeverity>warning</violationSeverity>
    </configuration>
    <executions>
        <execution>
            <id>checkstyle</id>
            <goals>
                <goal>check</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

**checkstyle.xml key rules:**
- `LineLength` max 120 chars
- `AvoidTabCharacter` — forbid tabs
- `JavadocMethod` — require javadoc on public methods
- `JavadocType` — require javadoc on public types
- `MemberOrder` — enforce: public, protected, private; then static, instance
- `AnnotationBlock` — enforce annotation order: `@Service`, `@RequiredArgsConstructor`, `@Autowired`, etc.
- `Regexp` — forbid anti-pattern class names: `Common`, `Helper`, `Manager`, `Data`, `Utils2`, `NewService`, `TestFinal`, `ABC`
- `Indentation` — 4 spaces

### 6.2 ESLint Configuration (frontend/web-app)

```js
// eslint.config.mjs or .eslintrc.json
module.exports = {
  languageOptions: {
    ecmaVersion: 2022,
    sourceType: 'module',
    strict: true,  // disallow implicit any
  },
  rules: {
    'no-unused-vars': 'error',
    'no-implicit-any': 'error',
    'react-hooks/exhaustive-deps': 'warn',
    'sort-keys': ['warn', 'asc', undefined],
    'prefer-const': 'error',
    'arrow-body-style': ['error', 'as-needed'],
    'computed-property-limit': ['error', 0],  // allow any number of computed props
    'max-len': ['error', { code: 120, ignoreComments: true, ignoreUrls: true, ignoreStrings: 50 }],
    'react/no-unknown-property': 'error',
    'jsx-a11y/alt-text': 'error',
    'jsx-a11y/label-has-associated-control': 'error',
    'jsx-a11y/role-has-associated-label': 'error',
  },
};
```

### 6.3 CI/CD Integration

| Tool | Purpose | Integration Point |
|------|---------|-------------------|
| **Checkstyle** | Java code style enforcement | `mvn verify` → `mvn checkstyle:check` |
| **PMD** | Code analysis (unused code, potential bugs) | `mvn verify` → `mvn pmd:check` |
| **SpotBugs/FindBugs** | Potential bug patterns | `mvn verify` → `mvn spotbugs:check` |
| **ESLint** | JavaScript/TypeScript linting | `npm run lint` in pre-commit hook; CI step |
| **TypeScript** | Type checking | `npx tsc --noEmit` in CI; fail on errors |
| **Security scans** | Dependabot, OWASP dependency-check | Automated PR comments; block merge if critical |
| **Flyway validation** | Migration sanity check | `mvn flyway:info` in CI; fail on missing baselines |
| **Unit tests** | JUnit5 + Mockito coverage | `mvn test`; minimum 80% on critical modules |
| **Integration tests** | Testcontainers suite | `mvn failsafe:integration-test`; required for new modules |

### 6.4 Pre-commit Hook Recommendations

```bash
# .git/hooks/pre-commit (make executable)
#!/bin/bash
# Run checkstyle
mvn checkstyle:check 2>&1 | grep -E '(ERROR|WARNING)' && exit 1 || true

# Run PMD
mvn pmd:check 2>&1 | grep -E '(ERROR|WARNING)' && exit 1 || true

# Run SpotBugs
mvn spotbugs:check 2>&1 | grep -E '(ERROR|WARNING)' && exit 1 || true

# Run ESLint on staged files
npx eslint "src/**/*.{ts,tsx,js,jsx}" 2>&1 | grep -E '(ERROR|WARNING)' && exit 1 || true

# Run TypeScript check on staged files
npx tsc --noEmit 2>&1 | grep -E '(error)' && exit 1 || true

exit 0
```

---

## 7. PRIORITY ENFORCEMENT TIMELINE

| Priority | Item | Owner | Target Version | Status |
|----------|------|-------|----------------|--------|
| **Critical** | Checkstyle plugin configured & `mvn checkstyle:check` passes | Build Lead | 1.1 (next release) | NOT_STARTED |
| **Critical** | ESLint + TypeScript strict mode in CI | Frontend Lead | 1.1 (next release) | NOT_STARTED |
| **High** | Forbidden anti-patterns banned via Checkstyle regex rules | Code Review Lead | 1.1 (next release) | NOT_STARTED |
| **High** | Pre-commit hooks enforced in all contributor workflows | DevOps | 1.1 (next release) | NOT_STARTED |
| **Medium** | Javadoc enforcement on all new public API | Documentation Lead | 1.2 (roadmap) | NOT_STARTED |
| **Medium** | Consistent error response format across all controllers | Backend Lead | 1.2 (roadmap) | NOT_STARTED |
| **Low** | Code review checklist items standardized in PR template | Engineering Mgr | 1.2 (roadmap) | NOT_STARTED |

**Note:** All items marked NOT_STARTED as of 2026-12-05; this document addresses TD-17 from Technical Debt Register.

---

*Generated: 2026-12-05*  
*Version: 1.0*  
*Status: DRAFT — pending review and approval*  
*Addresses: TD-17 (no coding standards) from TECHNICAL_DEBT_REGISTER.md*  
*🤖 Generated with [Claude Code](https://claude.com/claude-code)*  