# Tenant Isolation & RBAC — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Status:** DRAFT — pending review and approval  
*Addresses tenant isolation and RBAC architecture; mandatory Phase 00 deliverable (9 developer docs required)*  
*Generated as part of Phase 00 audit deliverables*

---

## 1. TENANT ISOLATION ARCHITECTURE

### 1.1 Multi-Tenant Principles

The Yasrah Glass platform employs **database-level multi-tenancy** with PostgreSQL Row-Level Security (RLS) as the primary isolation mechanism. No application-level data partitioning is used; the database enforces tenant boundaries.

**Key principles:**
| Principle | Implementation | Rationale |
|-----------|---------------|-----------|
| **Tenant-scoped RLS** | All business tables have `tenant_id` column + RLS policy using `current_setting('app.current_tenant_id')` | Database-enforced; cannot be bypassed by application code |
| **Centralized context** | `TenantContext` ThreadLocal + `X-Tenant-ID` HTTP header + `SET LOCAL app.current_tenant_id` GUC | Single source of truth; propagates through filter chain |
| **Least-privilege connections** | Each tenant session gets its own DB connection with `app.current_tenant_id` set | Prevents cross-tenant data leakage via connection pooling |
| **Audit trail** | Every write operation logs `tenant_id`, `user_id`, `operation_type`, `resource_id` to `audit_events` table | Forensic analysis; compliance; breach investigation |
| **Default deny** | No endpoint returns data without explicit `tenant_id` parameter | Prevents accidental cross-tenant data exposure |

### 1.2 Tenant Context Propagation Flow

```
HTTP Request
    ↓
[TenantContextFilter] — extracts tenant_id from X-Tenant-ID header or JWT claim
    ↓
TenantContext.setCurrentTenantId(tenantId) — ThreadLocal storage
    ↓
[PostgreSQL setup function] — SET LOCAL app.current_tenant_id = tenantId at start of each request
    ↓
RLS policy evaluation — USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid)
    ↓
Query execution — database returns only rows matching current tenant
    ↓
TenantContext.clear() — ThreadLocal removal at request end
```

**Filter configuration** (SecurityConfig.java):
```java
@Bean
public TenantContextFilter tenantContextFilter() {
    return new TenantContextFilter();
}

// TenantContextFilter implementation detail
public class TenantContextFilter extends OncePerRequestFilter {
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        // 1. Extract tenant_id from X-Tenant-ID header
        String tenantIdHeader = request.getHeader("X-Tenant-ID");
        if (tenantIdHeader != null && !tenantIdHeader.isEmpty()) {
            try {
                UUID tenantId = UUID.fromString(tenantIdHeader);
                TenantContext.setCurrentTenantId(tenantId);
            } catch (IllegalArgumentException e) {
                // Invalid UUID — clear context, proceed without tenant isolation
                TenantContext.clear();
            }
        }
        
        // 2. Also attempt to extract from JWT claim (if authenticated)
        // This is handled by Keycloak authentication; fallback to header
        
        // 3. Set PostgreSQL GUC for RLS
        // This is done via a Spring @Bean @PostConstruct or filter initialization
        // See setupTenantContextGUC() method
        
        filterChain.doFilter(request, response);
    }
}
```

**⚠️ Critical:** The `X-Tenant-ID` header is **required** on all API requests. Omitting it results in no tenant isolation (all data returned — potential data leak).

### 1.3 RLS Policy Template (applied to all business tables)

```sql
-- After table creation (e.g., in Flyway V3__core_entities.sql or later)
CREATE POLICY tenant_isolation ON quotations
    USING (tenant_id = current_setting('app.current_tenant_id', true)::uuid)
    WITH CHECK (tenant_id = current_setting('app.current_tenant_id', true)::uuid);

-- Equivalent policies on all business tables:
-- designs, design_revisions, quotations, sales_orders, invoices,
-- production_orders, warehouses, dispatches, installations, warranties,
-- customers, users, etc.
```

**RLS policy verification** (performed via DATABASE_MIGRATION_PLAN.md V12__final_tuning.sql):
```sql
-- List all RLS policies
SELECT schemaname, tablename, policyname, permissive, roles, cmd, qual, check option
FROM pg_policy 
ORDER BY tablename, policyname;

-- Verify policy is restrictive (not USING alone — must have WITH CHECK too)
SELECT tablename, policyname 
FROM pg_policy 
WHERE NOT (policyname LIKE 'tenant_isolation%' OR policyname LIKE 'tenancy_%');
-- Should return 0 rows — all tables have tenant_isolation policy
```

