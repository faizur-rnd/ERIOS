# Module Development Guide — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Status:** DRAFT — pending review and approval  
*Addresses module-specific development standards; mandatory Phase 00 deliverable (9 developer docs required)*  
*Generated as part of Phase 00 audit deliverables*

---

## 1. MODULE ONBOARDING OVERVIEW

Every new module added to the Yasrah Glass platform follows this standardized onboarding process. This guide covers the complete lifecycle from database schema through to frontend integration and testing.

**Module structure pattern** (per TARGET_ARCHITECTURE.md):
```
com.retail.platform.<module-name>/          (Java package)
├─ controller/                              (REST endpoints)
├─ service/                                 (Business logic)
├─ repository/                              (JPA repositories)
├─ dto/                                     (Data transfer objects)
├─ exception/                               (Domain-specific exceptions)
├─ event/                                   (Domain events, outbox pattern)
└─ mapper/                                  (MapStruct mappings)
```

**Frontend module pattern** (per TARGET_ARCHITECTURE.md):
```
frontend/web-app/src/app/<module-name>/     (Next.js App Router)
├─ page.tsx                                 (List/Create page)
├─ components/                              (CRUD component(s))
├─ types/                                   (TypeScript interfaces)
└─ actions/                                 (Zustand actions, if applicable)
```

---

## 2. MODULE DEVELOPMENT WORKFLOW

### 2.1 Step 1: Database Schema (Flyway Migration)

**Required elements in every Vnn__description.sql migration:**

| Element | Requirement | Example |
|---------|-------------|---------|
| **Table creation** | `CREATE TABLE IF NOT EXISTS` | `CREATE TABLE quotations (...)` |
| **PK definition** | `UUID PRIMARY KEY DEFAULT uuid_generate_v4()` | `id UUID PRIMARY KEY DEFAULT uuid_generate_v4()` |
| **Tenant scoping** | `tenant_id UUID NOT NULL` on all business tables | `@Column(name = "tenant_id", nullable = false)` |
| **Soft delete** | `status VARCHAR(20)` with enumerated values | `status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'` |
| **Audit fields** | `created_at`, `updated_at` with triggers | `@Column(name = "created_at", nullable = false, updatable = false)` |
| **Created by / Updated by** | `created_by`, `updated_by` as UUID | `@Column(name = "created_by") private UUID createdBy;` |
| **Indexes** | On foreign keys and frequently queried columns | `@Index(name = "idx_quotations_tenant", columnList = "tenant_id")` |
| **RLS policy** | `USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid)` | See V1__initial_schema.sql pattern |
| **Trigger for updated_at** | `update_updated_at_column()` function execution | `CREATE TRIGGER update_quotations_updated_at BEFORE UPDATE ...` |

**Migration template:**
```sql
-- Vnn__module_name.sql
-- Migration for: <module-name>
-- Applies after: V<n-1>__previous_migration.sql

-- 1. Create table
CREATE TABLE <module_name>s (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    tenant_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID,
    -- domain-specific columns
    <column_definitions>
);

-- 2. Add indexes
CREATE INDEX idx_<module_name>s_tenant ON <module_name>s(tenant_id);
CREATE INDEX idx_<module_name>s_status ON <module_name>s(status);

-- 3. RLS policy (tenant isolation)
CREATE POLICY tenant_isolation ON <module_name>s
USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid);

-- 4. Trigger for updated_at
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER update_<module_name>s_updated_at
BEFORE UPDATE ON <module_name>s
FOR EACH ROW
EXECUTE FUNCTION update_updated_at_column();
```

**Migration numbering:** Follow the DATABASE_MIGRATION_PLAN.md V1→V12 sequence. New modules should request the next available migration number.

---

### 2.2 Step 2: Entity & Repository

**Entity template:**
```java
@Entity
@Table(name = "<module_name>s", indexes = {
    @Index(name = "idx_<module_name>s_tenant", columnList = "tenant_id")
})
@Data // Lombok — entities only
@RequiredArgsConstructor // Lombok — generates constructor from final fields
public class <ModuleName> extends BaseEntity {
    
    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;
    
    @Column(name = "status", length = 20, nullable = false)
    private String status; // ACTIVE, INACTIVE, SUSPENDED, ARCHIVED
    
    // domain-specific fields
    private UUID <fieldName>;
    private BigDecimal <fieldName>;
    private Instant <fieldName>;
    // ... etc
}
```

