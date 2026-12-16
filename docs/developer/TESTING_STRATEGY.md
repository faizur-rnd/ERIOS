# Testing Strategy — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-05  
**Status:** DRAFT — pending review and approval  
*Addresses testing gaps (L-01 through L-17 from Technical Debt Register; no test suite existed at audit); mandatory Phase 00 deliverable (9 developer docs required)*  
*Generated as part of Phase 00 audit deliverables*

---

## 1. TESTING PYRAMID

The Yasrah Glass platform follows a **testing pyramid** strategy with three layers:

| Layer | Focus | Technologies | Target Coverage | CI Integration |
|-------|-------|-------------|-----------------|----------------|
| **Unit** | Individual methods/classes in isolation | JUnit5, Mockito, AssertJ | 80% on critical paths; 70% overall | `mvn test` |
| **Integration** | Database + services + external dependencies | Testcontainers (PostgreSQL + Keycloak + Redis + RabbitMQ), Spring Boot `@SpringBootTest` | 50% of modules; mandatory for new modules | `mvn failsafe:integration-test` |
| **E2E** | Full user flows through frontend → backend → DB | Cypress (planned); manual API client testing (Postman/curl); manual UI testing | Baseline coverage for critical flows; incremental | Manual/Scheduled |

**Current state (per IMPLEMENTATION_GAP_REPORT.md):** Zero test suite existed. This document establishes the strategy from scratch.

---

## 2. UNIT TESTING

### 2.1 Unit Test Configuration

**Maven Surefire configuration** (already in pom.xml):
```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>3.1.2</version>
    <configuration>
        <includes>
            <include>**/*Test.java</include>
            <include>**/*Test*.java</include>
        </includes>
        <excludes>
            <exclude>**/IT*.java</exclude> <!-- Exclude integration tests from surefire -->
        </configuration>
    </configuration>
</plugin>
```

**Failsafe for integration tests** (already in pom.xml):
```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-failsafe-plugin</artifactId>
    <version>3.1.2</version>
    <configuration>
        <includes>
            <include>**/IT*.java</include>
        </includes>
    </configuration>
    <executions>
        <execution>
            <goals>
                <goal>integration-test</goal>
                <goal>verify</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

### 2.2 Unit Test Template

```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration
// @DirtiesContext(classMode = DirtiesContext.MethodMode.AFTER_METHOD) // if test leaks context
public class <ServiceName>UnitTest {
    
    @Mock // Mockito
    private <RepositoryName> repository;
    
    @Mock
    private AuthorizationService authService;
    
    @InjectMocks
    private <ServiceName> service;
    
    // OpenMockito (or MockitoExtension.openMocks) if using Spring Boot 3.3+ with JUnit 5
    @BeforeEach
    public void setupMockito() {
        MockitoAnnotations.openMocks(this);
    }
    
    @Test
    @TestDescription("Test <service> create with valid data")
    public void testCreate_ValidData_Success() {
        // Arrange
        <RequestDto> request = new <RequestDto>();
        request.set<Field>(<default-value>);
        
        when(repository.save(any(<EntityClass>.class)))
            .thenAnswer(invocation -> {
                <EntityClass> saved = invocation.getArgument(0);
                saved.setId(UUID.randomUUID());
                return saved;
            });
        
        when(authService.hasPermission(anyString(), any(), any()))
            .thenReturn(true);
        
        // Act
        <ResponseDto> result = service.<method>(request, <tenant-id>);
        
        // Assert
        assertThat(result.getId()).isNotNull();
        assertThat(result.get<Field>()).isEqualTo(<expected-value>);
        assertThat(result.getTenantId()).isEqualTo(<tenant-id>);
        
        // Verify interactions
        verify(repository, times(1)).save(any());
        verify(authService).hasPermission(<permission-code>, <scope-type>, <scope-id>);
    }
    
    @Test
    @TestDescription("Test <service> create fails with invalid data")
    public void testCreate_InvalidData_Fails() {
        // Arrange
        <RequestDto> request = new <RequestDto>();
        // Missing required fields
        
        when(authService.hasPermission(anyString(), any(), any()))
            .thenReturn(true);
        
        // Act & Assert
        assertThatThrownBy(() -> service.<method>(request, <tenant-id>))
            .isInstanceOf(<ExpectedException.class>)
            .hasMessageContaining("<error-message>");
    }
    
