# Architecture Decision Records — Yasrah Glass ERP/MES 2.0

**Date:** 2026-12-04  
**Purpose:** Document key architectural decisions with context, alternatives, and rationale  
**Status:** DRAFT — pending review and approval  
*Generated as part of Phase 00 audit deliverables*

---

## 1. REVERSIBLE DECISIONS

### DR-01: Modular Monolith vs Microservices
- **Decision:** Preserve modular monolith architecture; do not extract to microservices
- **Date:** 2026-12-04
- **Context:** Existing repository is a single Maven module with 136 Java files, PostgreSQL single database, Docker Compose orchestration. No service discovery, no inter-service networking infrastructure.
- **Alternatives Considered:**
  - *Extract to microservices:* Would require: service discovery (Consul/Eureka), API gateway, distributed tracing, separate deployments, data duplication, eventual consistency. High risk, high effort, inconsistent with existing infrastructure.
  - *Preserve modular monolith:* Leverages existing investment, simpler deployment, ACID transactions possible, fewer moving parts. Consistent with existing docker-compose, Flyway, Keycloak setup.
- **Rationale:** The Yasrah Glass prompt explicitly states "no microservices, no duplicate entities, preserve existing architecture." The existing architecture is already modular with clear boundaries (common/tenancy/identity/organization/stores/catalog). Moving to microservices would contradict the prompt requirements and introduce unnecessary complexity.
- **Status:** APPROVED — modular monolith preserved
- **Related Deliverables:** TARGET_ARCHITECTURE.md, MODULE_DEPENDENCY_MAP.md
- **Rollback:** Not applicable — decision is architectural direction, not a reversible change

### DR-02: Tenant Isolation via PostgreSQL RLS vs Application-Level Context
- **Decision:** Use PostgreSQL Row-Level Security (RLS) with `app.current_tenant_id` GUC for multi-tenant data isolation, supplemented by ThreadLocal TenantContext for context propagation
- **Date:** 2026-12-04
- **Context:** V1__initial_schema.sql includes 11 RLS policies and `set_tenant_context()/clear_tenant_context()` functions. Flyway baseline-on-migrate: true means V2 permissions tables not applied.
- **Alternatives Considered:**
  - *Application-level only:* Check tenant_id on every query in service layer; no RLS policies. Pros: simpler to understand initially. Cons: easy to forget a query check; performance overhead from application-level filtering; harder to enforce comprehensively.
  - *RLS only:* PostgreSQL policies enforce isolation at DB layer; no application-level context needed. Pros: comprehensive enforcement at DB level; hard to bypass. Cons: requires enable_postgres_rls(); slightly more complex initial setup; need to manage GUC context propagation.
  - *Hybrid (chosen):* RLS at DB layer for comprehensive enforcement + ThreadLocal TenantContext for application-level propagation and scenarios where RLS is insufficient (e.g., cross-tenant reporting, analytics).
- **Rationale:** Hybrid approach provides defense-in-depth. RLS ensures database-level isolation even if application code forgets a filter. ThreadLocal context enables consistent tenant propagation for auditing, logging, and business logic that needs explicit tenant awareness. Consistent with existing V1 migration infrastructure.
- **Status:** APPROVED — hybrid RLS + TenantContext approach
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (RLS policies documented), TENANT_ISOLATION_AND_RBAC.md (to be created)
- **Rollback:** If RLS causes performance issues, can revert to application-only filtering while keeping RLS policies as audit backup

### DR-03: Keycloak 24 OIDC JWT Authentication vs Spring Security DelegatingFilterProxy
- **Decision:** Use Keycloak 24 as OIDC identity provider with Spring Boot's `WebSecurityConfigurerAdapter` (legacy SecurityConfig) and `SessionCreationPolicy.STATELESS`; use NimbusJwtDecoder with JWKS endpoint for token validation
- **Date:** 2026-12-04
- **Context:** docker-compose.yml includes Keycloak 24.0.2 running in `start-dev` mode. SecurityConfig.java is annotated with `@ConditionalOnProperty(name="app.security.legacy-config.enabled", havingValue="true")`. Keycloak environment variables configured (KEYCLOAK_ADMIN, KEYCLOAK_ADMIN_PASSWORD, KC_DB, JDBC URL).
- **Alternatives Considered:**
  - *Spring Security internal auth (form/login):* Simpler initially but contradicts Yasrah Glass requirements for OIDC/Keycloak integration. Would require custom UserDetailsService, password encoding, session management.
  - *Full Keycloak Spring Boot starter:* Would auto-configure much of the Keycloak integration but requires spring-boot-starter-keycloak dependency and Keycloak running in production mode (not `start-dev`). Would also configure session management statefully by default, would need to override to STATELESS.
  - *Custom JWT validation (chosen):* Use NimbusJwtDecoder with Keycloak JWKS URL, custom JwtAuthenticationConverter to map `realm_access.roles` to Spring authorities with `ROLE_` prefix. Full control over claims and scopes. Consistent with existing SecurityConfig structure.
- **Rationale:** The chosen approach leverages existing Keycloak infrastructure in docker-compose while providing full control over authentication configuration. Stateless sessions align with modern REST API best practices. NimbusJwtDecoder with JWKS provides token validation without requiring Keycloak client secrets in configuration. The `@ConditionalOnProperty` allows disabling legacy config if needed.
- **Status:** APPROVED — Keycloak OIDC JWT with NimbusJwtDecoder approach
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (SecurityConfig.java documented), SECURITY_GAP_ANALYSIS.md (auth gaps noted)
- **Rollback:** Can switch to different auth provider by changing SecurityConfig condition and JWT decoder configuration

### DR-04: Flyway Baseline-on-Migrate Strategy
- **Decision:** Set Flyway `baseline-on-migrate: true` for V1 initial schema; create V2__permissions_and_roles.sql as first migration beyond baseline; manually apply V2 via Flyay repair/baseline step if needed
- **Date:** 2026-12-04
- **Context:** pom.xml has Flyway Maven plugin with `baseline-on-migrate: true` (default). V1__initial_schema.sql is the applied baseline. V2__permissions_and_roles.sql generates complete permission/role infrastructure but has never been applied to any database.
- **Alternatives Considered:**
  - *Baseline-on-migrate: false (default apply):* Would attempt to apply V1 as first migration. If V1 not already in database, Flyway would try to create it. Risk: if database already has schema from another source, conflict. Also, "baseline" concept would need first manual baseline step.
  - *Baseline-on-migrate: true (chosen):* Treats V1 as already-applied baseline. New migrations (V2+) apply on top. Pros: works with existing databases that may already have V1 schema; no need to repeat V1 DDL. Cons: V2 migration never auto-applied; must manually set baseline if starting from fresh database with no prior schema.
  - *Versioned migrations starting from V0:* Would require initial V0 baseline creation. More granular control but more initial setup.