**Repository template:**
```java
@Repository
public interface <ModuleName>Repository 
    extends JpaRepository<<ModuleName>, UUID>, 
           JpaSpecificationExecutor<<ModuleName>> {
    
    // Standard Spring Data methods are sufficient for CRUD
    
    // Custom queries for common navigation patterns (add as needed)
    
    @Query("SELECT m FROM <ModuleName> m WHERE m.tenantId = :tenantId")
    List<<ModuleName>> findByTenantId(@Param("tenantId") UUID tenantId);
    
    @Query("SELECT m FROM <ModuleName> m WHERE m.status = :status")
    List<<ModuleName>> findByStatus(@Param("status") String status);
    
    // Add more @Query methods as the module's navigation requirements emerge
}
```

**⚠️ Important:** All entities must extend `BaseEntity` which provides `id`, `tenant_id`, `created_at`, `updated_at`, `created_by`, `updated_by` fields and the `update_updated_at_column()` trigger integration.

---

### 2.3 Step 3: Authorization & Permissions

**Permission code definition** (add to V2__permissions_and_roles.sql or subsequent migration):

```sql
-- Add permission entry
INSERT INTO permissions (code, description, scope_type, scope_id)
VALUES ('<module-name>:read', 'Read <module-name> entities', 'TENANT', NULL),
       ('<module-name>:write', 'Write <module-name> entities', 'TENANT', NULL);
```

**Role mapping** (update role definitions in V2__permissions_and_roles.sql or subsequent migration):

```sql
-- Example: OWNER gets all permissions at TENANT scope
INSERT INTO role_permissions (role_id, permission_id, scope_type, scope_id)
SELECT r.id, p.id, 'TENANT', NULL
FROM roles r, permissions p
WHERE r.name = 'OWNER' AND p.code IN ('<module-name>:read', '<module-name>:write');
```

**AuthorizationService integration** (if new permission type):

```java
// AuthorizationService.java — add if new permission scope
public boolean hasPermissionInScope(String permissionCode, ScopeType scopeType, UUID scopeId) {
    // Check role-based permissions
    // Check explicit cross-store permissions
    // Log audit entry
    return ...;
}
```

**Controller annotations** (always add):
```java
@RestController
@RequestMapping("/api/v1/<module-name>")
@RequiredArgsConstructor
public class <ModuleName>Controller {
    
    private final <ModuleName>Service service;
    private final AuthorizationService authService;
    
    @GetMapping
    @PreAuthorize("@authService.hasPermission('<module-name>:read', 'tenant_id', #tenantId)")
    public ResponseEntity<ApiResponse<List<<ModuleName>>Dto>> list(
            @RequestParam(required = false) UUID tenantId) {
        // ...
    }
    
    @PostMapping
    @PreAuthorize("@authService.hasPermission('<module-name>:write', 'tenant_id', #tenantId)")
    public ResponseEntity<ApiResponse<<ModuleName>>Dto> create(
            @RequestBody @Valid <ModuleName>CreateRequest request,
            BindingResult result,
            @RequestParam UUID tenantId) {
        // ...
    }
}
```

---

### 2.4 Step 4: REST Controller

**Controller template** (see detailed examples in PROJECT_DEVELOPER_GUIDE.md §5.1):

```java
@RestController
@RequestMapping("/api/v1/<module-name>")
@RequiredArgsConstructor
public class <ModuleName>Controller {
    
    private final <ModuleName>Service service;
    private final AuthorizationService authService;
    
    // GET /api/v1/<module-name> — list
    @GetMapping
    public ResponseEntity<ApiResponse<List<<ModuleName>>Dto>> list(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(optional = false) String status) {
        // Permission: <module-name>:read + tenant scoping
        // Business logic via service
        // Consistent response format
    }
    
    // GET /api/v1/<module-name>/{id} — get by ID
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<<ModuleName>>Dto> getById(
            @PathVariable UUID id,
            @RequestParam UUID tenantId) {
        // Permission: <module-name>:read + tenant_id scope
        // Return 404 if not found or tenant mismatch
    }
    
    // POST /api/v1/<module-name> — create
    @PostMapping
    public ResponseEntity<ApiResponse<<ModuleName>>Dto> create(
            @RequestBody @Valid <ModuleName>CreateRequest request,
            BindingResult result,
            @RequestParam UUID tenantId) {
        // Permission: <module-name>:write + tenant scoping
        // Validation, business logic, event publishing
    }
    
    // PUT /api/v1/<module-name>/{id} — update
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<<ModuleName>>Dto> update(
            @PathVariable UUID id,
            @RequestBody @Valid <ModuleName>UpdateRequest request,
            BindingResult result,
            @RequestParam UUID tenantId) {
        // Permission: <module-name>:write + scope check
        // Validation, business logic
    }
    
    // DELETE /api/v1/<module-name>/{id} — delete (soft delete via status)
    @DeleteMapping("/{id}")
    @PreAuthorize("@authService.hasPermission('<module-name>:delete', 'tenant_id', #tenantId)")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @RequestParam UUID tenantId) {
        // Soft delete: set status = 'ARCHIVED' or 'INACTIVE'
        // Hard delete only allowed for admin scope
    }
    
    // Module-specific endpoints as needed
    // POST /api/v1/<module-name>/{id}/approve
    // POST /api/v1/<module-name>/{id}/reject
}
```