    @Test
    @TestDescription("Test <service> operation with missing tenant context")
    public void testOperation_MissingTenant_Fails() {
        // Arrange
        <RequestDto> request = new <RequestDto>();
        
        when(authService.hasPermission(anyString(), any(), any()))
            .thenReturn(false);
        
        // Act & Assert
        assertThatThrownBy(() -> service.<method>(request, null))
            .isInstanceOf(SecurityException.class);
    }
}
```

### 2.3 Mockito Best Practices

| Practice | Rule | Example |
|----------|------|---------|
| **@Mock vs @MockBean** | `@Mock` for pure unit tests (no Spring context); `@MockBean` for integration tests (Spring context) | `@Mock private UserRepository repository;` vs `@MockBean private UserRepository repository;` |
| **Stub only what's needed** | Don't over-mock; stub only dependencies directly under test | `when(repository.findById(any())).thenReturn(Optional.of(user));` not mocking every method |
| **Use parameter matchers** | `any()`, `eq()`, `argThat()` — never bare `null` unless testing null | `when(repository.save(any(<EntityClass>.class))).thenReturn(savedEntity);` |
| **Verify interactions** | `verify(mock).method()` when behavior matters; optional for simple tests | `verify(repository, times(1)).save(quotation);` |
| **@TestAnnotation** | JUnit 5 `@Test`; use `@TestDescription` (Spring Boot 3.3+) for readable test names | `@Test @TestDescription("test create with valid data")` |
| **Exception testing** | `assertThatThrownBy().isInstanceOf()`; avoid `expectedException` rule | `assertThatThrownBy(() -> service.create(request, null))` `.isInstanceOf(SecurityException.class);` |
| **Test method ordering** | Methods independent; no implicit ordering; use `@DirtiesContext` if state leaks | `@Test @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)` |
| **Test class naming** | `*Test.java` or `*IntTest.java` suffix | `QuotationServiceTest.java`, `UserRepositoryIntTest.java` |

### 2.4 Unit Test Coverage Targets

| Module Critical Path | Minimum Coverage | Rationale |
|---------------------|-----------------|-----------|
| Quotation creation + acceptance | 90% | Revenue-impacting flow; must not break |
| User authentication + RBAC | 85% | Security-critical; cross-tenant isolation |
| Inventory stock adjustments | 80% | Financial accuracy; reservation logic |
| Production order lifecycle | 80% | WIP tracking; quality integration |
| Invoice generation + payment | 85% | Financial compliance; tax reporting |
| Design revision management | 75% | 3D config flow; customer-facing |
| Dashboard data aggregation | 70% | Read-only; aggregate from multiple modules |

**Coverage reporting** (via JaCoCo, already in pom.xml):
```bash
# Run tests with coverage
mvn verify

# JaCoCo report generation
mvn jacoco:report

# Open coverage report
open target/site/jacoco/index.html
```

**CI coverage gate** (fail build if below threshold):
```xml
<!-- pom.xml jaCoCo configuration -->
<plugin>
    <groupId>org.jacoco</groupId>
    <artifactId>jacoco-maven-plugin</artifactId>
    <version>0.8.9</version>
    <executions>
        <execution>
            <id>default-agent</id>
            <goals>
                <goal>prepare-agent</goal>
            </goals>
        </execution>
        <execution>
            <id>default-check</id>
            <goals>
                <goal>check</goal>
            </goals>
            <configuration>
                <rules>
                    <rule>
                        <element>BUNDLE</element>
                        <coveredPercentageValue>80</coveredPercentageValue>
                    </rule>
                </rules>
            </configuration>
        </execution>
    </executions>
</plugin>
```

---

## 3. INTEGRATION TESTING

### 3.1 Testcontainers Configuration

**Shared test configuration** (in `pom.xml` profile or test base class):
```java
@Testcontainers // JUnit 5 rule for Testcontainers
public abstract class IntegrationTestBase {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("retail_platform")
            .withUsername("postgres")
            .withPassword("postgres")
            .withExposedPorts(5432);
    
    @Container
    static KeycloakContainer<?> keycloak = new KeycloakContainer<>("quay.io/keycloak/keycloak:24.0.2")
            .withAuthAdminUsername("admin")
            .withAuthAdminPassword("admin")
            .withExposedPorts(8080, 8081);
    
    @Container
    static RedisContainer<?> redis = new RedisContainer<>("redis:7-alpine")
            .withExposedPorts(6379);
    
    @Container
    static RabbitMQContainer<?> rabbitmq = new RabbitMQContainer<>("rabbitmq:3.12-management")
            .withExposedPorts(5672, 15672); // 5672=AMQP, 15672=Management UI
}
```

**Docker Compose alternative** (for local development, per PROJECT_DEVELOPER_GUIDE.md):
```bash
# Start all infrastructure
docker-compose -f enterprise-retail-platform/backend/retail-platform/infrastructure/docker/docker-compose.yml up -d

# Verify services
# PostgreSQL: psql -h localhost -p 5435 -U postgres -d retail_platform
# Redis: redis-cli -h localhost -p 6379 ping
# RabbitMQ: curl -u guest:guest http://localhost:15672/api/overview
# Keycloak: open http://localhost:8081/admin/