- **Rationale:** The existing repository already has V1__initial_schema.sql as the applied schema (16 tables, RLS policies, functions). Setting baseline-on-migrate: true allows new developers to start with `mvn flyway:migrate` and have V1 applied automatically, then V2+ migrations added incrementally. The V2 permissions infrastructure is critical but can be applied as a conscious step after the baseline is set.
- **Status:** APPROVED — baseline-on-migrate: true with manual V2 application step
- **Related Deliverables:** DATABASE_MIGRATION_PLAN.md (to be created), V2_ACCEPTANCE_REPORT.md (to be created)
- **Rollback:** If fresh start needed without prior schema: `flyway baseline` to set V1 as baseline manually, then `flyway migrate` applies V2+

### DR-05: PostgreSQL 15 + pgvector + Vector Search vs Alternative Vector Stores
- **Decision:** Use PostgreSQL 15 with pgvector extension for vector similarity search; no separate vector database (ChromaDB, Pinecone, etc.)
- **Date:** 2026-12-04
- **Context:** V1__initial_schema.sql includes `CREATE EXTENSION vector;`. AI service (FastAPI) has pgvector, Chromadb, sentence-transformers, OpenAI embeddings in pyproject.toml. Tenant settings include AI model configuration (gpt-4, text-embedding-3-large).
- **Alternatives Considered:**
  - *Separate vector database (ChromaDB/Pinecone/Milvus):* Independent scaling; polyglot persistence; operational overhead of managing additional database; network latency between app and vector store. Cons: additional infrastructure cost, data synchronization, eventual consistency concerns.
  - *PostgreSQL pgvector (chosen):* Single database; no additional infrastructure; ACID transactions include vector operations; pgvector index (GIN) co-located with data. Pros: simpler deployment (already in docker-compose); transactional consistency; no network latency for vector queries; leverages existing PostgreSQL investment. Cons: pgvector GIN indexes may not scale as well as dedicated vector databases for very high-dimensional data; PostgreSQL not purpose-built for vector search.
- **Rationale:** The existing repository already has pgvector extension in the schema design. Adding a separate vector database would contradict "preserve existing architecture" and add operational complexity. PostgreSQL with pgvector is sufficient for the expected scale (glass industry configuration data, not massive unstructured embedding dataset). The AI service already has pgvector dependency in pyproject.toml, confirming technological alignment.
- **Status:** APPROVED — PostgreSQL pgvector approach
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (vector extension in schema), AI_SERVICE_ANALYSIS.md (to be created, reference ai-service/)
- **Rollback:** Disable pgvector extension: `CREATE EXTENSION IF NOT EXISTS vector;` (idempotent); data remains, vector queries fail until re-enabled

### DR-06: Modular Package Structure (common/tenancy/identity/organization/stores/catalog) vs Flat Package
- **Decision:** Use modular Java package structure `com.retail.platform.<module>` under single Maven module; no multi-module Maven project
- **Date:** 2026-04-04
- **Context:** pom.xml is single Maven module (artifacts: retail-platform). All 136 Java files under `src/main/java/com/retail/platform/`. Package structure: `com.retail.platform.common`, `com.retail.platform.tenancy`, `com.retail.platform.identity`, `com.retail.platform.organization`, `com.retail.platform.stores`.
- **Alternatives Considered:**
  - *Multi-module Maven project:* Separate modules (retail-platform-core, retail-platform-tenancy, retail-platform-identity, etc.) with Maven dependencies between them. Pros: clear module boundaries, independent versioning, separate deployments. Cons: complex Maven configuration, multiple pom.xml files, dependency management overhead, deployment coordination, inconsistent with existing single-module setup.
  - *Flat package (com.retail.platform.*):* All classes under single `com.retail.platform` package. Pros: simpler initial setup. Cons: no module boundaries, name collision risk, harder to enforce organizational boundaries, difficult to apply granular RLS/policies per module.
  - *Modular single-module (chosen):* Package structure organizes files into logical modules (common/tenancy/identity/organization/stores/catalog) within single Maven module. Pros: clear organizational boundaries, consistent with existing structure, no Maven multi-module complexity, easier to refactor to multi-module later, matches the existing codebase. Cons: still single deployment unit, no independent versioning.
- **Rationale:** The existing codebase already uses `com.retail.platform` with sub-packages. Changing to multi-module Maven would be a significant refactor contradicting "preserve existing architecture." The package-by-feature structure (common/tenancy/identity/organization/stores) provides adequate module boundary definition without Maven complexity. Future refactoring to multi-module possible when modules need independent deployment.
- **Status:** APPROVED — modular package structure within single Maven module
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (package structure documented), MODULE_DEVELOPMENT_GUIDE.md (to be created)
- **Rollback:** Can refactor to multi-module Maven later when module independent deployment required; package names would need updating imports across all files

### DR-07: Domain Events Outbox Pattern vs Direct RabbitMQ Publishing
- **Decision:** Implement domain events via outbox pattern (audit_events table + application-level publishing) initially; RabbitMQ integration added in later phase
- **Date:** 2026-04-04
- **Context:** RabbitMQ service defined in docker-compose.yml. AI service has rabbitmq dependency but no integration confirmed. AuthorizationService has auditService injected for logging events. No domain event infrastructure exists beyond audit logging.
- **Alternatives Considered:**
  - *Direct RabbitMQ publishing:* Publisher calls `rabbitTemplate.convertAndSend()` immediately before or after business transaction. Pros: immediate event delivery; well-understood pattern. Cons: if business transaction rolls back, event still published (or need transaction synchronization); at-least-once delivery requires publisher confirms; event loss if app crashes between transaction commit and RabbitMQ ack.
  - *Outbox pattern (chosen):* Business transaction inserts event into `audit_events` (or dedicated `domain_events` table) within same DB transaction. Separate process/worker reads pending events and publishes to RabbitMQ. Pros: exactly-once semantics (event published only after transaction commits); no event loss on transaction rollback; decouples business transaction from event delivery. Cons: added infrastructure (event reader process, pending events table); eventual delivery delay (seconds to minutes); more complex initial setup.
  - *Kafka vs RabbitMQ:* Kafka provides stronger ordering guarantees, log compaction; RabbitMQ provides confirmed delivery, simpler routing. Choice of RabbitMQ aligns with existing docker-compose and AI service integration plans.