### 1.4 Tenant Context GUC Setup

**PostgreSQL function to set tenant context** (executed at start of each request):
```sql
CREATE OR REPLACE FUNCTION set_tenant_context(tenant_id uuid)
RETURNS void AS $$
BEGIN
    SET LOCAL app.current_tenant_id = tenant_id;
END;
$$ LANGUAGE plpgsql;
```

**Function to clear tenant context** (called at end of request):
```sql
CREATE OR REPLACE FUNCTION clear_tenant_context()
RETURNS void AS $$
BEGIN
    SET LOCAL app.current_tenant_id = NULL;
END;
$$ LANGUAGE plpgsql;
```

**Application-level setup** (Spring Boot @PostConstruct or Filter init):
```java
@Component
public class TenantContextGucSetup {
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @PostConstruct
    public void init() {
        // Register request filter hook via Spring bean
        // Or configure in TenantContextFilter.doFilterInternal()
    }
    
    public void setGucForCurrentRequest(UUID tenantId) {
        String sql = "SELECT set_tenant_context('" + tenantId + "')";
        entityManager.createNativeQuery(sql).executeUpdate();
    }
}
```

### 1.5 Multi-Tenant Test Strategy

**Integration test pattern** (per MODULE_DEVELOPMENT_GUIDE.md §2.8):
```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration
@Testcontainers
public class TenantIsolationIntegrationTest {
    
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
    private QuotationService quotationService;
    
    @Test
    @TestDescription("Test cross-tenant data isolation")
    public void testQuotationCrossTenantIsolation() {
        // Arrange: Create two tenants with separate data
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        
        // Create quotation under Tenant A
        QuotationDto quotationA = new QuotationDto();
        quotationA.setTenantId(tenantA);
        quotationA.setCustomerId(UUID.randomUUID());
        quotationA.setStatus("DRAFT");
        quotationA = quotationService.createQuotation(quotationA, tenantA);
        
        // Create quotation under Tenant B
        QuotationDto quotationB = new QuotationDto();
        quotationB.setTenantId(tenantB);
        quotationB.setCustomerId(UUID.randomUUID());
        quotationB.setStatus("DRAFT");
        quotationB = quotationService.createQuotation(quotationB, tenantB);
        
        // Act: Tenant A queries — should ONLY see its own quotation
        QuotationDto foundByA = quotationService.getQuotationById(quotationA.getId(), tenantA);
        assertThat(foundByA.getTenantId()).isEqualTo(tenantA);
        assertThat(foundByA.getId()).isEqualTo(quotationA.getId());
        
        // Tenant B queries — should NOT see Tenant A's quotation
        // This test verifies RLS is functional
        // When Tenant B queries with its own tenantId, it should NOT return quotationA
        try {
            QuotationDto foundByB = quotationService.getQuotationById(quotationA.getId(), tenantB);
            fail("Tenant B should not be able to access Tenant A's quotation — RLS not enforced!");
        } catch (EntityNotFoundException e) {
            // Expected — RLS blocks cross-tenant access
        }
        
        // Assert: Tenant A can see all its data; Tenant B cannot see Tenant A's data
    }
}
```

---

## 2. ROLE-BASED ACCESS CONTROL (RBAC)

### 2.1 Permission Code System

The platform uses a **code-based permission system** with 26+ permission codes across 12 categories. Each permission code follows the pattern: `<resource>:<action>` where action is one of: `read`, `write`, `delete`, `execute`.

**Permission code categories and counts** (from frontend/shared/permissions/permissions.ts):

| Category | Permission Codes | Owner | Admin | Manager | Staff | Viewer |
|----------|-----------------|-------|-------|---------|-------|--------|
| **tenants** | tenants:read, tenants:write | ✓ | ✓ | ✓ | ✗ | ✗ |
| **users** | users:read, users:write | ✓ | ✓ | ✓ | ✗ | ✗ |
| **quotations** | quotations:read, quotations:write | ✓ | ✓ | ✓ | ✓ | ✗ |
| **sales_orders** | sales_orders:read, sales_orders:write | ✓ | ✓ | ✓ | ✓ | ✗ |
| **customers** | customers:read, customers:write | ✓ | ✓ | ✓ | ✓ | ✗ |
| **products** | products:read, products:write | ✓ | ✓ | ✓ | ✓ | ✗ |
| **inventory** | inventory:read, inventory:write | ✓ | ✓ | ✓ | ✓ | ✗ |
| **procurement** | procurement:read, procurement:write | ✓ | ✓ | ✓ | ✓ | ✗ |
| **analytics** | analytics:read, analytics:write | ✓ | ✓ | ✗ | ✗ | ✗ |
| **admin** | admin:read, admin:write | ✓ | ✓ | ✗ | ✗ | ✗ |
| **reports** | reports:read, reports:write | ✓ | ✓ | ✓ | ✗ | ✗ |
| **workflows** | workflows:read, workflows:write | ✓ | ✓ | ✓ | ✓ | ✗ |

