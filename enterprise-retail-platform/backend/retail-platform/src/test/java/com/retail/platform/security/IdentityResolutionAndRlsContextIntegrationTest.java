package com.retail.platform.security;

import com.retail.platform.identity.UserRepository;
import com.retail.platform.tenancy.TenantContext;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integration tests for identity resolution and transaction-safe RLS context
 * using a disposable PostgreSQL database (external container or Testcontainers).
 *
 * Tests:
 * - Identity resolution with resolve_active_user_identity function
 * - Transaction-local RLS context initialization
 * - Connection pool reuse safety
 * - Rollback behavior
 *
 * To run: set RLS_TEST_DB_URL, RLS_TEST_DB_USER, RLS_TEST_DB_PASSWORD env vars
 * to point to a clean PostgreSQL instance, or use Testcontainers profile.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RLS_TEST_DISPOSABLE", matches = "1")
class IdentityResolutionAndRlsContextIntegrationTest {

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> requiredTestSetting("RLS_TEST_DB_URL"));
        registry.add("spring.datasource.username", () -> requiredTestSetting("RLS_TEST_DB_USER"));
        registry.add("spring.datasource.password", () -> requiredTestSetting("RLS_TEST_DB_PASSWORD"));
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "2");
        registry.add("spring.datasource.hikari.minimum-idle", () -> "1");
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        registry.add("app.bootstrap.enabled", () -> "false");
    }

    private static String requiredTestSetting(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required when RLS_TEST_DISPOSABLE=1");
        }
        return value;
    }

    @Autowired
    private DataSource dataSource;

    @Autowired
    private IdentityResolutionService identityResolutionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private static UUID tenantId;
    private static UUID activeUserId;
    private static UUID inactiveUserId;
    private static UUID tenantBId;
    private static String activeExternalId;
    private static String inactiveExternalId;

    @BeforeAll
    static void setupDatabase(@Autowired DataSource dataSource) {
        String url = requiredTestSetting("RLS_TEST_DB_URL");
        String databaseName = url.substring(url.lastIndexOf('/') + 1).split("[?]", 2)[0];
        if (!databaseName.matches("retail_platform_rls_test_[A-Za-z0-9_]+")) {
            throw new IllegalStateException("Refusing test migrations on a database without a unique disposable test name");
        }
        try (Connection probe = dataSource.getConnection();
             PreparedStatement ps = probe.prepareStatement("SELECT current_database(), current_user");
             ResultSet identity = ps.executeQuery()) {
            if (!identity.next() || !databaseName.equals(identity.getString(1))
                    || !System.getenv("RLS_TEST_DB_USER").equals(identity.getString(2))) {
                throw new IllegalStateException("Connected database/user identity does not match the disposable test configuration");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to verify disposable database before migration", e);
        }

        // Target identity is verified before running forward-only migrations.
        Flyway flyway = Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .load();
        flyway.migrate();

        // Seed test data
        tenantId = UUID.randomUUID();
        tenantBId = UUID.randomUUID();
        activeUserId = UUID.randomUUID();
        inactiveUserId = UUID.randomUUID();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        activeExternalId = "ext-active-" + suffix;
        inactiveExternalId = "ext-inactive-" + suffix;

        JdbcTemplate jt = new JdbcTemplate(dataSource);
        jt.update("INSERT INTO tenants (id, code, name, display_name, status) VALUES (?, ?, 'Tenant A', 'Tenant A', 'ACTIVE')", tenantId, "TEST_A_" + suffix);
        jt.update("INSERT INTO tenants (id, code, name, display_name, status) VALUES (?, ?, 'Tenant B', 'Tenant B', 'ACTIVE')", tenantBId, "TEST_B_" + suffix);

        jt.update("INSERT INTO users (id, tenant_id, external_id, username, email, status) VALUES (?, ?, ?, ?, ?, 'ACTIVE')",
            activeUserId, tenantId, activeExternalId, "active_user_" + suffix, "active+" + suffix + "@example.com");
        jt.update("INSERT INTO users (id, tenant_id, external_id, username, email, status) VALUES (?, ?, ?, ?, ?, 'INACTIVE')",
            inactiveUserId, tenantId, inactiveExternalId, "inactive_user_" + suffix, "inactive+" + suffix + "@example.com");
    }

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void resolveActiveUser_returnsCanonicalUuidForActiveUser() {
        IdentityResolutionService.ResolvedUserIdentity identity =
            identityResolutionService.resolveActiveUser(activeExternalId);

        assertThat(identity).isNotNull();
        assertThat(identity.userId()).isEqualTo(activeUserId);
        assertThat(identity.tenantId()).isEqualTo(tenantId);
        assertThat(identity.externalId()).isEqualTo(activeExternalId);
        assertThat(identity.status()).isEqualTo("ACTIVE");
    }

    @Test
    void resolveActiveUser_throwsForUnknownSubject() {
        assertThatThrownBy(() -> identityResolutionService.resolveActiveUser("unknown-sub"))
            .isInstanceOf(IdentityResolutionService.IdentityResolutionException.class)
            .hasMessageContaining("No local user mapped");
    }

    @Test
    void resolveActiveUser_throwsForInactiveUser() {
        assertThatThrownBy(() -> identityResolutionService.resolveActiveUser(inactiveExternalId))
            .isInstanceOf(IdentityResolutionService.IdentityResolutionException.class)
            .hasMessageContaining("not active");
    }

    @Test
    void resolveActiveUser_usesDatabaseFunctionWhenAvailable() {
        // Verify the function exists and works
        List<IdentityResolutionService.ResolvedUserIdentity> results = jdbcTemplate.query(
            "SELECT user_id, tenant_id, status, email, username FROM resolve_active_user_identity(?)",
            (rs, rowNum) -> new IdentityResolutionService.ResolvedUserIdentity(
                rs.getObject("user_id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                activeExternalId,
                rs.getString("status"),
                rs.getString("email"),
                rs.getString("username")
            ),
            activeExternalId
        );

        assertThat(results).hasSize(1);
        assertThat(results.get(0).userId()).isEqualTo(activeUserId);
        assertThat(results.get(0).status()).isEqualTo("ACTIVE");
    }

    @Test
    void rlsContext_initializedWithinTransaction() throws SQLException {
        TenantContext.setCurrentTenantId(tenantId.toString());
        TenantContext.setCurrentUserId(activeUserId.toString());

        String[] values = new TransactionTemplate(transactionManager).execute(status ->
            jdbcTemplate.queryForObject(
                "SELECT current_setting('app.current_tenant_id'), current_setting('app.current_user_id')",
                (rs, rowNum) -> new String[] {rs.getString(1), rs.getString(2)}));

        assertThat(values).containsExactly(tenantId.toString(), activeUserId.toString());
    }

    @Test
    void rlsContext_clearedOnConnectionClose() throws SQLException {
        TenantContext.setCurrentTenantId(tenantId.toString());
        TenantContext.setCurrentUserId(activeUserId.toString());

        String inTransaction = new TransactionTemplate(transactionManager).execute(status ->
            jdbcTemplate.queryForObject("SELECT current_setting('app.current_tenant_id')", String.class));
        assertThat(inTransaction).isEqualTo(tenantId.toString());

        TenantContext.clear();

        // Get a new connection from the pool (may be the same physical connection)
        try (Connection conn = dataSource.getConnection()) {
            // Context should be cleared
            String tenantCtx = getCurrentSetting(conn, "app.current_tenant_id", true);
            assertThat(tenantCtx).isEmpty();
        }
    }

    @Test
    void connectionPoolReuse_doesNotLeakContext() throws SQLException {
        // Request 1: Set context for User A
        TenantContext.setCurrentTenantId(tenantId.toString());
        TenantContext.setCurrentUserId(activeUserId.toString());
        String firstTenant = new TransactionTemplate(transactionManager).execute(status ->
            jdbcTemplate.queryForObject("SELECT current_setting('app.current_tenant_id')", String.class));
        assertThat(firstTenant).isEqualTo(tenantId.toString());
        TenantContext.clear();

        // Request 2: No context (connection may be reused from pool)
        try (Connection conn2 = dataSource.getConnection()) {
            String tenantCtx = getCurrentSetting(conn2, "app.current_tenant_id", true);
            assertThat(tenantCtx).isEmpty();
        }

        // Request 3: Set context for different tenant
        TenantContext.setCurrentTenantId(tenantBId.toString());
        TenantContext.setCurrentUserId(activeUserId.toString());
        String thirdTenant = new TransactionTemplate(transactionManager).execute(status ->
            jdbcTemplate.queryForObject("SELECT current_setting('app.current_tenant_id')", String.class));
        assertThat(thirdTenant).isEqualTo(tenantBId.toString());
        TenantContext.clear();
    }

    @Test
    void transactionRollback_clearsRlsContext() throws SQLException {
        TenantContext.setCurrentTenantId(tenantId.toString());
        TenantContext.setCurrentUserId(activeUserId.toString());

        new TransactionTemplate(transactionManager).execute(status -> {
            String currentTenant = jdbcTemplate.queryForObject(
                "SELECT current_setting('app.current_tenant_id')", String.class);
            assertThat(currentTenant).isEqualTo(tenantId.toString());
            status.setRollbackOnly();
            return null;
        });

        // After rollback, get new connection and verify context is cleared
        try (Connection conn2 = dataSource.getConnection()) {
            String tenantCtx = getCurrentSetting(conn2, "app.current_tenant_id", true);
            assertThat(tenantCtx).isEmpty();
        }
    }

    @Test
    void missingContext_failsClosed() throws SQLException {
        // Invalid context must fail transaction creation rather than being
        // written to a pooled session or used by a protected query.
        TenantContext.setCurrentTenantId("not-a-uuid");

        assertThatThrownBy(() -> {
            new TransactionTemplate(transactionManager).execute(status -> jdbcTemplate.queryForObject("SELECT 1", Integer.class));
        }).hasMessageContaining("Failed to initialize transaction-local RLS context");
    }

    private String getCurrentSetting(Connection conn, String settingName) throws SQLException {
        return getCurrentSetting(conn, settingName, false);
    }

    private String getCurrentSetting(Connection conn, String settingName, boolean allowNull) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT current_setting(?, ?)")) {
            ps.setString(1, settingName);
            ps.setBoolean(2, allowNull);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString(1);
            }
            return null;
        }
    }
}