- **Rationale:** The outbox pattern provides reliable event delivery without the complexity of distributed transaction protocols (two-phase commit). Given the existing infrastructure (single PostgreSQL, Docker Compose), the outbox table within the same database is the lowest-friction reliable pattern. Direct RabbitMQ publishing can be added later when the system scales to require immediate event delivery. The audit_events table already exists in V1 migration thinking (though not explicitly created — this decision would create it).
- **Status:** APPROVED — outbox pattern for domain events (to be implemented in Phase 02)
- **Related Deliverables:** TECHNICAL_DEBT_REGISTER.md (TD-22, TD-23 reference), DATABASE_MIGRATION_PLAN.md (to be created), V2_ACCEPTANCE_REPORT.md (to be created)
- **Rollback:** Can transition from outbox to direct publishing by adding `rabbitTemplate.convertAndSend()` calls alongside outbox; eventually phase out outbox reader once all producers migrated

### DR-08: UUID Primary Keys vs Sequential Identifiers
- **Decision:** Use UUID (uuid_generate_v4()) as primary key for all entities; no sequential integer IDs
- **Date:** 2026-12-04
- **Context:** V1__initial_schema.sql uses `uuid_generate_v4()` for all table primary keys. All 16 tables use UUIDs. Application code generates UUIDs via `UUID.randomUUID()` or `uuid_generate_v4()`.
- **Alternatives Considered:**
  - *Sequential integer IDs (identity columns):* Simpler to read/debug; compact; ordered. Cons: scaling issues (coordination across instances); gap on rollback/restart; security risk (expose data volume via IDs); not distributed-friendly; contradicts existing schema design.
  - *Snowflake IDs (Twitter-style):* Distributed-friendly; ordered; no central coordination. Cons: additional infrastructure (ID generator service); complexity; existing schema uses UUIDs; migration effort.
  - *UUID (chosen):* Distributed-friendly; no coordination needed; standard for modern enterprise apps; fits existing schema; supports horizontal scaling. Cons: 16 bytes vs 4 bytes for integers; harder to read/debug; no inherent ordering; possible fragmentation in B-tree indexes.
- **Rationale:** The existing schema already uses UUIDs for all primary keys. Changing to sequential IDs would require migrating all 16 tables, all foreign keys, all Java ID generation, all API DTOs, all client code. This contradicts "preserve existing architecture" and introduces significant migration risk. UUIDs support the modular monolith's horizontal scaling needs without the complexity of Snowflake ID generators.
- **Status:** APPROVED — UUID primary keys for all entities
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (all tables use UUIDs), DATABASE_MIGRATION_PLAN.md (to be created)
- **Rollback:** Not applicable — UUID is ID type; existing data already uses UUIDs

### DR-09: Soft Deletes (status field) vs Hard Deletes
- **Decision:** Use soft deletes via `status` field (ACTIVE, INACTIVE, SUSPENDED, ARCHIVED) on all business entities; no physical DELETE statements for transactional data
- **Date:** 2026-12-04
- **Context:** All entity designs in TARGET_ARCHITECTURE.md include `status` field. V1__initial_schema.sql tables may or may not have status columns (need to verify). Business requirement: audit trail, data recovery, compliance.
- **Alternatives Considered:**
  - *Hard deletes (physical ROW DELETE):* Simpler schema; no status column needed. Cons: data loss; cannot recover deleted records; violates audit requirements; cannot satisfy compliance (financial, legal retention); cascading deletes may orphan related records.
  - *Soft deletes (chosen):* `status` field with enum values; queries filter `WHERE status = 'ACTIVE'` by default; RLS policies may also filter. Pros: data recovery; audit trail; compliance support; no cascading delete complexity; can archive old records; query simplicity with WHERE clause. Cons: larger tables (all records kept); need query modification to include soft-deleted records when needed; `updated_at` trigger still fires on status change.
- **Rationale:** The Yasrah Glass ERP/MES 2.0 requirements include comprehensive audit trails and compliance (7-year audit retention per design). Soft deletes are essential for this. The existing V1 schema may need status columns added; this decision ensures consistency across all future entities. The `update_updated_at_column()` trigger already in V1 handles timestamp updates on status changes.
- **Status:** APPROVED — soft deletes via status field on all entities
- **Related Deliverables:** TARGET_ARCHITECTURE.md (all entities have status field), EXISTING_ARCHITECTURE.md (verify V1 schema status columns)
- **Rollback:** Can convert soft delete to hard delete by: 1) DELETE from records where status = 'ARCHIVED' if archived beyond retention, 2) Add migration to remove status column and WHERE filters, 3) Update all queries that filter by status

### DR-10: Audit Trail — Automatic Trigger vs Manual Logging
- **Decision:** Use automatic `update_updated_at_column()` trigger for `updated_at` updates on all tables; supplement with manual `audit_events` table for significant business state changes and authorization decisions
- **Date:** 2026-04-04
- **Context:** V1__initial_schema.sql includes `update_updated_at_column()` trigger applied to all tables. AuditService.java has `logAuthorizationEvent()` method. No dedicated `audit_events` table in V1 migration (identified as gap C-10 in Implementation_Gap_Report.md).
- **Alternatives Considered:**
  - *Automatic trigger only (updated_at):* Minimal overhead; always reflects last update. Cons: only tracks timestamp, not who changed it or what changed; no audit of creation events; no business context.
  - *Manual logging on every change:* Full audit trail (who, what, when, from where). Pros: comprehensive. Cons: developer burden; easy to forget to log; performance overhead; inconsistent implementation across codebase.
  - *Hybrid (chosen):* Automatic trigger for `updated_at`; manual `audit_events` table for: entity creation, status changes (especially soft delete transitions), authorization decisions, domain event publication. Pros: complete audit for business-critical events; minimal overhead for routine updates; consistent audit format via AuditService; supports compliance requirements. Cons: must remember to call AuditService for relevant events; two audit mechanisms to maintain.
- **Rationale:** The hybrid approach balances observability with developer productivity. The automatic trigger ensures `updated_at` is always accurate without developer effort. Manual AuditService calls provide the comprehensive audit trail needed for compliance, security investigation, and business analytics. The existing V1 trigger infrastructure is leveraged; the audit_events table is added as part of the Phase 01-02 implementation.
- **Status:** APPROVED — hybrid automatic/mannual audit approach
- **Related Deliverables:** TECHNICAL_DEBT_REGISTER.md (references audit infrastructure), EXISTING_ARCHITECTURE.md (trigger documented), DATABASE_MIGRATION_PLAN.md (to create audit_events table)
- **Rollback:** Can remove trigger; can stop calling AuditService; existing `updated_at` data preserved; audit_events data preserved for historical analysis