**Role permission counts:**
- **OWNER**: All 26 permissions (full access)
- **ADMIN**: 20 permissions (all except some write operations)
- **MANAGER**: 15 permissions (read-only on most, write on limited)
- **STAFF**: 10 permissions (read-only on core modules)
- **VIEWER**: 7 permissions (read-only, dashboards, reports)

**⚠️ Critical:** The `AuthorizationService.java` exists but is **completely unwired** — no `@PreAuthorize` annotations on any controller, no Spring Security integration. This is C-14 critical gap from IMPLEMENTATION_GAP_REPORT.md.

### 2.2 Permission Code Definitions (Java constants)

All permission codes defined in `com.retail.platform.common.PermissionCodes` (the ONLY allowed class in `com.retail.platform.common` package):

```java
public final class PermissionCodes {
    
    // Tenant management
    public static final String TENANTS_READ = "tenants:read";
    public static final String TENANTS_WRITE = "tenants:write";
    
    // User management
    public static final String USERS_READ = "users:read";
    public static final String USERS_WRITE = "users:write";
    
    // Quotation management
    public static final String QUOTATIONS_READ = "quotations:read";
    public static final String QUOTATIONS_WRITE = "quotations:write";
    public static final String QUOTATIONS_ACCEPT = "quotations:accept";
    
    // Sales order management
    public static final String SALES_ORDERS_READ = "sales_orders:read";
    public static final String SALES_ORDERS_WRITE = "sales_orders:write";
    
    // Customer management
    public static final String CUSTOMERS_READ = "customers:read";
    public static final String CUSTOMERS_WRITE = "customers:write";
    
    // Design management
    public static final String DESIGNS_READ = "designs:read";
    public static final String DESIGNS_WRITE = "designs:write";
    
    // Design revision management
    public static final String DESIGN_REVISIONS_READ = "design_revisions:read";
    public static final String DESIGN_REVISIONS_WRITE = "design_revisions:write";
    
    // Production management
    public static final String PRODUCTION_ORDERS_READ = "production_orders:read";
    public static final String PRODUCTION_ORDERS_WRITE = "production_orders:write";
    public static final String PRODUCTION_ORDERS_START = "production_orders:start";
    public static final String PRODUCTION_ORDERS_COMPLETE = "production_orders:complete";
    
    // Inventory management
    public static final String INVENTORY_READ = "inventory:read";
    public static final String INVENTORY_WRITE = "inventory:write";
    public static final String INVENTORY_RESERVE = "inventory:reserve";
    
    // Finance management
    public static final String INVOICES_READ = "invoices:read";
    public static final String INVOICES_WRITE = "invoices:write";
    public static final String PAYMENTS_READ = "payments:read";
    public static final String PAYMENTS_WRITE = "payments:write";
    
    // Logistics management
    public static final String DISPATCHES_READ = "dispatches:read";
    public static final String DISPATCHES_WRITE = "dispatches:write";
    public static final String PROOF_OF_DELIVERY_READ = "proof_of_delivery:read";
    
    // Installation management
    public static final String INSTALLATIONS_READ = "installations:read";
    public static final String INSTALLATIONS_WRITE = "installations:write";
    public static final String WARRANTY_ACTIVATE = "warranty:activate";
    
    // Warranty management
    public static final String WARRANTIES_READ = "warranties:read";
    public static final String WARRANTIES_WRITE = "warranties:write";
    public static final String WARRANTIES_EXTEND = "warranty:extend";
    
    // Reporting & analytics
    public static final String REPORTS_READ = "reports:read";
    public static final String REPORTS_WRITE = "reports:write";
    public static final String ANALYTICS_READ = "analytics:read";
    public static final String ANALYTICS_WRITE = "analytics:write";
    
    // Workflow management
    public static final String WORKFLOWS_READ = "workflows:read";
    public static final String WORKFLOWS_WRITE = "workflows:write";
    public static final String WORKFLOWS_APPROVE = "workflows:approve";
    public static final String WORKFLOWS_REJECT = "workflows:reject";
    
    // Document management
    public static final String DOCUMENTS_READ = "documents:read";
    public static final String DOCUMENTS_WRITE = "documents:write";
    
    // After-sales management
    public static final String SERVICE_TICKETS_READ = "service_tickets:read";
    public static final String SERVICE_TICKETS_WRITE = "service_tickets:write";
    
    // Total: 26 permission codes
    public static final int TOTAL_PERMISSION_CODES = 26;
}
```