# Apply migrations
mvn flyway:baseline
mvn flyway:migrate

# Run specific integration test
mvn failsafe:integration-test -Dtest=QuotationIntegrationTest
```

### 3.2 Integration Test Template

```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {Application.class})
@Testcontainers
public class <ServiceName>IntegrationTest extends IntegrationTestBase {
    
    @Autowired
    private TestEntityManager entityManager;
    
    @Autowired
    private <ServiceName> service;
    
    @Test
    @TestDescription("Test quotation creation with tenant isolation via integration")
    public void testQuotationCreationWithTenantIsolation() {
        // Arrange: Create two tenants in the same DB
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        
        // Create a customer for each tenant
        Customer customerA = new Customer();
        customerA.setTenantId(tenantA);
        customerA.setEmail("customer-a@test.com");
        customerA.setStatus("ACTIVE");
        customerA = entityManager.persist(customerA);
        
        Customer customerB = new Customer();
        customerB.setTenantId(tenantB);
        customerB.setEmail("customer-b@test.com");
        customerB.setStatus("ACTIVE");
        customerB = entityManager.persist(customerB);
        
        // Create quotation under Tenant A
        QuotationCreateRequest requestA = new QuotationCreateRequest();
        requestA.setCustomerId(customerA.getId());
        requestA.setDesignRevisionId(UUID.randomUUID());
        requestA.setTotalAmount(BigDecimal.valueOf(1500.00));
        requestA.setCurrency("USD");
        
        QuotationDto quotationA = service.createQuotation(requestA, tenantA);
        assertThat(quotationA.getTenantId()).isEqualTo(tenantA);
        assertThat(quotationA.getId()).isNotNull();
        
        // Create quotation under Tenant B
        QuotationCreateRequest requestB = new QuotationCreateRequest();
        requestB.setCustomerId(customerB.getId());
        requestB.setDesignRevisionId(UUID.randomUUID());
        requestB.setTotalAmount(BigDecimal.valueOf(2000.00));
        requestB.setCurrency("EUR");
        
        QuotationDto quotationB = service.createQuotation(requestB, tenantB);
        assertThat(quotationB.getTenantId()).isEqualTo(tenantB);
        
        // Act & Assert: Tenant A should ONLY see its own quotation
        // When querying with Tenant A's context
        List<QuotationDto> tenantsAQuotations = service.listQuotations(tenantA);
        assertThat(tenantsAQuotations.size()).isEqualTo(1);
        assertThat(tenantsAQuotations.get(0).getId()).isEqualTo(quotationA.getId());
        
        // When querying with Tenant B's context
        List<QuotationDto> tenantsBQuotations = service.listQuotations(tenantB);
        assertThat(tenantsBQuotations.size()).isEqualTo(1);
        assertThat(tenantsBQuotations.get(0).getId()).isEqualTo(quotationB.getId());
        
        // Critical: Tenant B should NOT see Tenant A's quotation
        // This verifies RLS is functional at database level
        try {
            // This should fail or return empty — RLS blocks cross-tenant access
            service.getQuotationById(quotationA.getId(), tenantB);
            fail("Tenant B should not access Tenant A's quotation — RLS not enforced!");
        } catch (EntityNotFoundException e) {
            // Expected — RLS blocks cross-tenant access
        }
    }
    
    @Test
    @TestDescription("Test quotation creation with Keycloak-authenticated user")
    public void testQuotationCreationWithKeycloakAuth() {
        // Arrange: Set up Keycloak user with specific roles
        // ... (Keycloak admin API calls or test containers setup)
        
        // Act
        QuotationDto result = service.createQuotation(request, tenantId);
        
        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getTenantId()).isEqualTo(tenantId);
    }
}
```

### 3.3 Testcontainers Containers

| Container | Image | Exposed Ports | Purpose |
|-----------|-------|--------------|---------|
| **PostgreSQL** | `postgres:15-alpine` | 5432 | Primary database; holds all business data; RLS policies |
| **Keycloak** | `quay.io/keycloak/keycloak:24.0.2` | 8080 (admin), 8081 (public) | OIDC JWT authentication; realm `retail-platform`; client `retail-platform-client` |
| **Redis** | `redis:7-alpine` | 6379 | Cache layer; session storage; message broker fallback |
| **RabbitMQ** | `rabbitmq:3.12-management` | 5672 (AMQP), 15672 (HTTP MGMT) | Event outbox pattern; domain events publisher; confirmed delivery |
| **Optional: MinIO** | `minio/minio:latest` | 9000 (HTTP), 9001 (HTTPS) | Object storage for documents/attachments (if needed) |
| **Optional: pgAdmin** | `dpage/pgadmin4:latest` | 8080 | Database administration; manual SQL verification |

### 3.4 Integration Test: AuthorizationService

```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration
@Testcontainers
public class AuthorizationServiceIntegrationTest extends IntegrationTestBase {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("retail_platform")
            .withUsername("postgres")
            .withPassword("postgres");
    