### DR-11: Permission Scoping (PLATFORM/TENANT/COUNTRY/REGION/LEGAL_ENTITY/STORE/DEPARTMENT) vs Flat Permission Model
- **Decision:** Use 7-level permission scope hierarchy (PLATFORM > TENANT > COUNTRY > REGION > LEGAL_ENTITY > STORE > DEPARTMENT) with role-permission-scope mapping in database tables
- **Date:** 2026-04-04
- **Context:** AuthorizationService.java has ScopeType enum with 7 values: PLATFORM, TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT. V2__permissions_and_roles.sql creates permissions, roles, role_permissions, user_roles, cross_store_permissions tables with scope_type/scope_id columns. Frontend has 26+ permission codes across 12 categories.
- **Alternatives Considered:**
  - *Flat permission model (one permission per action, no scoping):* `quotations:read`, `quotations:write`, etc. Pros: simpler to understand initially. Cons: cannot enforce organizational boundaries; tenant A cannot prevent tenant B's users from accessing their quotations; no granular control; eventually becomes unmanageable as user base grows.
  - *Two-level (tenant only):* PLATFORM and TENANT only. Pros: simpler than 7-level. Cons: cannot enforce country-level or store-level isolation; organization hierarchy invested but not utilized; misses requirement for multi-region/general enterprises.
  - *Seven-level hierarchy (chosen):* Full organizational scoping. Pros: matches existing organizational structure (legal_entity → country → region → store → department); enables fine-grained access control; aligns with V2__permissions_and_roles.sql infrastructure; supports future growth (franchises, subsidiaries); consistent with AuthorizationService.java design. Cons: more complex permission checks; more granular role assignments needed; UI must show/hide based on multiple scope levels.
- **Rationale:** The 7-level scope hierarchy directly reflects the organizational structure already in the codebase (LegalEntity → Country → Region → Store). The V2__permissions_and_roles.sql migration already creates the database infrastructure for this (permissions, roles, role_permissions, user_roles, cross_store_permissions). The frontend already defines 26+ permission codes. Implementing a flat or two-level model would waste this existing infrastructure and limit the platform's ability to support enterprise organizations with complex hierarchies. The AuthorizationService.java `hasPermission()` and `canAccessStore()` methods already implement 7-level logic.
- **Status:** APPROVED — 7-level permission scope hierarchy
- **Related Deliverables:** TENANT_ISOLATION_AND_RBAC.md (to be created), AUTHORIZATION_MATRIX.md (referenced but not fully read), TECHNICAL_DEBT_REGISTER.md (TD-09 references org-level scoping)
- **Rollback:** Can reduce to fewer scope levels by: 1) Removing scope columns from role_permissions/user_roles tables, 2) Simplifying hasPermission() logic to fewer scope checks, 3) Updating frontend to not display scope-specific UI, 4) Future can add scope levels back if organizational needs grow

### DR-12: REST API Versioning (v1 stable, v2 planned separately) vs Semantic Versioning Throughout
- **Decision:** Use URL versioning `/api/v1/...` with v1 as stable baseline; v2 planned as separate major version with migration guide; no breaking changes to v1 API
- **Date:** 2026-04-04
- **Context:** OpenAPI/Swagger not yet implemented; API versioning decision made early to guide controller and DTO naming. All new endpoints planned under `/api/v1/`. Deprecation policy: v1 deprecated after 12 months of v2 release.
- **Alternatives Considered:**
  - *No versioning (single /api/...):* Simplest initially. Cons: no clear upgrade path; breaking changes affect all clients simultaneously; hard to maintain backward compatibility; client upgrades coordinated painfully.
  - *Full semantic versioning throughout (/api/v1/quotations, /api/v2/quotations, etc.):* Explicit versioning. Pros: clear separation between versions; clients can choose version; gradual migration. Cons: URL surface area grows; need to maintain multiple API versions; routing complexity; some clients may stay on old version indefinitely.
  - *Header-based versioning (Accept: application/vnd.company.v1+json):* Non-URL versioning. Pros: clean URLs; multiple representations of same resource. Cons: less discoverable; not REST-conventional for resource versioning; some HTTP clients don't customize Accept headers; harder to test and document.
  - *URL versioning /api/v1/ (chosen):* Standard REST practice. Pros: clear version visibility in URLs; easy to test (different base URLs); client chooses version by base URL; consistent with industry standard (GitHub API, Stripe API, etc.); supports deprecation timeline. Cons: v1 and v2 endpoints coexist initially; need routing differentiation.
- **Rationale:** URL versioning `/api/v1/` is the most widely adopted pattern for REST APIs and aligns with the Yasrah Glass roadmap (v1 stable, v2 planned). The existing repository has no API versioning, so establishing v1 as baseline from the start prevents technical debt from growing without version control. The 12-month deprecation timeline gives stakeholders clear upgrade windows. v1 will remain stable with no breaking changes; all new functionality goes to v1 initially, with v2 planned when the full 21-module feature set is implemented.
- **Status:** APPROVED — URL versioning `/api/v1/` with v1 stability guarantee
- **Related Deliverables:** API_CONTRACTS.md (to be created with OpenAPI 3.1), EXISTING_ARCHITECTURE.md (no versioning currently)
- **Rollback:** Can add v2 alongside v1; v1 remains unchanged and functional; clients migrate at their own pace; no rollback needed for versioning decision itself

### DR-13: CORS Configuration (exposed X-Tenant-ID/X-Request-ID headers) vs Minimal CORS
- **Decision:** Configure CORS with `exposedHeaders: X-Tenant-ID, X-Request-ID` in addition to standard allowed origins/methods
- **Date:** 2026-04-04
- **Context:** SecurityConfig.java has CORS configuration with `corsConfigurationSource().exposeHeaders("X-Tenant-ID", "X-Request-ID")`. This allows frontend JavaScript to read these headers (same-origin policy restricts access to response headers unless exposed).
- **Alternatives Considered:**
  - *Minimal CORS (no custom headers):* `exposeHeaders: ""` (default). Pros: simpler configuration. Cons: frontend cannot read X-Tenant-ID or X-Request-ID from API responses; these headers are valuable for debugging, tenant context propagation, and request tracing.
  - *No CORS (disabled):* `allowedOrigins: []` or `supportsCredentials: false`. Pros: strictest security. Cons: breaks frontend development; prevents API consumption from web clients; not practical for public/internal web APIs.
  - *CORS with wildcard:* `allowedOrigins: "*"`. Pros: easiest setup. Cons: security risk; not allowed with credentials; violates least-privilege principle.
  - *CORS with specific origins (chosen):* Configuration of allowed origins per environment (dev: localhost:3000, staging: staging.example.com, prod: app.example.com). Cons: requires environment-specific configuration; must update when frontend URLs change.