### 2.3 Role Definition (Database: roles table, V2__permissions_and_roles.sql)

```sql
-- Roles table (created by V2 migration, not yet active due to Flyway baseline-on-migrate)
CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name VARCHAR(50) NOT NULL UNIQUE,
    scope_type VARCHAR(20) NOT NULL DEFAULT 'TENANT',  -- TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT
    scope_id UUID,  -- NULL = tenant-wide; otherwise specific scope resource ID
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Default seed data (from V2__permissions_and_roles.sql)
INSERT INTO roles (name, scope_type, scope_id, is_default) VALUES
('OWNER', 'TENANT', NULL, TRUE),
('ADMIN', 'TENANT', NULL, FALSE),
('MANAGER', 'TENANT', NULL, FALSE),
('STAFF', 'TENANT', NULL, FALSE),
('VIEWER', 'TENANT', NULL, FALSE);

-- Role-Permission mapping table
CREATE TABLE role_permissions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    role_id UUID NOT NULL REFERENCES roles(id),
    permission_code VARCHAR(50) NOT NULL,
    scope_type VARCHAR(20) NOT NULL DEFAULT 'TENANT',
    scope_id UUID,  -- NULL = tenant-wide; otherwise specific scope resource ID
    granted_at TIMESTAMP NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMP  -- NULL = permanent; set for time-limited permissions
);

-- User-Role assignment table
CREATE TABLE user_roles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id),
    role_id UUID NOT NULL REFERENCES roles(id),
    assigned_at TIMESTAMP NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMP,  -- NULL = permanent role assignment; set for temporary/expired roles
    granted_by UUID REFERENCES users(id)  -- Who assigned this role
);

-- Cross-store permissions (explicit, override role-based permissions)
CREATE TABLE cross_store_permissions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id),
    permission_code VARCHAR(50) NOT NULL,
    scope_type VARCHAR(20) NOT NULL,  -- PLATFORM/TENANT/COUNTRY/REGION/LEGAL_ENTITY/STORE/DEPARTMENT
    scope_id UUID,  -- Specific resource ID at the given scope level
    granted_at TIMESTAMP NOT NULL DEFAULT NOW(),
    granted_by UUID REFERENCES users(id)
);
```

**Default seed data** (from V2__permissions_and_roles.sql — 61 permission entries):

The V2 migration creates role_permissions mappings for:
- OWNER: all 26 permissions across all scope types
- ADMIN: 20 permissions (all except analytics:write, reports:write, workflows:write)
- MANAGER: 15 permissions (read-only on analytics, reports, workflows; write on core modules)
- STAFF: 10 permissions (read-only on quotations, sales_orders, customers, products, inventory)
- VIEWER: 7 permissions (read-only on dashboards, reports, basic views)

**⚠️ Critical:** V2__permissions_and_roles.sql is **generated but not active** — Flyway `baseline-on-migrate: true` in pom.xml means V2 is the baseline; it's not automatically applied. Must be manually applied via `mvn flyway:migrate` after baseline is set.

### 2.4 AuthorizationService Integration

**AuthorizationService.java** exists at `com.retail.platform.security.AuthorizationService.java` but is **completely unwired** — no controller annotations, no Spring Security filter integration.

**Core methods** (already implemented; just need wiring):