**Response format** (consistent across all controllers):
```json
{
  "data": { ... },          // Resource data (or null for list/pagination)
  "meta": {
    "totalElements": 100,
    "totalPages": 10,
    "currentPage": 1,
    "pageSize": 10
  },
  "links": {
    "self": "/api/v1/<module-name>?page=1&size=10",
    "first": "/api/v1/<module-name>?page=1&size=10",
    "last": "/api/v1/<module-name>?page=10&size=10",
    "next": "/api/v1/<module-name>?page=2&size=10",
    "prev": null
  }
}
```

**DTO template:**
```java
@Getter @Setter @Builder @AllArgsConstructor @NoArgsConstructor
public class <ModuleName>Dto {
    private UUID id;
    private UUID tenantId;
    private String status;
    private Instant createdAt;
    private Instant updatedAt;
    // domain-specific fields
    private UUID <fieldName>;
    private String <fieldName>;
    private BigDecimal <fieldName>;
    // ... etc
}
```

**Request DTO templates:**
```java
@Getter @Setter @Builder
public class <ModuleName>CreateRequest {
    @NotNull(message = "<field> is required")
    private UUID <fieldFieldName>;
    
    @NotNull(message = "<field> is required")
    private String <fieldName>;
    
    @DecimalMin(value = "0", message = "<field> must be >= 0")
    private BigDecimal <fieldName>;
    
    private String <fieldName>; // optional
    // ... other fields
}

@Getter @Setter @Builder
public class <ModuleName>UpdateRequest {
    private String <fieldName>;
    
    @DecimalMin(value = "0", message = "<field> must be >= 0")
    private BigDecimal <fieldName>;
    
    private String <fieldName>; // optional
    // ... other optional fields
}
```

---

### 2.5 Step 5: Domain Events (Phase 02+)

**Event definition** (in `module-name/event/` package):

```java
// QuotationSent event example
public class QuotationSent implements DomainEvent<Quotation> {
    
    private final UUID eventId;
    private final UUID quotationId;
    private final UUID tenantId;
    private final UUID sentByUserId;
    private final Instant sentAt;
    private final Quotation data;
    private final EventMetadata metadata;
    
    // Constructor, getters, factory method
    
    @Override
    public UUID getAggregateId() {
        return quotationId;
    }
    
    @Override
    public String getEventType() {
        return "quotation-sent";
    }
    
    @Override
    public String getCorrelationId() {
        return metadata.getRequestId();
    }
}
```

**Event publishing** (within service method, using outbox pattern):

```java
@Transactional
public QuotationDto createQuotation(<ModuleName>CreateRequest request, UUID tenantId) {
    // 1. Create entity
    <ModuleName> entity = new <ModuleName>();
    // ... populate fields
    entity.setTenantId(tenantId);
    entity.setStatus("DRAFT");
    <ModuleName> saved = repository.save(entity);
    
    // 2. Publish domain event (insert into outbox table within same transaction)
    QuotationSent event = new QuotationSent(
        UUID.randomUUID(),
        saved.getId(),
        tenantId,
        /* current user from context */,
        Instant.now(),
        saved,
        new EventMetadata(/* request ID */)
    );
    domainEventPublisher.publish(event);
    
    // 3. Return DTO
    return mapToDto(saved);
}
```

**Event consumer** (RabbitMQ listener, separate process or same app):