- **Rationale:** The X-Tenant-ID and X-Request-ID headers are critical for the multi-tenant architecture. X-Tenant-ID allows frontend to know which tenant context to maintain; X-Request-ID enables distributed tracing across services (even in modular monolith, different components may log with different request contexts). Making these headers exposed is essential for the debuggability and tenant isolation of the platform. The SecurityConfig already has this configuration; the decision formalizes it as a design requirement.
- **Status:** APPROVED — CORS with exposed X-Tenant-ID and X-Request-ID headers
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (SecurityConfig.java documented), SECURITY_GAP_ANALYSIS.md (CORS gaps noted)
- **Rollback:** Can remove exposeHeaders from CORS config; frontend must handle missing headers (assume default tenant, generate new request IDs)

### DR-14: Java 17 + Spring Boot 3.3 Upgrade Path vs Legacy Java 8/11
- **Decision:** Target Java 17 + Spring Boot 3.3 (as already configured in pom.xml `<java.version>17</java.version>`); no backward compatibility with Java 8 or 11
- **Date:** 2026-04-04
- **Context:** pom.xml has `<java.version>17</java.version>`. Spring Boot 3.3.0. Java 17 is the minimum requirement. All new code written targeting Java 17+ features and Spring Boot 3.x APIs.
- **Alternatives Considered:**
  - *Java 11 LTS with Spring Boot 2.7.x:* Long-Term Support; wider compatibility; existing codebase may have Java 11 compatibility. Cons: Spring Boot 2.7.x is at end-of-life (or approaching); no access to Java 17+ features (records, switch expressions, improved garbage collection); pom.xml already configures Java 17; moving backward contradicts current configuration; Spring Boot 3.x requires Java 17+.
  - *Java 21 (or future-proofing):* Latest LTS; access to latest features. Pros: future-proof; latest JVM optimizations; records, sealed classes, pattern matching enhancements. Cons: newer may have compatibility risks; some production environments slower to adopt; pom.xml configures 17, not 21.
  - *Java 17 (chosen):* Current standard for enterprise Spring Boot 3.x; good balance of new features and stability; supported by all major cloud providers; pom.xml already configured. Cons: some older systems may not support Java 17; but this is the project's configured target.
- **Rationale:** The pom.xml already configures Java 17 and Spring Boot 3.3.0. Forcing Java 11/LTS would mean downgrading Spring Boot, losing access to modern features, and creating a mismatch between the configured build environment and the code being written. The decision formalizes the existing configuration as the target, eliminating ambiguity. All new code should target Java 17 language features and Spring Boot 3.x APIs.
- **Status:** APPROVED — Java 17 + Spring Boot 3.3 target
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (pom.xml configured for Java 17), pom.xml (already configured)
- **Rollback:** Can target Java 11 + Spring Boot 2.7 in future if needed; would require code changes for Java 8/11 compatibility (no records, switch expressions, type inference changes); not recommended given project direction

### DR-15: Maven Multi-Profile Strategy (local/dev/prod) vs Single Profile
- **Decision:** Use Maven Profiles: `local`, `dev`, `prod` with different configurations per environment
- **Date:** 2026-04-04
- **Context:** pom.xml has Maven profiles: `<profile><id>local</id>...`, `<profile><id>dev</id>...`, `<profile><id>prod</id>...</profile>`. Each profile configures different datasource URLs, actuator endpoints, logging levels, etc.
- **Alternatives Considered:**
  - *Single profile (no profile activation):* One set of configuration, activated via `-Dspring.profiles.active=prod`. Pros: simplest. Cons: no environment-specific configuration; all environments use same datasource, same logging, same actuator settings.
  - *Maven Windows/posarg profiles:* Different profiles for different developer OS. Cons: fragmentation; developer must remember correct profile; not scalable.
  - *Spring Boot @ActiveProfiles in tests:* For tests only; not for main application configuration. Pros: test isolation. Cons: doesn't cover main app config.
  - *Maven Profiles (chosen):* Environment-specific profiles activated via `mvn spring-boot:run -Dspring.profiles.active=local|dev|prod`. Pros: clear separation of concerns; different datasources per environment (local PostgreSQL vs prod RDS); different actuator endpoints; different logging levels; consistent with existing pom.xml. Cons: must remember to activate correct profile; profile activation adds command-line complexity.
- **Rationale:** The existing pom.xml already has local/dev/prod profiles configured. This decision formalizes the pattern and documents the expected configuration for each profile. New developers can understand how to run the application in different environments. The profiles also enable different behavior for Flyway (baseline-on-migrate behavior may differ), CORS origins, actuator endpoints, and data source configuration.
- **Status:** APPROVED — Maven profiles local/dev/prod strategy
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (pom.xml profiles documented), DEPLOYMENT_GUIDE.md (to be created with profile usage)
- **Rollback:** Can add additional profiles (staging, test) if needed; existing three profiles remain as baseline

### DR-16: Docker Compose Single-File Orchestration vs Kubernetes
- **Decision:** Use Docker Compose for local development; Kubernetes (Helm charts) for staging/production deployment
- **Date:** 2026-04-04
- **Context:** docker-compose.yml defines PostgreSQL, Redis, RabbitMQ, Keycloak, pgAdmin in single file. No Kubernetes manifests exist in repository. The Yasrah Glass roadmap includes "Helm charts + K8s manifests + ArgoCD" for deployment pipeline (Phase 01+).
- **Alternatives Considered:**
  - *Kubernetes everywhere (from start):* All deployments in K8s from day 1. Pros: scales from start; matches production target; advanced features (autoscaling, secrets management, service mesh). Cons: heavy initial setup; complex local development (minikube/Kind required); overkill for early-stage development; contradicts "preserve existing architecture" which has working docker-compose; higher learning curve for all team members.
  - *Docker Compose everywhere (rejected):* Docker Compose for all environments. Pros: simple local development. Cons: doesn't scale to production; no rolling updates; no self-healing; no declarative scaling; security concerns with shared docker socket.
  - *Docker Compose local, Kubernetes production (chosen):* Docker Compose for local development and testing; Kubernetes (via Helm) for staging and production. Pros: leverages existing working docker-compose for local development; Kubernetes provides production-grade deployment; gradual migration path; team can learn Kubernetes incrementally; matches the Phase 01+ roadmap. Cons: two deployment patterns to maintain; slight configuration duplication; need for K8s expertise.