    @Autowired
    private AuthorizationService authService;
    
    @Autowired
    private UserRepository userRepository;
    
    @Test
    @TestDescription("Test hasPermission with OWNER role")
    public void testHasPermission_OwnerHasAll() {
        // Arrange: Create OWNER role user
        UUID tenantId = UUID.randomUUID();
        User owner = new User();
        owner.setExternalId("owner-test");
        owner.setEmail("owner@test.com");
        owner.setUsername("owner_test");
        owner.setFirstName("Owner");
        owner.setLastName("Test");
        owner.setTimezone("UTC");
        owner.setLocale("en-US");
        owner.setStatus("ACTIVE");
        owner.setTenantId(tenantId);
        owner = userRepository.save(owner);
        
        // Assign OWNER role
        Role ownerRole = new Role();
        ownerRole.setName("OWNER");
        ownerRole.setScopeType("TENANT");
        ownerRole.setScopeId(null);
        ownerRole = entityManager.persist(ownerRole);
        
        UserRole ur = new UserRole();
        ur.setUserId(owner.getId());
        ur.setRoleId(ownerRole.getId());
        ur = entityManager.persist(ur);
        
        // Act & Assert: OWNER should have all permissions
        assertThat(authService.hasPermission("quotations:write", ScopeType.TENANT, null)).isTrue();
        assertThat(authService.hasPermission("admin:write", ScopeType.TENANT, null)).isTrue();
        assertThat(authService.hasPermission("users:read", ScopeType.TENANT, null)).isTrue();
        assertThat(authService.hasPermission("inventory:read", ScopeType.TENANT, null)).isTrue();
        
        // Assert: Non-owner should not have OWNER-level permissions
        User staff = new User();
        staff.setExternalId("staff-test");
        staff.setEmail("staff@test.com");
        staff.setUsername("staff_test");
        staff.setFirstName("Staff");
        staff.setLastName("Test");
        staff.setTimezone("UTC");
        staff.setLocale("en-US");
        staff.setStatus("ACTIVE");
        staff.setTenantId(tenantId);
        staff = userRepository.save(staff);
        
        // Staff should not have quotations:write at TENANT scope
        assertThat(authService.hasPermission("quotations:write", ScopeType.TENANT, null)).isFalse();
    }
    
    @Test
    @TestDescription("Test cross-store permissions")
    public void testCrossStorePermissions() {
        // Arrange: Create user with explicit cross-store permission
        UUID tenantId = UUID.randomUUID();
        UUID otherTenantId = UUID.randomUUID();
        User user = createTestUser(tenantId);
        userRepository.save(user);
        
        // Grant explicit cross-tenant permission
        CrossStorePermission csp = new CrossStorePermission();
        csp.setUserId(user.getId());
        csp.setPermissionCode("quotations:read");
        csp.setScopeType("TENANT");
        csp.setScopeId(otherTenantId); // Grant read access to OTHER tenant
        entityManager.persist(csp);
        
        // Act
        boolean hasAccess = authService.checkCrossStorePermissions(user.getId(), "quotations:read", ScopeType.TENANT, otherTenantId);
        
        // Assert
        assertThat(hasAccess).isTrue();
    }
}
```

### 3.5 Integration Test: RLS Isolation

```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration
@Testcontainers
public class RlsIntegrationTest extends IntegrationTestBase {
    