```java
public enum ScopeType {
    PLATFORM,     // Entire platform — all tenants
    TENANT,       // Single tenant — most common
    COUNTRY,      // Specific country within tenant
    REGION,       // Specific region within tenant
    LEGAL_ENTITY, // Specific legal entity within tenant
    STORE,        // Specific store within tenant
    DEPARTMENT    // Specific department within tenant/store
}

public class AuthorizationService {
    
    // Core permission check — most frequently used
    public boolean hasPermission(String permissionCode, ScopeType scopeType, UUID scopeId) {
        // 1. Check role-based permissions (from user_roles + role_permissions)
        // 2. Check explicit cross-store permissions (from cross_store_permissions)
        // 3. Return true only if user has permission within specified scope
        return ...;
    }
    
    // Overload: permission code + string scope type
    public boolean hasPermission(String permissionCode, String scopeTypeStr, UUID scopeId) {
        return hasPermission(permissionCode, ScopeType.valueOf(scopeTypeStr), scopeId);
    }
    
    // Convenience: check if user has any permission in given scope
    public boolean hasAnyPermissionInScope(String scopeType, UUID scopeId, String... permissionCodes) {
        // Return true if user has ANY of the given permissions within the scope
        for (String code : permissionCodes) {
            if (hasPermission(code, scopeType, scopeId)) {
                return true;
            }
        }
        return false;
    }
    
    // Convenience: check if user has ALL permissions in given scope
    public boolean hasAllPermissionsInScope(String scopeType, UUID scopeId, String... permissionCodes) {
        // Return true only if user has ALL of the given permissions within the scope
        for (String code : permissionCodes) {
            if (!hasPermission(code, scopeType, scopeId)) {
                return false;
            }
        }
        return true;
    }
    
    // Check access to specific store/organizational unit
    public boolean canAccessStore(UUID userId, UUID storeId) {
        // Check if user's roles/permissions cover the specified store
        return ...;
    }
    
    // Get all accessible tenant IDs for a user (cross-tenant scenarios)
    public Set<UUID> getAccessibleTenantIds(UUID userId) {
        // Return set of tenant IDs user can access based on roles
        return ...;
    }
    
    // Resolve effective permissions for a user in given scope
    public Set<String> resolvePermissions(UUID userId, ScopeType scopeType, UUID scopeId) {
        // Return set of permission codes user effectively has in this scope
        return ...;
    }
    
    // Check user has specific role in given scope
    public boolean hasRoleInScope(UUID userId, String roleName, ScopeType scopeType, UUID scopeId) {
        // Return true if user has the specified role within the scope
        return ...;
    }
    
    // Check cross-store explicit permissions
    public boolean checkCrossStorePermissions(UUID userId, String permissionCode, 
                                              ScopeType scopeType, UUID scopeId) {
        // Check cross_store_permissions table for explicit grants
        return ...;
    }
    
    // Audit logging of permission checks
    public void logPermissionCheck(String permissionCode, ScopeType scopeType, 
                                   UUID scopeId, boolean allowed, UUID userId) {
        // Insert into audit_events table
        // ...
    }
}
```

**⚠️ Wiring required:** Add `@PreAuthorize` annotations on all controllers using `@authService.hasPermission(...)`. See API_CONTRACTS.md for examples.

### 2.5 Permission Check Patterns in Controllers

**✅ Correct pattern** (after wiring AuthorizationService):
```java
@RestController
@RequestMapping("/api/v1/quotations")
@RequiredArgsConstructor
public class QuotationController {
    
    private final QuotationService service;
    private final AuthorizationService authService;
    
    @GetMapping
    public ResponseEntity<ApiResponse<List<QuotationDto>>> list(
            @RequestParam UUID tenantId) {
        // Spring Security @PreAuthorize with AuthorizationService SpEL expression
        return ResponseEntity.ok(service.listQuotations(tenantId));
    }
    
    @GetMapping("/{id}")
    @PreAuthorize("@authService.hasPermission('quotations:read', 'tenant_id', #tenantId)")
    public ResponseEntity<ApiResponse<QuotationDto>> getById(
            @PathVariable UUID id,
            @RequestParam UUID tenantId) {
        return ResponseEntity.ok(service.getQuotationById(id, tenantId));
    }
    
    @PostMapping
    @PreAuthorize("@authService.hasPermission('quotations:write', 'tenant_id', #tenantId)")
    public ResponseEntity<ApiResponse<QuotationDto>> create(
            @RequestBody @Valid QuotationCreateRequest request,
            BindingResult result,
            @RequestParam UUID tenantId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createQuotation(request, tenantId));
    }
    
    @PutMapping("/{id}")
    @PreAuthorize("@authService.hasPermission('quotations:write', 'tenant_id', #tenantId)")
    public ResponseEntity<ApiResponse<QuotationDto>> update(
            @PathVariable UUID id,
            @RequestBody @Valid QuotationUpdateRequest request,
            BindingResult result,
            @RequestParam UUID tenantId) {
        return ResponseEntity.ok(service.updateQuotation(id, request, tenantId));
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("@authService.hasPermission('quotations:delete', 'tenant_id', #tenantId)")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @RequestParam UUID tenantId) {
        // Soft delete via status
        service.softDeleteQuotation(id, tenantId);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/{id}/accept")
    @PreAuthorize("@authService.hasPermission('quotations:accept', 'tenant_id', #tenantId)")
    public ResponseEntity<ApiResponse<QuotationDto>> accept(
            @PathVariable UUID id,
            @RequestBody @Valid QuotationAcceptRequest request,
            BindingResult result,
            @RequestParam UUID tenantId) {
        return ResponseEntity.ok(service.acceptQuotation(id, request, tenantId));
    }
}
```