```java
@RabbitListener(queues = "quotation-events")
@Transactional
public void handleQuotationSent(QuotationSent event) {
    // Idempotent consumer: check for duplicate processing
    if (domainEventProcessor.isAlreadyProcessed(event.getEventId())) {
        return; // Skip duplicate
    }
    
    // Business logic
    Quotation quotation = event.getData();
    // Update status, notify customer, etc.
    
    // Mark as processed
    domainEventProcessor.markProcessed(event.getEventId());
}
```

**Idempotency requirement:** All event consumers must be idempotent — handle duplicate events gracefully (check `already_processed` flag, use idempotent repository operations, etc.).

---

### 2.6 Step 6: Frontend Integration

**1. Add permission code** to `frontend/shared/permissions/permissions.ts` role mappings:

```tsx
// Example: Add to OWNER permissions
OWNER: [
    // ... existing permissions
    'quotations:read', 'quotations:write',
    // ... etc
],

// Example: Add to ADMIN permissions
ADMIN: [
    // ... existing permissions
    'quotations:read', // no write for ADMIN by default
    // ... etc
],
```

**2. Add `can()` check** to dashboard sidebar layout:

```tsx
// In frontend/web-app/src/app/(dashboard)/layout.tsx
<Link
  can="quotations:read"
  href="/quotations"
>
  Quotations
</Link>
```

**3. Create React page** for module's CRUD operations:

```tsx
// frontend/web-app/src/app/quotations/page.tsx
import { useTableData } from 'shared/api-client';
import { usePermissions } from 'shared/permissions';
import { QuotationTable } from 'shared/design-system';

export default function QuotationsPage() {
  const { data, isLoading, error } = useTableData('/api/v1/quotations', {
    tenantId: useTenantId(),
  });
  
  const { can } = usePermissions();
  
  if (isLoading) return <Spinner />;
  if (error) return <ErrorBoundary error={error} />;
  
  return (
    <QuotationTable
      data={data}
      can={can}
      onCreate={() => navigate('/quotations/create')}
      onEdit={(quotation) => navigate(`/quotations/${quotation.id}/edit`)}
      onDelete={(quotation) => deleteQuotation(quotation)}
    />
  );
}
```

**4. Implement Zustand auth store integration** (if module is auth-related):

```tsx
// frontend/shared/auth/auth.ts — extend if new auth-related module
interface AuthState {
  user: User | null;
  token: string | null;
  tenantId: UUID | null;
  isLoading: boolean;
  
  login: (credentials: LoginCredentials) => Promise<void>;
  logout: () => void;
  setTenantId: (tenantId: UUID) => void;
  clearTenantId: () => void;
}
```

**5. Update design system components** to use design tokens (APPROVED_DESIGN_TOKENS.md):

```tsx
// Use design tokens instead of hard-coded values
import { useDesignTokens } from 'shared/design-tokens';

function QuotationCard({ quotation }) {
  const tokens = useDesignTokens();
  
  return (
    <Card
      className={cn(
        'bg-white dark:bg-gray-900',
        'border-border dark:border-gray-700',
        'rounded-md',
        'shadow-sm'
      )}
    >
      <CardHeader className={cn(
        'p-4',
        'text-primary-900 dark:text-gray-100'
      )}>
        <Typography variant="h6" className={cn(
          'font-semibold',
          'tracking-tight'
        )}>Quotation {quotation.id}</Typography>
      </CardHeader>
      // ... etc, using token values for colors, spacing, etc.
    </Card>
  );
}
```

---

### 2.7 Step 7: Testing

**Unit tests** (JUnit5 + Mockito, minimum 80% coverage on critical paths):