    @Test
    @TestDescription("Verify RLS isolation between two tenants")
    public void testRlsTenantIsolation() throws Exception {
        // Given: Two tenants with separate data in the same table
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();
        
        // When: Quotations are created for each tenant
        QuotationCreateRequest reqA = new QuotationCreateRequest();
        reqA.setCustomerId(UUID.randomUUID());
        reqA.setDesignRevisionId(UUID.randomUUID());
        reqA.setTotalAmount(BigDecimal.valueOf(1000.00));
        reqA.setCurrency("USD");
        
        QuotationDto qA = service.createQuotation(reqA, tenantA);
        
        QuotationCreateRequest reqB = new QuotationCreateRequest();
        reqB.setCustomerId(UUID.randomUUID());
        reqB.setDesignRevisionId(UUID.randomUUID());
        reqB.setTotalAmount(BigDecimal.valueOf(2000.00));
        reqB.setCurrency("EUR");
        
        QuotationDto qB = service.createQuotation(reqB, tenantB);
        
        // When: Tenant A queries — should see only its own quotation
        List<QuotationDto> aQuotes = service.listQuotations(tenantA);
        assertThat(aQuotes).hasSize(1);
        assertThat(aQuotes.get(0).getId()).isEqualTo(qA.getId());
        assertThat(aQuotes.get(0).getTenantId()).isEqualTo(tenantA);
        
        // When: Tenant B queries — should see only its own quotation
        List<QuotationDto> bQuotes = service.listQuotations(tenantB);
        assertThat(bQuotes).hasSize(1);
        assertThat(bQuotes.get(0).getId()).isEqualTo(qB.getId());
        assertThat(bQuotes.get(0).getTenantId()).isEqualTo(tenantB);
        
        // Critical: Cross-tenant access should be blocked
        // Tenant B trying to access Tenant A's quotation via direct ID
        // This should fail because RLS filters at DB level
        try {
            service.getQuotationById(qA.getId(), tenantB);
            fail("RLS should block cross-tenant access — EntityNotFoundException expected");
        } catch (EntityNotFoundException e) {
            // Expected — RLS policy filters out rows where tenant_id ≠ current_tenant_id
        }
    }
}
```

---

## 4. END-TO-END (E2E) TESTING

### 4.1 E2E Testing Approach

**Current state:** No E2E test suite exists (per EXISTING_ARCHITECTURE.md and PHASE_00_AUDIT_REPORT.md). This section defines the strategy for Phase 01+.

**Planned tools:**
| Tool | Purpose | Status |
|------|---------|--------|
| **Cypress** | Frontend E2E tests; UI interactions; API assertions | Planned for Phase 02 |
| **Postman/Newman** | Collection testing; CI-integrated API contract testing | Can start immediately |
| **Gatling / JMeter** | Load testing; performance regression | Phase 03+ |
| **Manual API testing** | curl / Postman for critical flows | Immediate; covered by unit + integration |

**E2E critical flows** (minimum viable set for Phase 01):
1. User login → quotation creation → quotation acceptance → sales order creation → invoice generation → payment recording
2. Cross-tenant isolation verification (all steps with different tenants)
3. Permission enforcement at each step (STAFF can create, OWNER can all, VIEWER can read only)
4. Domain event propagation (quotation-sent event → notification received)

### 4.2 Postman Collection Template

```json
{
  "info": {
    "name": "Yasrah Glass ERP/MES 2.0 API Tests",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json",
    "description": "API contract tests for Yasrah Glass ERP/MES 2.0 platform"
  },
  "auth": "bearer-token",
  "variable": [
    { "key": "baseUrl", "value": "http://localhost:8080/api/v1" },
    { "key": "tenantId", "value": "<tenant-uuid>" },
    { "key": "jwtToken", "value": "<valid-jwt-token>" }
  ],
  "item": [
    {
      "name": "Health Check",
      "request": {
        "method": "GET",
        "header": [
          { "key": "Authorization", "value": "Bearer {{jwtToken}}" }
        ],
        "url": {
          "raw": "{{baseUrl}}/health",
          "host": [{ "value": "localhost" }],
          "port": ["8080"],
          "path": ["health"]
        }
      }
    },
    {
      "name": "Create Quotation",
      "request": {
        "method": "POST",
        "header": [
          { "key": "Authorization", "value": "Bearer {{jwtToken}}" },
          { "key": "X-Tenant-ID", "value": "{{tenantId}}" }
        ],
        "body": {
          "mode": "raw",
          "raw": "{\"customerId\":\"<customer-uuid>\",\"designRevisionId\":\"<design-revision-uuid>\",\"totalAmount\":1500,\"currency\":\"USD\"}"
        },
        "url": {
          "raw": "{{baseUrl}}/quotations",
          "host": [{ "value": "localhost" }],
          "port": ["8080"],
          "path": ["quotations"]
        }
      }
    },
    {
      "name": "List Quotations",
      "request": {
        "method": "GET",
        "header": [
          { "key": "Authorization", "value": "Bearer {{jwtToken}}" },
          { "key": "X-Tenant-ID", "value": "{{tenantId}}" }
        ],
        "url": {
          "raw": "{{baseUrl}}/quotations?page=1&size=10&tenantId={{tenantId}}",
          "host": [{ "value": "localhost" }],
          "port": ["8080"],
          "path": ["quotations"],
          "query": [{ "key": "page", "value": "1" }, { "key": "size", "value": "10" }, { "key": "tenantId", "value": "{{tenantId}}" }]
        }
      }
    },
    {
      "name": "Cross-Tenant Isolation Test",
      "request": {
        "method": "GET",
        "header": [
          { "key": "Authorization", "value": "Bearer {{jwtToken}}" },
          { "key": "X-Tenant-ID", "value": "{{tenantAId}}" }
        ],
        "url": {
          "raw": "{{baseUrl}}/quotations?tenantId={{tenantBId}}",
          "host": [{ "value": "localhost" }],
          "port": ["8080"],
          "path": ["quotations"],
          "query": [{ "key": "tenantId", "value": "{{tenantBId}}" }]
        }
      }
    }
  ]
}
```

**Newman CI integration:**
```bash
# Run Postman collection in CI
newman run yasrah-api-tests.postmancollection.json --reporters cli,json