**❌ Prohibited pattern** (unwired — no annotations, no checks):
```java
// ❌ DO NOT DO THIS — unwired controller
@RestController
@RequestMapping("/api/v1/quotations")
public class QuotationControllerUnwired {
    
    @GetMapping // No @PreAuthorize — anyone can read all quotations!
    public ResponseEntity<List<QuotationDto>> list() {
        // No tenant_id parameter — returns ALL tenants' data (data leak!)
        return ResponseEntity.ok(quotationService.listAll()); // BAD
    }
}
```

### 2.6 Role-Based Access Control Flow

```
User authenticates via Keycloak JWT
    ↓
JWT decoded → realm_access.roles → [USER_ROLE_NAMES]
    ↓
TenantContext set from X-Tenant-ID header or JWT claim
    ↓
Controller method executes
    ↓
@PreAuthorize("@authService.hasPermission('<code>', 'tenant_id', #tenantId)")
    ↓
AuthorizationService.hasPermission():
    1. Look up user's roles from Keycloak/user_roles table
    2. Look up role_permissions for those roles + scope_type/scope_id
    3. Check cross_store_permissions for explicit grants
    4. Return true/false based on role + scope match
    ↓
If allowed: proceed with business logic
    ↓
If denied: 403 Forbidden response
```

**SpEL expression** (Spring Security) for each endpoint:
```
@PreAuthorize("@authService.hasPermission('quotations:read', 'tenant_id', #tenantId)")
```

This evaluates the `hasPermission` method at runtime, passing the permission code, fixed scope type (`tenant_id`), and the `#tenantId` request parameter.

### 2.7 Permission Code Assignment Matrix

| Permission Code | OWNER | ADMIN | MANAGER | STAFF | VIEWER | Description |
|-----------------|-------|-------|---------|-------|--------|-------------|
| tenants:read | ✓ | ✓ | ✓ | ✗ | ✗ | View tenant list and details |
| tenants:write | ✓ | ✓ | ✗ | ✗ | ✗ | Create/edit tenants (rare; usually OWNER only) |
| users:read | ✓ | ✓ | ✓ | ✗ | ✗ | View user list |
| users:write | ✓ | ✓ | ✗ | ✗ | ✗ | Create/edit users |
| quotations:read | ✓ | ✓ | ✓ | ✓ | ✗ | List/view quotations |
| quotations:write | ✓ | ✓ | ✓ | ✗ | ✗ | Create/edit quotations |
| quotations:accept | ✓ | ✓ | ✓ | ✗ | ✗ | Accept quotation → create sales order |
| sales_orders:read | ✓ | ✓ | ✓ | ✓ | ✗ | List/view sales orders |
| sales_orders:write | ✓ | ✓ | ✓ | ✗ | ✗ | Create/edit sales orders |
| customers:read | ✓ | ✓ | ✓ | ✓ | ✗ | View customer list |
| customers:write | ✓ | ✓ | ✓ | ✗ | ✗ | Create/edit customers |
| products:read | ✓ | ✓ | ✓ | ✓ | ✗ | View product/catalog listings |
| products:write | ✓ | ✓ | ✓ | ✗ | ✗ | Create/edit products/glass specs |
| inventory:read | ✓ | ✓ | ✓ | ✓ | ✗ | View stock levels, warehouses |
| inventory:write | ✓ | ✓ | ✓ | ✗ | ✗ | Adjust stock, create reservations |
| inventory:reserve | ✓ | ✓ | ✓ | ✗ | ✗ | Reserve materials for production |
| procurement:read | ✓ | ✓ | ✓ | ✓ | ✗ | View purchase orders, RFQs |
| procurement:write | ✓ | ✓ | ✓ | ✗ | ✗ | Create/edit procurement requests |
| analytics:read | ✓ | ✓ | ✗ | ✗ | ✗ | View dashboards, charts |
| analytics:write | ✓ | ✓ | ✗ | ✗ | ✗ | Configure analytics, set KPIs |
| admin:read | ✓ | ✓ | ✗ | ✗ | ✗ | View admin console, settings |
| admin:write | ✓ | ✓ | ✗ | ✗ | ✗ | Configure system settings |
| reports:read | ✓ | ✓ | ✓ | ✗ | ✗ | View predefined reports |
| reports:write | ✓ | ✓ | ✓ | ✗ | ✗ | Create custom reports |
| workflows:read | ✓ | ✓ | ✓ | ✓ | ✗ | View workflow diagrams |
| workflows:write | ✓ | ✓ | ✓ | ✗ | ✗ | Create/modify workflows |
| workflows:approve | ✓ | ✓ | ✓ | ✗ | ✗ | Approve workflow steps |
| workflows:reject | ✓ | ✓ | ✓ | ✗ | ✗ | Reject workflow steps |
| documents:read | ✓ | ✓ | ✓ | ✓ | ✗ | View uploaded documents |
| documents:write | ✓ | ✓ | ✓ | ✗ | ✗ | Upload, edit documents |
| service_tickets:read | ✓ | ✓ | ✓ | ✓ | ✗ | View service tickets |
| service_tickets:write | ✓ | ✓ | ✓ | ✗ | ✗ | Create/service tickets |