```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration
@DirtiesContext(classMode = DirtiesContext.MethodMode.AFTER_METHOD)
public class <ModuleName>ServiceTest {
    
    @Mock
    private <ModuleName>Repository repository;
    
    @Mock
    private AuthorizationService authService;
    
    @InjectMocks
    private <ModuleName>Service service;
    
    @Test
    @TestDescription("Test quotation creation with valid data")
    public void testCreateQuotation_ValidData_Success() {
        // Arrange
        <ModuleName>CreateRequest request = new <ModuleName>CreateRequest();
        request.setCustomerId(UUID.randomUUID());
        request.setDesignRevisionId(UUID.randomUUID());
        
        when(repository.save(any(<ModuleName>.class))).thenAnswer(invocation -> {
            <ModuleName> saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });
        
        when(authService.hasPermission(anyString(), any(), any()))
            .thenReturn(true);
        
        // Act
        <ModuleName>Dto result = service.createQuotation(request, tenantId);
        
        // Assert
        assertThat(result.getId()).isNotNull();
        assertThat(result.getStatus()).isEqualTo("DRAFT");
        assertThat(result.getTenantId()).isEqualTo(tenantId);
    }
    
    @Test
    @TestDescription("Test quotation creation fails without tenant context")
    public void testCreateQuotation_MissingTenant_Fails() {
        // Arrange
        <ModuleName>CreateRequest request = new <ModuleName>CreateRequest();
        
        when(authService.hasPermission(anyString(), any(), any()))
            .thenReturn(false);
        
        // Act & Assert
        assertThatThrownBy(() -> service.createQuotation(request, null))
            .isInstanceOf(SecurityException.class);
    }
}
```

**Integration tests** (Testcontainers, PostgreSQL + Keycloak):

```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration
@Testcontainers
public class <ModuleName>IntegrationTest {
    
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
    private TestEntityManager entityManager;
    
    @Autowired
    private <ModuleName>Service service;
    
    @Test
    @TestDescription("Test quotation creation with tenant isolation")
    public void testQuotationCreationWithTenantIsolation() {
        // Test that quotation is isolated by tenant_id
        // Automatically starts PostgreSQL + Keycloak containers
        // Test cleanup is automatic (containers stopped after test)
    }
}
```

**Mockito best practices:**
- `@Mock` for dependencies; `@InjectMocks` under test
- Use `MockitoAnnotations.openMocks(this)` or `@MockityExtension` (Spring Boot 3.3+)
- Stub only what's necessary; avoid over-mocking
- Verify interactions with `verify(mock).method()` when needed

**Test execution:**
```bash
# Unit tests only
mvn test -Dtest=QuotationServiceTest

# Integration tests with Testcontainers
mvn failsafe:integration-test

# Full test suite (unit + integration)
mvn verify
```

---

### 2.8 Step 8: Documentation

**Update the following documents** (all part of Phase 00 audit deliverables):

1. **EXISTING_ARCHITECTURE.md** — If module is new or significantly changed, add module summary to the architecture overview.

2. **TARGET_ARCHITECTURE.md** — Add module to the 21-module map with:
   - Module name and description
   - Key entities and their relationships
   - API endpoint list
   - Permission codes required
   - Tenant isolation strategy