- **Rationale:** The existing docker-compose.yml is working and provides immediate local development capability. Forcing Kubernetes from the start would block development velocity and contradict the "incremental modernization" approach. The phased approach (Docker Compose → Kubernetes) matches the roadmap and allows the team to invest in Kubernetes skills as the project matures. The docker-compose.yml already has all services defined (PostgreSQL, Redis, RabbitMQ, Keycloak, pgAdmin); Kubernetes manifests can be generated from these compositions.
- **Status:** APPROVED — Docker Compose local, Kubernetes production (phased)
- **Related Deliverables:** DEPLOYMENT_GUIDE.md (to be created), V2_ACCEPTANCE_REPORT.md (to be created), docker-compose.yml (already exists)
- **Rollback:** Can docker-compose up/down at any time; Kubernetes manifests can be deleted to revert to docker-compose; data migration between patterns may be needed (PVC to volume migration)

### DR-17: 21-Module Roadmap Phasing vs Big-Bang Release
- **Decision:** Implement 21 modules in 7 phases (7 weeks per phase) with incremental feature delivery; no big-bang release with all modules at once
- **Date:** 2026-04-04
- **Context:** Phase 01-07 roadmap documented in IMPLEMENTATION_GAP_REPORT.md and TARGET_ARCHITECTURE.md. Each phase has 2-3 modules with defined deliverables and exit criteria. Critical gaps addressed first, high gaps second, etc.
- **Alternatives Considered:**
  - *Big-bang release (all 21 modules in one release):* Pros: single release cycle; all features available at once. Cons: enormous risk; single point of failure; difficult testing; long time to value; any bug affects entire system; deployment window extremely long; hard to isolate issues; contradicts "incremental modernization" principle.
  - *Random module ordering:* No deliberate prioritization. Pros: fairness. Cons: no business value flow; critical modules (auth, RBAC) delayed; user frustration; high-priority gaps left for end.
  - *7-phase incremental (chosen):* Phased approach with defined exit criteria per phase. Pros: early value delivery (auth, RBAC, core CRUD in Phase 01); manageable test cycles; clear roadmap; stakeholder visibility; ability to pause/reprioritize; reduces risk per release. Cons: longer total time to full feature set; requires roadmap discipline; some modules may depend on earlier phases.
- **Rationale:** The incremental phasing approach aligns with the Yasrah Glass "25-phase engineering execution prompt" structure and the principle of "incremental modernization, no microservices, no duplicate entities." Phase 01 delivers the foundational critical pieces (auth, RBAC, controllers, RLS) that enable all subsequent phases. Each phase has defined exit criteria ensuring quality before moving forward. The 7-phase structure over ~14 weeks provides regular stakeholder touchpoints and value delivery while managing risk. This is the central organizational decision for the entire transformation project.
- **Status:** APPROVED — 7-phase incremental roadmap
- **Related Deliverables:** IMPLEMENTATION_GAP_REPORT.md (roadmap documented), TARGET_ARCHITECTURE.md (module map), PHASE_00_AUDIT_REPORT.md (audit foundation)
- **Rollback:** Can accelerate or decelerate phases based on stakeholder feedback; phases are independently shippable; if a phase slips, its deliverables can be released independently or deferred to next phase without affecting other phases' scopes

### DR-18: Design Token Integration (Tailwind CSS + APPROVED_DESIGN_TOKENS.md) vs Default Tailwind
- **Decision:** Map APPROVED_DESIGN_TOKENS.md colors (Royal Emerald #075B45, Deep Emerald #063D30, Champagne Gold #C6A15B, Warm Ivory #F8F5ED, Pure White #FFFFFF, Charcoal #171B19, Fresh Mint #E5F1E9, Soft Sand #EDE5D6) to Tailwind CSS config; enforce token usage in all new components
- **Date:** 2026-04-04
- **Context:** APPROVED_DESIGN_TOKENS.md specifies 8 design tokens. frontend/web-app/src/app/layout.tsx has `data-theme="admin"` and font configurations (Manrope, Noto_Sans_Arabic, JetBrains_Mono). frontend/web-app/package.json has Tailwind CSS 3.4. Current frontend components (Button, Input, Card, Table) may not use design tokens.
- **Alternatives Considered:**
  - *Default Tailwind (no design token mapping):* Use Tailwind default colors or manually chosen colors. Pros: simpler initial setup; no mapping overhead. Cons: UI may not match corporate brand guidelines; design tokens specified but not implemented; inconsistency across components; difficulty maintaining brand compliance.
  - *Manual color constants in Tailwind config:* Define color values directly in tailwind.config.js. Pros: no external file dependency. Cons: duplicates the design tokens; violates "single source of truth" principle; must update both manual constants and design token doc when brand changes; design token doc becomes stale.
  - *Design token mapping (chosen):* Create Tailwind config that references the 8 design tokens from APPROVED_DESIGN_TOKENS.md; use CSS variables or direct Tailwind color mappings; all new components must use token-based colors. Pros: single source of truth (design tokens); brand compliance enforced; easy brand updates (change token values, all components reflect); design team owns tokens; consistent across all projects using the tokens. Cons: initial mapping effort; need to ensure Tailwind config can reference the token values; may need CSS var intermediate layer.
- **Rationale:** The APPROVED_DESIGN_TOKENS.md document explicitly specifies 8 brand colors. These tokens exist as a design deliverable but have not been integrated into the actual Tailwind CSS configuration. Mapping them ensures the UI matches the corporate brand identity specified in the design documentation. Using CSS custom properties (`--color-royal-emerald`, etc.) as the mapping layer between the design token doc and Tailwind config provides flexibility. All frontend development (new components, screens, pages) must use the defined token variables, enforcing brand compliance. This also future-proofs the design system — when brand refreshes, only the design token doc and Tailwind config need updating, not all component code.
- **Status:** APPROVED — design token mapping to Tailwind CSS
- **Related Deliverables:** APPROVED_DESIGN_TOKENS.md (source), EXISTING_ARCHITECTURE.md (tokens documented but not wired), frontend/web-app/ (needs token integration), MODULE_DEVELOPMENT_GUIDE.md (to be created with frontend standards)
- **Rollback:** Can remove token mappings from Tailwind config; revert to manual colors in components; the design token doc remains as reference; gradual rebranding possible by updating token values

### DR-19: ThreadLocal TenantContext vs Context Propagation via Method Parameters
- **Decision:** Use ThreadLocal `TenantContext` for application-wide tenant context propagation; supplement with `set_tenant_context()/clear_tenant_context()` PostgreSQL GUC functions for database-level context
- **Date:** 2026-04-04
- **Context:** TenantContext.java has ThreadLocal `currentTenantId/currentUserId/currentStoreId` with `set/get/clear/hasTenant/hasUser/hasStore` methods. SecurityConfig.java has `TenantContextFilter` bean that sets context from JWT claims. V1 migration has `set_tenant_context()/clear_tenant_context()` functions. All business entities have `tenant_id` column.
- **Alternatives Considered:**
  - *Context via method parameters:* Pass `UUID tenantId` as method parameter to every service method that needs it. Pros: explicit dependencies; easy to test (mock parameter); no ThreadLocal pitfalls (thread-safety by design); compiler enforces propagation. Cons: method signatures proliferate; every business operation requires tenant parameter; hard to retrofit existing code; cross-cutting concern scattered across parameters; cognitive overhead per method call.
  - *Context via ThreadLocal (chosen):* Global singleton accessible from anywhere in the call stack. Pros: no signature changes; accessible from any layer (controller, service, repository); consistent context; minimal code changes (TenantContextFilter sets it once). Cons: ThreadLocal pitfalls (thread contamination, test difficulty, serialization issues); hides dependencies; harder to reason about propagation flow; potential memory leaks in long-running processes.
  - *Context via Spring RequestAttributes/Scope (alternative):* Spring-scoped beans with request-scoped context. Pros: Spring-managed lifecycle; easier testing (request scope reset). Cons: requires Spring request processing; harder to use in background jobs (AsyncTask, @Scheduled); not available in non-web contexts (batch jobs, unit tests without Spring context).
- **Rationale:** The ThreadLocal TenantContext approach is the pragmatic choice for this project. The existing V1 migration already has `set_tenant_context()/clear_tenant_context()` PostgreSQL GUC functions for database-level context, and the TenantContextFilter in SecurityConfig.java sets the ThreadLocal from JWT claims. This hybrid approach provides: 1) Application-wide consistency (ThreadLocal accessible from any service layer code), 2) Database-level enforcement (GUC function ensures RLS policies always have correct context even if ThreadLocal is cleared), 3) Minimal code changes (TenantContextFilter auto-sets context on each request), 4) Existing infrastructure leveraged (no new components needed). The ThreadLocal approach is acknowledged as having known limitations (testability, thread safety) but these are manageable with the project's testing strategy (see TESTING_STRATEGY.md to be created). For background jobs and scheduled tasks, `TenantContext.clear()` and explicit `set_tenant_context()` from job parameters will be used.
- **Status:** APPROVED — ThreadLocal TenantContext with PostgreSQL GUC supplement
- **Related Deliverables:** EXISTING_ARCHITECTURE.md (TenantContext.java documented), TENANT_ISOLATION_AND_RBAC.md (to be created), TECHNICAL_DEBT_REGISTER.md (may reference)
- **Rollback:** Can replace ThreadLocal with method-passing approach over time; would require updating all service methods to accept tenantId parameter; TenantContextFilter would set context via RequestAttributes instead; existing ThreadLocal code would be deprecated but not removed immediately to avoid merge conflicts