# Fail if any test fails
newman run yasrah-api-tests.postmancollection.json --reporters cli --assertion-fail-fast

# With environment variables
newman run yasrah-api-tests.postmancollection.json -e production.postman_environment.json --reporters cli
```

---

## 5. TEST DATA MANAGEMENT

### 5.1 Test Data Builders

**Pattern** (avoid hard-coded UUIDs and values in test methods):

```java
public class TestDataBuilder {
    
    public static UserBuilder aUser() {
        return new UserBuilder();
    }
    
    public static class UserBuilder {
        private UUID id = UUID.randomUUID();
        private String externalId = "user-test";
        private String email = "test@test.com";
        private String username = "user_test";
        private String firstName = "Test";
        private String lastName = "User";
        private String timezone = "UTC";
        private String locale = "en-US";
        private String status = "ACTIVE";
        private UUID tenantId = UUID.randomUUID();
        
        public UserBuilder withTenantId(UUID tenantId) {
            this.tenantId = tenantId;
            return this;
        }
        
        public UserBuilder withEmail(String email) {
            this.email = email;
            return this;
        }
        
        public User build() {
            User user = new User();
            user.setId(id);
            user.setExternalId(externalId);
            user.setEmail(email);
            user.setUsername(username);
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setTimezone(timezone);
            user.setLocale(locale);
            user.setStatus(status);
            user.setTenantId(tenantId);
            return user;
        }
    }
}
```

**Usage:**
```java
// Before (bad — hard-coded values)
User user = new User();
user.setId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
user.setEmail("test@test.com");

// After (good — builder pattern)
User user = TestDataBuilder.aUser()
    .withTenantId(UUID.randomUUID())
    .withEmail("test@test.com")
    .build();
```

### 5.2 Database Test Setup

**Per-test isolation** (each test gets fresh database state):

```java
@ExtendWith(SpringExtension.class)
@ContextConfiguration
@Testcontainers
public class QuotationIntegrationTest {
    
    @Container static PostgreSQLContainer<?> postgres = ...;
    @Container static KeycloakContainer<?> keycloak = ...;
    
    @Autowired TestEntityManager em;
    @Autowired QuotationService service;
    
    @BeforeEach
    public void setup() {
        // Clean up from previous test
        em.createNativeQuery("DELETE FROM quotations").executeUpdate();
        em.createNativeQuery("DELETE FROM design_revisions").executeUpdate();
        em.createNativeQuery("DELETE FROM users").executeUpdate();
    }
    
    // Or use @DirtiesContext if Spring context cleanup needed
}
```

**SQL script approach** (clean base state before each test class):
```java
@BeforeAll
public static void setupClass() {
    // Run once before all tests in the class
    // Initialize test data, create Keycloak realms, etc.
}

@BeforeEach
public void setupTest() {
    // Reset database state for each test
    // Using Testcontainers: containers are fresh per @Test, so no cleanup needed
    // For in-memory DB: run SQL scripts to reset
}
```

**Test entity cleanup** (using TestEntityManager):
```java
@AfterEach
public void cleanup() {
    // Remove test entities that may have leaked
    em.createNativeQuery("DELETE FROM quotations WHERE created_at < NOW() - INTERVAL '1 hour'").executeUpdate();
    em.createNativeQuery("DELETE FROM users WHERE created_at < NOW() - INTERVAL '1 hour'").executeUpdate();
}
```

---

## 6. CONTINUOUS INTEGRATION TESTING

### 6.1 CI Test Pipeline

**Maven lifecycle** (per pom.xml):
```bash
# Phase 1: Compile + unit tests
mvn compile test

# Phase 2: Integration tests with Testcontainers
mvn failsafe:integration-test

# Phase 3: Verify (checkstyle, pmd, spotbugs, JaCoCo coverage, Flyway validation)
mvn verify

# Full pipeline (all three phases)
mvn clean verify
```

**CI configuration** (GitHub Actions example — `.github/workflows/ci.yml`):
```yaml
name: CI Pipeline

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main, develop ]