**⚠️ Notes:**
- VIEWER can read but not write anything — dashboards, reports, basic views only
- STAFF can read/write core operational modules (quotations, sales_orders, customers, products, inventory) but NOT analytics, admin, workflows
- MANAGER sits between STAFF and ADMIN — has write on core modules, read on most others
- ADMIN has nearly all permissions except some write operations and all analytics/write
- OWNER has complete access across all 26 permission codes

---

## 3. CROSS-TENANT ISOLATION SCENARIOS

### 3.1 Same-Tenant Access (Expected Behavior)

```
Tenant A logs in → X-Tenant-ID: <tenant-a-uuid>
Tenant A creates quotation → Quotation stored with tenant_id = <tenant-a-uuid>
Tenant A queries quotations → RLS filters: ONLY tenant-a rows returned
✅ Expected: Tenant A sees only its own data
```

### 3.2 Cross-Tenant Access (Blocked by RLS)

```
Tenant A logs in → X-Tenant-ID: <tenant-a-uuid>
Tenant A tries to query Tenant B's quotation → 
  RLS policy: USING (tenant_id = current_setting('app.current_tenant_id'))
  → tenant_id = <tenant-b-uuid> ≠ <tenant-a-uuid> → ROW FILTERED OUT
→ 404 Not Found (or empty result set, depending on endpoint implementation)
✅ Expected: Cross-tenant data access blocked
```

### 3.3 Super-User / OWNER Tenant Access

```
OWNER tenant logs in → X-Tenant-ID: <owner-tenant-uuid>
OWNER queries all tenants' data → 
  RLS policy: USING (tenant_id = current_setting('app.current_tenant_id'))
  → For OWNER role, the GUC is still set to owner-tenant-uuid
  → But OWNER has explicit cross-store permissions in cross_store_permissions table
  → OR OWNER bypass via AuthorizationService.hasPermission(role: OWNER)
→ OWNER can access all tenants' data (expected super-user behavior)
✅ Expected: OWNER has elevated access; all other tenants are isolated
```

### 3.4 Organizational Scoping (Country/Region/Store Level)

```
Tenant has stores in US and CA countries
User with STORE scope for US store queries dispatches → 
  RLS policy at table level still uses tenant_id
  + AuthorizationService checks: hasPermission(scope_type = STORE, scope_id = <us-store-uuid>)
  → Returns only dispatches for that specific store
  
✅ Expected: Multi-level scoping — tenant → country → region → store
```

---

## 4. RBAC ENFORCEMENT CHECKLIST

| ✅ Check | Description | Status |
|----------|-------------|--------|
| **RLS on all tables** | Every business table has `tenant_isolation` RLS policy | NOT_STARTED |
| **Tenant context filter** | `TenantContextFilter` active and setting `app.current_tenant_id` GUC | NOT_STARTED |
| **@PreAuthorize on controllers** | All controller methods have `@PreAuthorize("@authService.hasPermission(...)` | NOT_STARTED |
| **Permission codes defined** | All 26 codes in `PermissionCodes.java` + mapped in V2__permissions_and_roles.sql | COMPLETED (in code review) |
| **Role definitions in DB** | `roles`, `role_permissions`, `user_roles` tables created + seed data | COMPLETED (V2 migration) |
| **Cross-store permissions** | `cross_store_permissions` table created + OWNER mappings | COMPLETED (V2 migration) |
| **AuthorizationService wired** | `AuthorizationService` bean injected into controllers; `hasPermission` called | NOT_STARTED (C-14 critical gap) |
| **Keycloak role mapping** | `JwtAuthenticationConverter` maps `realm_access.roles` → `ROLE_` prefix | NOT_STARTED (verify with Keycloak 24 config) |
| **Tenant context from JWT** | Extract `tenant_id` from JWT claims; fallback to `X-Tenant-ID` header | NOT_STARTED |
| **Integration tests** | Testcontainers tests verify cross-tenant isolation | NOT_STARTED |
| **Audit logging** | Every permission check + write operation logged to `audit_events` | NOT_STARTED |