3. **MODULE_DEPENDENCY_MAP.md** — Add new module to the dependency map:
   - Database dependencies (which tables reference this module's tables)
   - Service dependencies (which other modules' services are consumed)
   - Tenant scoping dependencies (which modules share the same tenant_id)
   - Event dependencies (which event types are published/consumed)

4. **API_CONTRACTS.md** — Add OpenAPI 3.1 specification entry for new endpoints:
   - Paths and methods
   - Request/response DTO schemas
   - Permission annotations
   - Error response schemas
   - Example curl commands

5. **Add module-specific section** to this MODULE_DEVELOPMENT_GUIDE.md if the module has unique requirements not covered by the generic workflow.

---

## 3. MODULE-SPECIFIC GUIDELINES

### 3.1 Quotations Module (already implemented as reference)

**Key characteristics** (per IMPLEMENTATION_GAP_REPORT.md):
- No backend REST controllers existed at time of audit (C-01 through C-17 critical gaps)
- V2 permissions migration not applied (C-12)
- RLS not enforced at application level (C-13)
- AuthorizationService unwired (C-14)

**Current state** (as of Phase 00 completion):
- V1__initial_schema.sql applied (16 tables including quotations)
- V2__permissions_and_roles.sql generated but not active (Flyway baseline-on-migrate)
- No QuotationController, QuotationService, or QuotationRepository exist
- No frontend Quotations page exists
- Permission codes defined but not wired to controllers

**Development sequence** (what needs to be done first):
1. Create V3__core_entities.sql (or add to existing migration) with quotations table
2. Create Quotation entity extending BaseEntity
3. Create QuotationRepository with @Query methods
4. Create QuotationService with business logic
5. Create QuotationController with @PreAuthorize annotations
6. Add permission codes to frontend permissions.ts
7. Create frontend Quotations page
8. Write unit and integration tests
9. Document in all audit deliverables

### 3.2 Designs Module (already implemented as reference)

**Key characteristics**:
- Uses pgvector for `spec_vector` column (similarity search)
- RLS policies enforce tenant isolation
- Design revisions create immutable history (design_revisions table)
- Integrated with quotation flow (design_revision_id FK on quotations)

**Development notes**:
- Ensure pgvector extension is enabled (V1__initial_schema.sql handles this)
- Design revisions should never be updated in-place; create new revision instead
- Use `@EntityGraph` for fetching design + revisions in N+1 query scenarios
- Frontend 3D Studio component consumes design spec vector via AI service embeddings endpoint

### 3.3 Production Module (already implemented as reference)

**Key characteristics**:
- Work centres and machine allocations (V6__mes_production.sql)
- WIP tracking with started_at/actual_completion_date
- Quality inspections with defect/rework logging
- Integration with material reservations (V4__inventory_warehouse.sql)

**Development notes**:
- Material reservations must be created before production starts
- Quality inspections trigger defect logging; defects can trigger rework loops
- Production orders soft-delete via status → ARCHIVED (never hard delete)
- Dispatch module consumes production orders via event-driven architecture

---

## 4. COMMON PITFALLS & HOW TO AVOID THEM

| Pitfall | Root Cause | Prevention |
|---------|-----------|------------|
| **N+1 query problem** | Lazy fetching on @OneToMany/@ManyToOne without @EntityGraph or fetch plan | Use `@EntityGraph` for required associations; enable `spring.jpa.properties.hibernate.use_sql_comments=true` to debug; add `@Fetch(FetchMode.SUBSELECT)` as last resort |
| **Missing RLS policy** | New table created without tenant-isolation policy | Always create RLS policy after table creation; test with multiple tenants; verify `current_setting('app.current_tenant_id')` works |
| **Soft delete not implemented** | DELETE endpoint hard-deletes row | Always use status field (ACTIVE/INACTIVE/ARCHIVED); never `DELETE FROM` in production endpoints; add soft-delete scope to @PreAuthorize expressions |
| **Tenant context not set** | Endpoints run without `app.current_tenant_id` GUC | Always set tenant context in TenantContextFilter or interceptor; add integration test verifying RLS isolation between tenants |
| **Permission scope mismatch** | @PreAuthorize uses wrong scope_type/scope_id | Always verify scope matches the operation; use `AuthorizationService.hasPermission(permission, scopeType, scopeId)`; test with TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT scopes |
| **Event consumer not idempotent** | Duplicate event processing causes data corruption | Always check `already_processed` flag before processing; use idempotent repository operations (INSERT ... ON CONFLICT); add correlation IDs to all events |
| **Flyway migration baseline issue** | New migration not applied because V2 baseline-on-migrate: true | Always run `mvn flyway:baseline` before `mvn flyway:migrate`; for new modules, add baseline step if V1 not yet set; coordinate with DBA for production deployments |
| **DTO/entity field mismatch** | DTO has fields entity doesn't, or vice versa | Use MapStruct for mapping; keep DTO and entity in sync; run `mvn compile` after DTO changes; add MapStruct component tests |
| **Frontend-backend type mismatch** | TypeScript interfaces don't match Java DTOs | Generate TypeScript types from Java DTOs using `jackson-typegenerator` or manual mapping; run `npx tsc --noEmit` CI step; fix errors before merge |

---

## 5. MODULE DEVELOPMENT CHECKLIST

| ✅ Step | Description | Done |
|---------|-------------|------|
| 1 | Flyway migration created with all required elements (table, PK, tenant_id, status, audit fields, indexes, RLS policy, trigger) | |
| 2 | Entity class created extending BaseEntity with Lombok @Data / @RequiredArgsConstructor | |
| 3 | Repository interface created with JpaRepository + JpaSpecificationExecutor + @Query methods | |
| 4 | Permission code defined and mapped in V2/scope role permissions | |
| 5 | AuthorizationService.hasPermission logic added (if new permission type) | |
| 6 | REST controller created with @PreAuthorize annotations and consistent response format | |
| 7 | Endpoint tested via `mvn spring-boot:run` and API client (curl/Postman) | |
| 8 | Frontend can() check added to dashboard sidebar | |
| 9 | Unit tests written (JUnit5 + Mockito, minimum 80% coverage on critical paths) | |
| 10 | Integration tests written (Testcontainers: PostgreSQL + Keycloak) | |
| 11 | `mvn verify` passes without errors (checkstyle + pmd + spotbugs + tests + flyway) | |
| 12 | Documentation updated (EXISTING + TARGET + DEPENDENCY MAP + API CONTRACTS) | |
| 13 | Domain events published (outbox pattern) if module has event-driven dependencies | |
| 14 | Frontend page created with design tokens and permission checks | |
| 15 | All cross-tenant isolation verified (RLS policies functional between test tenants) | |

---

## 6. MIGRATION NUMBERING SEQUENCE

Follow the DATABASE_MIGRATION_PLAN.md V1→V12 sequence. New modules should request the next available migration number.

| Migration | Description | Status |
|-----------|-------------|--------|
| V1__initial_schema.sql | 16 tables, RLS functions, pgvector, baseline applied | ✅ APPLIED |
| V2__permissions_and_roles.sql | Permissions catalog, roles, role_permissions, user_roles, cross_store_permissions | ⚠️ GENERATED BUT NOT ACTIVE (baseline-on-migrate: true) |
| V3__core_entities.sql | designs, design_revisions, boqs, cost_estimates, quotations, contracts, sales_orders | ⬜ PENDING (next new module) |
| V4__inventory_warehouse.sql | warehouses, storage_locations, stock_ledger, material_reservations, lot_batches, inventory_transactions | ⬜ PENDING |
| V5__erp_finance.sql | invoices, payments, bank_reconciliations, general_ledger_entries, tax_reports | ⬜ PENDING |
| V6__mes_production.sql | production_orders, work_centres, machine_allocations, wip, quality_inspections, defects, reworks | ⬜ PENDING |
| V7__logistics_dispatch.sql | dispatches, packing_lists, qr_identifications, delivery_schedules, vehicles, transporters, proof_of_deliveries | ⬜ PENDING |
| V8__installation_warranty.sql | installations, technician_assignments, installation_checklists, customer_acceptances, project_handovers, warranties, service_tickets, maintenance_schedules | ⬜ PENDING |
| V9__reporting_analytics.sql | reports, dashboards, exports | ⬜ PENDING |
| V10__workflow_approval.sql | workflows, approval_chains, approvals, rejections, resubmissions | ⬜ PENDING |
| V11__notifications_docs.sql | notifications, documents, versions, attachments | ⬜ PENDING |
| V12__final_tuning.sql | GIN/BRIN indexes, function-based indexes, ANALYZE, RLS policy verification | ⬜ PENDING |

**⚠️ Critical:** V2__permissions_and_roles.sql must be manually applied after baseline is set. See DATABASE_MIGRATION_PLAN.md §4 for execution instructions.

---

## 7. RELATED DELIVERABLES

This guide is part of the Phase 00 audit deliverables suite. Refer to these documents for complete context:

1. **EXISTING_ARCHITECTURE.md** — Current state documentation (28 pages, COMPLETED)
2. **TARGET_ARCHITECTURE.md** — Target state specification (CREATED)
3. **MODULE_DEPENDENCY_MAP.md** — Module interdependency map (CREATED)
4. **IMPLEMENTATION_GAP_REPORT.md** — 87 gap analysis (CREATED)
5. **TECHNICAL_DEBT_REGISTER.md** — 40 debt items, TD-17 addressed by this guide + CODING_STANDARDS.md + NAMING_CONVENTIONS.md
6. **ARCHITECTURE_DECISION_RECORDS.md** — 30 architectural decisions (CREATED)
7. **DATABASE_MIGRATION_PLAN.md** — 12-step migration V1→V12 (CREATED)
8. **PROJECT_DEVELOPER_GUIDE.md** — Project onboarding and environment setup (CREATED)
9. **CODING_STANDARDS.md** — Java/TypeScript/Python coding standards (CREATED)
10. **NAMING_CONVENTIONS.md** — Forbidden class/variable names and patterns (CREATED)

---

*Generated: 2026-12-05*  
*Version: 1.0*  
*Status: DRAFT — pending review and approval*  
*Addresses: Module development standards for new contributors; supports TD-17 remediation from TECHNICAL_DEBT_REGISTER.md*  
*Should be read in conjunction with: PROJECT_DEVELOPER_GUIDE.md, CODING_STANDARDS.md, NAMING_CONVENTIONS.md, DATABASE_MIGRATION_PLAN.md*  
*🤖 Generated with [Claude Code](https://claude.com/claude-code)*  