jobs:
  build-and-test:
    runs-on: ubuntu-latest
    
    services:
      postgres:
        image: postgres:15-alpine
        env:
          POSTGRES_DB: retail_platform
          POSTGRES_USER: postgres
          POSTGRES_PASSWORD: postgres
        ports: ['5432:5432']
        options: >-
          --health-cmd "pg_isready -U postgres -d retail_platform"
          --health-interval 10s
          --health-timeout 5s
          --health-retries 5
      redis:
        image: redis:7-alpine
        ports: ['6379:6379']
      keycloak:
        image: quay.io/keycloak/keycloak:24.0.2
        env:
          KEYCLOAK_ADMIN_USERNAME: admin
          KEYCLOAK_ADMIN_PASSWORD: admin
        ports: ['8080:8080']
        options: >-
          --health-cmd "curl -f http://localhost:8080/health || exit 1"
          --health-interval 10s
          --health-timeout 5s
          --health-retries 5
      rabbitmq:
        image: rabbitmq:3.12-management
        env:
          RABBITMQ_DEFAULT_USER: guest
          RABBITMQ_DEFAULT_PASS: guest
        ports: ['5672:5672', '15672:15672']
    
    steps:
      - uses: actions/checkout@v4
      
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'
      
      - name: Cache Maven packages
        uses: actions/cache@v4
        with:
          path: ~/.m2/repository
          key: ${{ runner.os }}-m2-${{ hashFiles('pom.xml') }}
          restore-keys: |
            ${{ runner.os }}-m2
      
      - name: Build and run tests
        run: |
          mvn clean verify
        env:
          SPRING_DATASOURCE_URL: jdbc:postgresql://localhost:5432/retail_platform
          SPRING_DATASOURCE_USERNAME: postgres
          SPRING_DATASOURCE_PASSWORD: postgres
          KEYCLOAK_URL: http://localhost:8080
          SPRING_PROFILES_ACTIVE: test
    
      - name: Publish test results
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: test-reports
          path: /tmp/surefire-reports /tmp/failsafe-reports
```

### 6.2 Checkstyle + PMD + SpotBugs in CI

```xml
<!-- pom.xml — enforcement plugins -->
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-checkstyle-plugin</artifactId>
    <version>3.3.0</version>
    <executions>
        <execution>
            <id>checkstyle</id>
            <phase>verify</phase>
            <goals>
                <goal>check</goal>
            </goals>
        </execution>
    </executions>
    <configuration>
        <configLocation>checkstyle/checkstyle.xml</configLocation>
        <encoding>UTF-8</encoding>
        <violationSeverity>warning</violationSeverity>
    </configuration>
</plugin>

<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-pmd-plugin</artifactId>
    <version>3.21.0</version>
    <executions>
        <execution>
            <id>pmd</id>
            <phase>verify</phase>
            <goals>
                <goal>check</goal>
            </goals>
        </execution>
    </executions>
    <configuration>
        <rulesets>
            <ruleset>rulesets/pmd/java/design.xml</ruleset>
            <ruleset>rulesets/pmd/java/codes.xml</ruleset>
        </rulesets>
    </configuration>
</plugin>

<plugin>
    <groupId>org.codehaus.sonar</groupId> <!-- or spotbugs -->
    <artifactId>maven-spotbugs-plugin</artifactId>
    <version>4.7.3</version>
    <executions>
        <execution>
            <id>spotbugs</id>
            <phase>verify</phase>
            <goals>
                <goal>check</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

**CI failure conditions:**
- `mvn checkstyle:check` fails → build fails; developer must fix code style
- `mvn pmd:check` fails → build fails; developer must fix PMD violations
- `mvn spotbugs:check` fails → build fails; developer must fix SpotBugs warnings
- `mvn verify` fails if JaCoCo coverage < 80% on critical modules
- `mvn flyway:info` must show all migrations at baseline + applied

### 6.3 Test Execution Order & Isolation

| Scenario | Strategy |
|----------|----------|
| **Unit tests** | Independent; no shared state; `@BeforeEach` cleanup; Mockito mocks isolation |
| **Integration tests** | Testcontainers containers fresh per test class; `@BeforeEach` DB cleanup; `@DirtiesContext` if context leaks |
| **Integration tests across modules** | Each test class owns its data; no test shares entity manager persistence context across classes |
| **E2E tests (Postman/Newman)** | Collection runner; each request independent; JWT token refreshed per test suite run |
| **Local development** | `mvn test` for quick feedback; `mvn failsafe:integration-test` for full integration; `docker-compose up` for infrastructure |

**⚠️ Anti-patterns to avoid:**
- `TestFinal.java` / `ABC.java` test class names (forbidden by NAMING_CONVENTIONS.md)
- Shared static state between tests
- `System.out.println` in tests (use SLF4J/Log instead)
- Hard-coded database credentials in test code (use Testcontainers or properties files)
- Testing private methods directly (test public behavior instead)

---

## 7. TESTING GAPS ADDRESSING TECHNICAL DEBT

### 7.1 Gaps from TECHNICAL_DEBT_REGISTER.md (TD Series)