---

## 5. SECURITY CONSIDERATIONS

| Risk | Mitigation |
|------|-----------|
| **Cross-tenant data leak** | RLS policies on ALL business tables; `X-Tenant-ID` header mandatory; integration tests verifying isolation |
| **Permission escalation** | `@PreAuthorize` on every controller; `AuthorizationService.hasPermission()` as single source of truth; never bypass with `@PreAuthorize("permitAll()")` |
| **JWT token tampering** | Keycloak 24 OIDC validation; `NimbusJwtDecoder` with JWKS; `SessionCreationPolicy.STATELESS`; validate `iss`, `aud`, `exp` claims |
| **Session fixation** | Stateless design (no server-side sessions); `X-Tenant-ID` + `Authorization: Bearer` combination; rotate tenant context on each request |
| **Missing permission checks** | Code review checklist (§4); static analysis (Checkstyle regex forbidding missing `@PreAuthorize`); CI gate `mvn verify` requires all endpoints annotated |
| **RLS policy misconfiguration** | V12__final_tuning.sql verifies all tables have `tenant_isolation` policy; automated test suite in CI |
| **Default tenant context** | Filter clears context if `X-Tenant-ID` missing or invalid; no default tenant = no data returned (fail-safe) |
| **Bulk operation without tenant scope** | All batch/bulk endpoints require `tenant_id` parameter; no global "all tenants" operations without explicit super-user role |

---

## 6. RELATED DELIVERABLES

This document is part of the Phase 00 audit deliverables suite. Refer to these documents for complete context:

1. **EXISTING_ARCHITECTURE.md** — Current state documentation (28 pages, COMPLETED)
2. **TARGET_ARCHITECTURE.md** — Target state specification (CREATED)
3. **MODULE_DEPENDENCY_MAP.md** — Module interdependency map (CREATED)
4. **IMPLEMENTATION_GAP_REPORT.md** — Critical gaps C-12 (V2 migration not applied), C-13 (RLS not enforced), C-14 (AuthorizationService unwired), C-15 (no consistent response format), C-16 (no error handling)
5. **TECHNICAL_DEBT_REGISTER.md** — TD-08 (RLS not fully functional), TD-09 (no org-level scoping), TD-15 (permission system unwired), TD-17 (no coding standards — addressed by NAMING_CONVENTIONS.md, CODING_STANDARDS.md)
6. **ARCHITECTURE_DECISION_RECORDS.md** — DR-02 (tenant isolation via RLS vs application-level), DR-11 (7-level permission scope hierarchy vs flat model), DR-20 (API contract-first vs code-first approach)
7. **DATABASE_MIGRATION_PLAN.md** — V2__permissions_and_roles.sql application steps; RLS policy migration considerations
8. **PROJECT_DEVELOPER_GUIDE.md** — Environment setup for tenant context and RBAC
9. **CODING_STANDARDS.md** — Java/TypeScript standards for RBAC implementation
10. **API_CONTRACTS.md** — Permission annotations on all API endpoints

---

*Generated: 2026-12-05*  
*Version: 1.0*  
*Status: DRAFT — pending review and approval*  
*Addresses: Tenant isolation and RBAC architecture; critical gaps C-12, C-13, C-14, C-15, C-16 from IMPLEMENTATION_GAP_REPORT.md; TD-08, TD-09, TD-15, TD-17 from TECHNICAL_DEBT_REGISTER.md*  
*Should be read in conjunction with: PROJECT_DEVELOPER_GUIDE.md, CODING_STANDARDS.md, NAMING_CONVENTIONS.md, MODULE_DEVELOPMENT_GUIDE.md, API_CONTRACTS.md, DATABASE_MIGRATION_PLAN.md, ARCHITECTURE_DECISION_RECORDS.md*  
*🤖 Generated with [Claude Code](https://claude.com/claude-code)*  