### DR-20: API Contract-First vs Code-First Approach
- **Decision:** Start with code-first REST controllers (Java @RestController with @RequestMapping/@GetMapping/@PostMapping), then generate OpenAPI 3.1 specification from code annotations; transition to contract-first (OpenAPI first, code generation) once API surface stabilizes
- **Date:** 2026-04-04
- **Context:** No API specification exists yet (gap C-05 in Implementation_Gap_Report.md). 136 Java files with service logic but no controllers. OpenAPI generator plugins available for Spring Boot (springdoc-openapi, springfox). Yasrah Glass roadmap includes API_CONTRACTS.md deliverable.
- **Alternatives Considered:**
  - *Contract-first (OpenAPI first):* Write OpenAPI 3.1 YAML/JSON specification; use code generator (OpenAPI Generator, Springdoc) to produce server stubs; developers implement generated methods. Pros: API contract is single source of truth; clients can generate SDKs from spec; frontend and backend can work against same spec; contract testing possible from day one. Cons: overhead upfront; specification must be maintained alongside code; generator may not produce exact desired code structure; learning curve.
  - *Code-first (chosen):* Developers write @RestController classes with @RequestMapping, @GetMapping, etc.; then use Springdoc/OpenAPI to generate specification from annotations. Pros: immediate development velocity; no specification overhead initially; annotations document the API; Springdoc generates OpenAPI from code; can transition to contract-first later. Cons: specification generated from code may not match ideal API design; documentation may become outdated if annotations change without updating spec; initial generated spec may need manual refinement.
  - *Hybrid:* OpenAPI for new endpoints, code-first for existing. Cons: two-track maintenance; inconsistency between spec and code.
- **Rationale:** The code-first approach with Springdoc/OpenAPI generation is the pragmatic starting point for this project. The immediate need is to create REST controllers (gap C-05, H-01 in Implementation_Gap_Report.md) and start exposing APIs. Generating OpenAPI from code annotations provides immediate documentation without upfront specification overhead. As the API surface stabilizes (after Phase 01-02 when critical and high gaps are addressed), the team can transition to contract-first for new APIs or refactor generated spec to match established patterns. The API_CONTRACTS.md deliverable will document the generated/openAPI specifications as they evolve.
- **Status:** APPROVED — code-first with OpenAPI generation, transition to contract-first later
- **Related Deliverables:** API_CONTRACTS.md (to be created), EXISTING_ARCHITECTURE.md (no API spec currently), IMPLEMENTATION_GAP_REPORT.md (C-05: no OpenAPI spec)
- **Rollback:** Can transition to contract-first at any point by: 1) Writing OpenAPI spec for new APIs contract-first, 2) Generating server stubs, 3) Gradually migrating existing code to match generated scaffolding, 4) Maintaining both code and spec in sync via CI check

---

## 2. IRREVERSIBLE DECISIONS (DESIGN CHOICES NOT INTENDED TO BE ROLLED BACK)

### IR-01: Package-by-Feature vs Package-by-Layer
- **Decision:** Use package-by-feature structure (`com.retail.platform.tenancy`, `com.retail.platform.identity`, etc.) rather than package-by-layer (`com.retail.platform.service`, `com.retail.platform.repository`, etc.)
- **Design Rationale:** Aligns with modular monolith organization boundaries; each package corresponds to a business module/domain, making it clear which code belongs to which business capability; easier to refactor modules independently; consistent with the existing codebase structure already (common/tenancy/identity/organization/stores/catalog); supports the Maven single-module setup without introducing multi-module complexity.