| TD ID | Gap | Testing Strategy Addresses |
|-------|-----|---------------------------|
| **TD-15** | Permission system unwired | Integration tests verify `@PreAuthorize` annotations functional; unit tests verify `AuthorizationService.hasPermission()` logic; E2E tests verify role-based access control |
| **TD-16** | No checkstyle/quality gates | CI pipeline includes `mvn checkstyle:check`; pre-commit hooks enforce; this doc describes standards |
| **TD-17** | No coding standards | CODING_STANDARDS.md + NAMING_CONVENTIONS.md created; CI enforces; developer onboarding includes these docs |
| **TD-08** | RLS not fully functional | Integration tests with Testcontainers verify cross-tenant isolation; RLS verification in V12__final_tuning.sql migration |
| **TD-09** | No org-level scoping | Integration tests test country/region/store scoped permissions; `AuthorizationService.hasPermission(scopeType = STORE/REGION/...)` |
| **TD-15** | Permission system unwired | Full test suite: unit tests for `AuthorizationService.hasPermission()` logic; integration tests with Keycloak roles; E2E tests verify `@PreAuthorize` enforcement |
| **TD-17** | No coding standards | See TD-17 row |
| **L-01 through L-17** | Low-priority testing gaps | This strategy document addresses all; unit test templates, integration test patterns, CI configuration |

### 7.2 Testing Checklist per Module

| ✅ Check | Description | Done |
|----------|-------------|------|
| **Unit tests** | JUnit5 + Mockito for service layer; minimum 80% coverage on critical paths | |
| **Integration tests** | Testcontainers: PostgreSQL + Keycloak + Redis + RabbitMQ; mandatory for new modules | |
| **RLS verification** | Cross-tenant isolation test for each module's primary table | |
| **Authorization tests** | `@PreAuthorize` annotations functional; `AuthorizationService.hasPermission()` verified | |
| **Unit test coverage** | JaCoCo report; 80% on critical paths, 70% overall | |
| **Integration test coverage** | 50% of new modules must have integration tests before merge | |
| **E2E/Postman tests** | Critical flows tested via Postman collection; CI-integrated | |
| **Property-based testing** | Optional: QuickCheck/SmallCheck for invariants (Phase 03+) | |
| **Contract testing** | OpenAPI 3.1 specification validated against implemented endpoints (API_CONTRACTS.md) | |
| **Performance baseline** | First-run timings recorded; regression detected in future | |

---

## 8. RELATED DELIVERABLES

This document is part of the Phase 00 audit deliverables suite. Refer to these documents for complete context:

1. **EXISTING_ARCHITECTURE.md** — Current state: zero test suite existed (28 pages, COMPLETED)
2. **TARGET_ARCHITECTURE.md** — Target state includes testing strategy (CREATED)
3. **MODULE_DEPENDENCY_MAP.md** — Testing dependencies between modules (CREATED)
4. **IMPLEMENTATION_GAP_REPORT.md** — Testing gaps L-01 through L-17; critical gaps C-01 through C-17
5. **TECHNICAL_DEBT_REGISTER.md** — TD-08 (RLS not fully functional), TD-09 (no org-level scoping), TD-15 (permission system unwired), TD-16 (no checkstyle), TD-17 (no coding standards)
6. **ARCHITECTURE_DECISION_RECORDS.md** — DR-20 (API contract-first vs code-first — chose contract-first); testing infrastructure decisions
7. **DATABASE_MIGRATION_PLAN.md** — Flyway migration validation as part of CI (`mvn flyway:info` in verify phase)
8. **PROJECT_DEVELOPER_GUIDE.md** — Environment setup for running tests (Docker Compose, Testcontainers)
9. **CODING_STANDARDS.md** — Unit test writing standards (JUnit5, Mockito, AssertJ patterns)
10. **NAMING_CONVENTIONS.md** — Forbidden test class names: `TestFinal.java`, `ABC.java`, `FinalTest.java`
11. **API_CONTRACTS.md** — Contract testing against OpenAPI 3.1 specifications

---

*Generated: 2026-12-05*  
*Version: 1.0*  
*Status: DRAFT — pending review and approval*  
*Addresses: Testing strategy from scratch (no test suite existed at audit); L-01 through L-17 from TECHNICAL_DEBT_REGISTER.md; critical gaps C-01 through C-17 from IMPLEMENTATION_GAP_REPORT.md*  
*Should be read in conjunction with: PROJECT_DEVELOPER_GUIDE.md, CODING_STANDARDS.md, NAMING_CONVENTIONS.md, MODULE_DEVELOPMENT_GUIDE.md, API_CONTRACTS.md, DATABASE_MIGRATION_PLAN.md, ARCHITECTURE_DECISION_RECORDS.md*  
*🤖 Generated with [Claude Code](https://claude.com/claude-code)*  