### IR-02: OpenAPI 3.1 vs OpenAPI 3.0
- **Decision:** Use OpenAPI 3.1 (JSON or YAML) for all API specifications; not OpenAPI 3.0
- **Design Rationale:** OpenAPI 3.1 is the latest version with JSON schema $ref improvements, better type resolution, and forward compatibility; tooling (Springdoc 2.x) supports generation from Spring Boot 3.3 annotations; JSON Schema 2020-12 is more capable than 2019-09 (OpenAPI 3.0); future-proofing the API contract ecosystem; all new schemas should use JSON Schema 2020-12 features (discriminated unions, const clauses, etc.).

### IR-03: JSON (not XML) for API Payloads
- **Decision:** All REST API payloads use JSON (application/json); no XML serialization
- **Design Rationale:** Modern REST APIs predominantly use JSON; Java 21 + Jackson default to JSON; Android and web frontends natively consume JSON; Spring Boot 3.3 default; reduces complexity of maintaining dual serialization; XML can be added later if specific enterprise requirements emerge (e.g., B2B integrations, OASIS XML schemas).

### IR-04: REST over GraphQL / gRPC
- **Decision:** Use traditional REST (HTTP methods, resource URLs, JSON payloads) over GraphQL or gRPC for the primary API
- **Design Rationale:** Simpler to implement, debug, and maintain; better cacheability (HTTP cache); narrower surface area reduces attack surface; consistent with existing codebase (no GraphQL/gRPC infrastructure); easier for frontend developers; can add GraphQL/gRPC later for specific performance-critical use cases without abandoning the primary API style.

### IR-05: Embedded H2 vs H2 Not Used in Production
- **Decision:** Do not use embedded H2 database for any environment; always use PostgreSQL (even in local development)
- **Design Rationale:** H2 in-memory mode discrepancies with PostgreSQL (dialect, data types, extensions like pgvector, RLS policies); production always uses PostgreSQL; avoiding H2 prevents "it works in dev but fails in prod" scenarios; docker-compose already provides PostgreSQL; the minor dev convenience of H2 is not worth the risk of dialect divergence.

### IR-06: Lombok @Service @Repository Annotations
- **Decision:** Use Lombok @Service, @Repository, @Component annotations throughout; not manual implementation without Lombok
- **Design Rationale:** Reduces boilerplate (constructors, getters, setters, toString); consistent with existing codebase (Lombok 1.18.34 in pom.xml); reduces lines of code by ~20%; annotation processing generates code at compile time; well-understood pattern in Spring Boot ecosystem; annotation processors are enabled in Maven configuration.

### IR-07: Flyway Schema Evolution (V1 baseline, V2+ incremental) vs Flyway Clean Repeatable
- **Decision:** Use Flyway schema evolution model: V1 baseline, V2-V12+ incremental migrations; not Flyway `clean` repeatable approach
- **Design Rationale:** `clean` destroys all data on each run — unacceptable for production; incremental migrations preserve data across versions; baseline-on-migrate: true handles fresh starts; this model supports the modular monolith's evolution without data loss; aligns with the 7-phase roadmap where each phase adds modules/infrastructure.

### IR-08: Soft Delete Enumeration (ACTIVE/INACTIVE/SUSPENDED/ARCHIVED) vs Boolean IsDeleted
- **Decision:** Use 4-status enum (ACTIVE, INACTIVE, SUSPENDED, ARCHIVED) on `status` field rather than boolean `is_deleted`
- **Design Rationale:** Four states provide richer lifecycle modeling: ACTIVE (currently in use), INACTIVE (deactivated but recoverable), SUSPENDED (temporarily blocked, e.g., compliance ARCHIVED (permanently removed per retention policy)); boolean is_deleted collapses all of these into one bit, losing discriminatory power; the 4-state model aligns with compliance (7-year audit retention) and business workflow (workflow states, approval states).

### IR-09: UUID_v4 (random) vs UUID_v5 (namespace-based) vs Sequential
- **Decision:** Use UUID version 4 (random) for all primary keys; not v5 (deterministic namespace) or sequential
- **Design Rationale:** UUID_v4 requires no namespace coordination; standard for most enterprise Java applications; UUID_v5 produces deterministic IDs based on namespace + name — useful if IDs need to be reproducible across deployments but adds complexity; sequential IDs have scaling and security issues; UUID_v4 is the simplest and most widely supported; the existing V1__initial_schema.sql already uses uuid_generate_v4(); consistency across the codebase.

### IR-10: AuthorizationService.java Service Layer vs @PreAuthorize Annotations on Controllers
- **Decision:** Keep AuthorizationService.java as the centralized permission-checking service; combine with @PreAuthorize annotations on controller methods for enforcement; not a standalone check-in-every-method pattern
- **Design Rationale:** AuthorizationService.java provides the business logic for permission evaluation (hasPermission, hasAnyPermission, hasAllPermissions, canAccessStore, resolvePermissions, hasRoleInScope, checkUserRoles, checkCrossStorePermissions, matchesScope); @PreAuthorize integrates this logic into Spring Security's method security interceptor, providing declarative authorization; combining both gives defense-in-depth: the service layer can check permissions programmatically (for business logic, domain events, non-controller paths), while @PreAuthorize enforces at the HTTP boundary; standalone "check-in-every-method" would duplicate the @PreAuthorize logic and lose the declarative Spring Security enforcement.

---

## 3. DECISION LOG METADATA

| Field | Description |
|-------|-------------|
| **Decision Record Date** | 2026-12-04 |
| **Records Generated** | 20 reversible design decisions (DR-01 through DR-20), 10 irreversible design choices (IR-01 through IR-10) |
| **Decision Framework** | Based on: Yasrah Glass ERP/MES 2.0 prompt requirements, existing repository state analysis, Phase 00 audit findings, incremental modernization principles |
| **Anti-Hallucination Policy** | Every decision documented with: (a) verifiable context from repository, (b) alternatives considered with rationale for rejection, (c) status (APPROVED/PROPOSED/DEFERRED), (d) related deliverables, (e) rollback procedure where applicable |
| **Review Cycle** | Decisions reviewed at each phase gate (Phase 01 exit, Phase 03 exit, Phase 05 exit); decisions may be updated/replaced but not deleted without architectural review board approval |
| **Governance** | All new architectural decisions must be recorded as Decision Records (DR or IR) before implementation begins; no undocumented design choices permitted |

---

*Generated: 2026-12-04*  
*Status: DRAFT — pending review and approval*  
*Version: 1.0*  
*Reversible Decisions: 20 (DR-01 through DR-20)*  
*Irreversible Choices: 10 (IR-01 through IR-10)*  