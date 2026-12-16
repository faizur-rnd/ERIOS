package com.retail.platform.database;

import com.retail.platform.config.DatabaseConfig;
import com.retail.platform.tenancy.TenantContext;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprehensive real PostgreSQL + pgvector RLS integration tests using non-superuser role `retail_app_user`.
 * Covers:
 * - Fresh Flyway V1-V13 migrations & upgrade migration path (V1-V12 -> V13)
 * - Missing / empty / invalid context denial
 * - Cross-tenant isolation (Tenant A vs Tenant B)
 * - Multi-store isolation within a single tenant (User A1 -> STR_A1, User A2 -> STR_A2)
 * - Region-level & Country-level access
 * - Corporate/Tenant admin role access within tenant boundary
 * - Revoked store assignment denial
 * - HikariCP single-connection pool reuse isolation via DatabaseConfig.wrapWithRlsContext
 */
class PostgresRlsIntegrationTest {

    private static final String JDBC_URL = resolveJdbcUrl();
    private static final String ADMIN_USER = System.getProperty("rls.test.jdbc.user", "postgres");
    private static final String ADMIN_PASS = System.getProperty("rls.test.jdbc.password", "postgres");

    private static String resolveJdbcUrl() {
        String propUrl = System.getProperty("rls.test.jdbc.url");
        if (propUrl != null && !propUrl.isBlank()) {
            return propUrl;
        }
        String envUrl = System.getenv("RLS_TEST_DB_URL");
        if (envUrl != null && !envUrl.isBlank()) {
            return envUrl;
        }
        String port = System.getProperty("rls.db.port", System.getenv().getOrDefault("RLS_DB_PORT", "5436"));
        return "jdbc:postgresql://localhost:" + port + "/retail_platform_rls_test";
    }

    private static UUID tenantA;
    private static UUID tenantB;
    private static UUID countryA;
    private static UUID countryB;
    private static UUID regionA1;
    private static UUID regionA2;
    private static UUID userA1;
    private static UUID userA2;
    private static UUID userRevoked;
    private static UUID userB1;
    private static UUID storeA1;
    private static UUID storeA2;
    private static UUID storeB1;

    @BeforeAll
    static void migrateAndSeed() throws Exception {
        Assumptions.assumeTrue("1".equals(System.getenv("RLS_TEST_DISPOSABLE")),
            "Set RLS_TEST_DISPOSABLE=1 only for a disposable PostgreSQL instance created for this test run.");
        String databaseName = JDBC_URL.substring(JDBC_URL.lastIndexOf('/') + 1).split("[?]", 2)[0];
        Assumptions.assumeTrue(databaseName.matches("retail_platform_rls_test_[A-Za-z0-9_]+"),
            "RLS tests require a unique database named retail_platform_rls_test_<run-id>.");

        try (Connection probe = DriverManager.getConnection(JDBC_URL, ADMIN_USER, ADMIN_PASS)) {
            assertThat(probe.isValid(2)).isTrue();
            try (Statement statement = probe.createStatement();
                 ResultSet identity = statement.executeQuery("SELECT current_database(), current_user")) {
                assertThat(identity.next()).isTrue();
                assertThat(identity.getString(1)).isEqualTo(databaseName);
                assertThat(identity.getString(2)).isEqualTo(ADMIN_USER);
            }
        } catch (SQLException e) {
            Assumptions.assumeTrue(false, "Disposable PostgreSQL+pgvector test instance unavailable: " + e.getMessage());
        }

        // SAFETY: Flyway clean() is destructive and requires explicit system property confirmation
        // This test will NOT run against production databases. The cleanDisabled flag is only
        // set to false when explicitly allowed via system property.
        Assumptions.assumeTrue("1".equals(System.getenv("RLS_TEST_ALLOW_CLEAN")),
            "Flyway clean requires RLS_TEST_ALLOW_CLEAN=1 and a uniquely named disposable test database.");

        // First test upgrade path: migrate V1..V12, then V13
        Flyway flywayBase = Flyway.configure()
            .dataSource(JDBC_URL, ADMIN_USER, ADMIN_PASS)
            .locations("classpath:db/migration")
            .target("12")
            .cleanDisabled(false)
            .load();
        flywayBase.clean();
        var baseResult = flywayBase.migrate();
        assertThat(baseResult.migrationsExecuted).isEqualTo(12);

        Flyway flywayUpgrade = Flyway.configure()
            .dataSource(JDBC_URL, ADMIN_USER, ADMIN_PASS)
            .locations("classpath:db/migration")
            .load();
        var upgradeResult = flywayUpgrade.migrate();
        assertThat(upgradeResult.migrationsExecuted).isGreaterThanOrEqualTo(4);

        tenantA = UUID.randomUUID();
        tenantB = UUID.randomUUID();
        countryA = UUID.randomUUID();
        countryB = UUID.randomUUID();
        regionA1 = UUID.randomUUID();
        regionA2 = UUID.randomUUID();
        userA1 = UUID.randomUUID();
        userA2 = UUID.randomUUID();
        userRevoked = UUID.randomUUID();
        userB1 = UUID.randomUUID();
        storeA1 = UUID.randomUUID();
        storeA2 = UUID.randomUUID();
        storeB1 = UUID.randomUUID();

        UUID leA = UUID.randomUUID();
        UUID leB = UUID.randomUUID();

        try (Connection conn = DriverManager.getConnection(JDBC_URL, ADMIN_USER, ADMIN_PASS);
             Statement st = conn.createStatement()) {

            st.execute("DO $$ BEGIN " +
                "IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'retail_app_user') THEN " +
                "CREATE ROLE retail_app_user LOGIN PASSWORD 'app_pass' NOSUPERUSER NOCREATEDB NOCREATEROLE; " +
                "END IF; END $$;");
            try (ResultSet role = st.executeQuery(
                    "SELECT rolsuper, rolbypassrls, rolcreatedb, rolcreaterole FROM pg_roles WHERE rolname = 'retail_app_user'")) {
                assertThat(role.next()).isTrue();
                assertThat(role.getBoolean(1)).isFalse();
                assertThat(role.getBoolean(2)).isFalse();
                assertThat(role.getBoolean(3)).isFalse();
                assertThat(role.getBoolean(4)).isFalse();
            }
            st.execute("GRANT USAGE ON SCHEMA public TO retail_app_user;");
            st.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO retail_app_user;");
            st.execute("GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO retail_app_user;");

            st.execute(String.format(
                "INSERT INTO tenants (id, code, name, display_name, status) VALUES " +
                "('%s', 'TENANT_A', 'Tenant A', 'Tenant A', 'ACTIVE'), " +
                "('%s', 'TENANT_B', 'Tenant B', 'Tenant B', 'ACTIVE');",
                tenantA, tenantB
            ));

            st.execute(String.format(
                "INSERT INTO countries (id, tenant_id, code, name, currency_code, language_code, timezone) VALUES " +
                "('%s', '%s', 'SA', 'Saudi Arabia', 'SAR', 'ar', 'Asia/Riyadh'), " +
                "('%s', '%s', 'AE', 'United Arab Emirates', 'AED', 'ar', 'Asia/Dubai');",
                countryA, tenantA, countryB, tenantB
            ));

            st.execute(String.format(
                "INSERT INTO legal_entities (id, tenant_id, country_id, code, legal_name) VALUES " +
                "('%s', '%s', '%s', 'LE_A', 'Legal A LLC'), " +
                "('%s', '%s', '%s', 'LE_B', 'Legal B LLC');",
                leA, tenantA, countryA, leB, tenantB, countryB
            ));

            st.execute(String.format(
                "INSERT INTO regions (id, tenant_id, legal_entity_id, code, name) VALUES " +
                "('%s', '%s', '%s', 'REG_A1', 'Region A1'), " +
                "('%s', '%s', '%s', 'REG_A2', 'Region A2');",
                regionA1, tenantA, leA,
                regionA2, tenantA, leA
            ));

            st.execute(String.format(
                "INSERT INTO users (id, tenant_id, external_id, username, email, status) VALUES " +
                "('%s', '%s', 'ext-a1', 'user_a1', 'a1@example.com', 'ACTIVE'), " +
                "('%s', '%s', 'ext-a2', 'user_a2', 'a2@example.com', 'ACTIVE'), " +
                "('%s', '%s', 'ext-rev', 'user_rev', 'rev@example.com', 'ACTIVE'), " +
                "('%s', '%s', 'ext-b1', 'user_b1', 'b1@example.com', 'ACTIVE');",
                userA1, tenantA,
                userA2, tenantA,
                userRevoked, tenantA,
                userB1, tenantB
            ));

            st.execute(String.format(
                "INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status) VALUES " +
                "('%s', '%s', '%s', 'MEMBER', 'ACTIVE'), " +
                "('%s', '%s', '%s', 'MEMBER', 'ACTIVE'), " +
                "('%s', '%s', '%s', 'MEMBER', 'ACTIVE'), " +
                "('%s', '%s', '%s', 'MEMBER', 'ACTIVE');",
                UUID.randomUUID(), tenantA, userA1,
                UUID.randomUUID(), tenantA, userA2,
                UUID.randomUUID(), tenantA, userRevoked,
                UUID.randomUUID(), tenantB, userB1));

            st.execute(String.format(
                "INSERT INTO stores (id, tenant_id, legal_entity_id, region_id, code, name, status) VALUES " +
                "('%s', '%s', '%s', '%s', 'STR_A1', 'Store A1', 'ACTIVE'), " +
                "('%s', '%s', '%s', '%s', 'STR_A2', 'Store A2', 'ACTIVE'), " +
                "('%s', '%s', '%s', NULL, 'STR_B1', 'Store B1', 'ACTIVE');",
                storeA1, tenantA, leA, regionA1,
                storeA2, tenantA, leA, regionA2,
                storeB1, tenantB, leB
            ));

            st.execute(String.format(
                "INSERT INTO user_store_assignments (id, tenant_id, user_id, store_id, role, is_active) VALUES " +
                "('%s', '%s', '%s', '%s', 'MANAGER', true), " +
                "('%s', '%s', '%s', '%s', 'MANAGER', true), " +
                "('%s', '%s', '%s', '%s', 'STAFF', false), " +
                "('%s', '%s', '%s', '%s', 'MANAGER', true);",
                UUID.randomUUID(), tenantA, userA1, storeA1,
                UUID.randomUUID(), tenantA, userA2, storeA2,
                UUID.randomUUID(), tenantA, userRevoked, storeA1,
                UUID.randomUUID(), tenantB, userB1, storeB1
            ));

            UUID productId = UUID.randomUUID();
            st.execute(String.format(
                "INSERT INTO products (id, tenant_id, sku, name) VALUES ('%s', '%s', 'AI-RLS-TEST', 'AI RLS test product')",
                productId, tenantA));
            st.execute(String.format(
                "INSERT INTO ai_documents (tenant_id, store_id, title, content, content_hash, source_type) VALUES " +
                "('%s', '%s', 'Store A1 doc', 'A1 private', 'hash-a1', 'MANUAL'), " +
                "('%s', '%s', 'Store A2 doc', 'A2 private', 'hash-a2', 'MANUAL');",
                tenantA, storeA1, tenantA, storeA2));
            st.execute(String.format(
                "INSERT INTO ai_document_chunks (document_id, tenant_id, chunk_index, content) " +
                "SELECT id, tenant_id, 0, content FROM ai_documents WHERE title IN ('Store A1 doc', 'Store A2 doc');"));
            st.execute(String.format(
                "INSERT INTO ai_store_tasks (tenant_id, store_id, title) VALUES ('%s', '%s', 'A1 task'), ('%s', '%s', 'A2 task');" +
                "INSERT INTO ai_store_shifts (tenant_id, store_id, shift_date, start_time, end_time) " +
                "VALUES ('%s', '%s', CURRENT_DATE, '09:00', '17:00'), ('%s', '%s', CURRENT_DATE, '09:00', '17:00');" +
                "INSERT INTO ai_reorder_recommendations (tenant_id, store_id, product_id, current_stock, predicted_demand, reorder_point, safety_stock, recommended_order_qty) " +
                "VALUES ('%s', '%s', '%s', 1, 5, 3, 2, 10), ('%s', '%s', '%s', 1, 5, 3, 2, 10);" +
                "INSERT INTO ai_transfer_recommendations (tenant_id, source_store_id, target_store_id, product_id, source_current_stock, target_current_stock, recommended_transfer_qty) " +
                "VALUES ('%s', '%s', '%s', '%s', 10, 1, 2);" +
                "INSERT INTO ai_forecasts (tenant_id, store_id, forecast_type, model_name, horizon_days, frequency, forecast_start_date, forecast_end_date, predictions) " +
                "VALUES ('%s', '%s', 'DEMAND', 'test', 7, 'DAILY', CURRENT_DATE, CURRENT_DATE + 7, '[]'), ('%s', '%s', 'DEMAND', 'test', 7, 'DAILY', CURRENT_DATE, CURRENT_DATE + 7, '[]');" +
                "INSERT INTO ai_forecast_models (tenant_id, store_id, model_name, model_version, model_type) " +
                "VALUES ('%s', '%s', 'test', '1', 'ARIMA'), ('%s', '%s', 'test', '1', 'ARIMA');" +
                "INSERT INTO ai_search_queries (tenant_id, user_id, store_id, query_text) " +
                "VALUES ('%s', '%s', '%s', 'A1 search'), ('%s', '%s', '%s', 'A2 search');" +
                "INSERT INTO ai_kpi_snapshots (tenant_id, store_id, kpi_name, period_start, period_end) " +
                "VALUES ('%s', '%s', 'SALES', CURRENT_DATE - 1, CURRENT_DATE), ('%s', '%s', 'SALES', CURRENT_DATE - 1, CURRENT_DATE);",
                tenantA, storeA1, tenantA, storeA2,
                tenantA, storeA1, tenantA, storeA2,
                tenantA, storeA1, productId, tenantA, storeA2, productId,
                tenantA, storeA1, storeA2, productId,
                tenantA, storeA1, tenantA, storeA2,
                tenantA, storeA1, tenantA, storeA2,
                tenantA, userA1, storeA1, tenantA, userA2, storeA2,
                tenantA, storeA1, tenantA, storeA2));
        }
    }

    @AfterEach
    void clearTenantContext() {
        TenantContext.clear();
    }

    @Test
    void missingOrInvalidContextDeniesAllStoreRows() throws Exception {
        assertThat(queryStores(null, null, null, null, null)).isEmpty();
        assertThat(queryStores(UUID.randomUUID().toString(), UUID.randomUUID().toString(), null, null, null)).isEmpty();
    }

    @Test
    void crossTenantAndMultiStoreIsolationWithinTenant() throws Exception {
        assertThat(queryStores(tenantA.toString(), userA1.toString(), null, null, null)).containsExactly("STR_A1");
        assertThat(queryStores(tenantA.toString(), userA2.toString(), null, null, null)).containsExactly("STR_A2");
        assertThat(queryStores(tenantB.toString(), userB1.toString(), null, null, null)).containsExactly("STR_B1");
    }

    @Test
    void revokedStoreAssignmentDeniesAccess() throws Exception {
        assertThat(queryStores(tenantA.toString(), userRevoked.toString(), null, null, null)).isEmpty();
    }

    @Test
    void aiRowsRequireAssignedStoreAndChunksInheritDocumentScope() throws Exception {
        List<String> storeScopedTables = List.of(
            "ai_documents", "ai_store_tasks", "ai_store_shifts", "ai_reorder_recommendations",
            "ai_forecasts", "ai_forecast_models", "ai_kpi_snapshots"
        );
        for (String table : storeScopedTables) {
            assertThat(queryAiCount(table, tenantA, userA1, storeA1))
                .as("assigned user sees own store in %s", table).isEqualTo(1);
            assertThat(queryAiCount(table, tenantA, userA1, storeA2))
                .as("unassigned store context is denied for %s", table).isZero();
            assertThat(queryAiCount(table, tenantA, userA2, storeA1))
                .as("another user's store is denied for %s", table).isZero();
        }

        assertThat(queryAiCount("ai_document_chunks", tenantA, userA1, storeA1)).isEqualTo(1);
        assertThat(queryAiCount("ai_document_chunks", tenantA, userA1, storeA2)).isZero();
        assertThat(queryAiCount("ai_search_queries", tenantA, userA1, storeA1)).isEqualTo(1);
        assertThat(queryAiCount("ai_search_queries", tenantA, userA1, storeA2)).isZero();
        assertThat(queryAiCount("ai_transfer_recommendations", tenantA, userA1, storeA1)).isZero();
        assertThat(queryAiCount("ai_transfer_recommendations", tenantA, userA2, storeA2)).isZero();
        assertThat(queryAiCount("ai_documents", null, null, null)).isZero();
    }

    @Test
    void regionCountryAndCorporateAdminScopeAccess() throws Exception {
        // Region-level context in Tenant A sees only stores in Region A1
        assertThat(queryStores(tenantA.toString(), userRevoked.toString(), regionA1.toString(), null, null))
            .containsExactly("STR_A1");

        // Country-level context in Tenant A sees all Tenant A stores in Country A, never Tenant B
        assertThat(queryStores(tenantA.toString(), userRevoked.toString(), null, countryA.toString(), null))
            .containsExactly("STR_A1", "STR_A2");

        // Tenant Admin role sees all Tenant A stores, never Tenant B
        assertThat(queryStores(tenantA.toString(), userRevoked.toString(), null, null, "TENANT_ADMIN"))
            .containsExactly("STR_A1", "STR_A2");
    }

    @Test
    void hikariConnectionPoolReuseNeverLeaksPreviousContext() throws Exception {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(JDBC_URL);
        cfg.setUsername("retail_app_user");
        cfg.setPassword("app_pass");
        cfg.setMaximumPoolSize(1);
        cfg.setMinimumIdle(1);

        try (HikariDataSource rawPool = new HikariDataSource(cfg)) {
            DataSource rlsDataSource = DatabaseConfig.wrapWithRlsContext(rawPool);
            org.springframework.jdbc.core.JdbcTemplate jdbc = new org.springframework.jdbc.core.JdbcTemplate(rlsDataSource);
            org.springframework.transaction.support.TransactionTemplate tx = new org.springframework.transaction.support.TransactionTemplate(
                new org.springframework.jdbc.datasource.DataSourceTransactionManager(rlsDataSource));

            // Request 1: Tenant A / User A1
            TenantContext.setCurrentTenantId(tenantA.toString());
            TenantContext.setCurrentUserId(userA1.toString());
            List<String> tenantAStores = tx.execute(status -> {
                try {
                    DatabaseConfig.applyCurrentContext(
                        org.springframework.jdbc.datasource.DataSourceUtils.getConnection(rlsDataSource), true);
                    return jdbc.query("SELECT code FROM stores ORDER BY code", (rs, rowNum) -> rs.getString(1));
                } catch (SQLException e) {
                    throw new IllegalStateException("Failed to initialize transaction-local RLS context", e);
                }
            });
            assertThat(tenantAStores).containsExactly("STR_A1");
            TenantContext.clear();

            // Request 2: Unauthenticated / no context reuses the SAME single pooled connection
            try (Connection c2 = rlsDataSource.getConnection()) {
                assertThat(readStoreCodes(c2)).isEmpty();
            }

            // Request 3: Tenant B / User B1 reuses the SAME single pooled connection
            TenantContext.setCurrentTenantId(tenantB.toString());
            TenantContext.setCurrentUserId(userB1.toString());
            List<String> tenantBStores = tx.execute(status -> {
                try {
                    DatabaseConfig.applyCurrentContext(
                        org.springframework.jdbc.datasource.DataSourceUtils.getConnection(rlsDataSource), true);
                    return jdbc.query("SELECT code FROM stores ORDER BY code", (rs, rowNum) -> rs.getString(1));
                } catch (SQLException e) {
                    throw new IllegalStateException("Failed to initialize transaction-local RLS context", e);
                }
            });
            assertThat(tenantBStores).containsExactly("STR_B1");
            TenantContext.clear();
        }
    }

    private List<String> queryStores(String tenantId, String userId, String regionId, String countryId, String roles) throws SQLException {
        try (Connection conn = DriverManager.getConnection(JDBC_URL, "retail_app_user", "app_pass")) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT set_config('app.current_tenant_id', ?, false), " +
                    "set_config('app.current_user_id', ?, false), " +
                    "set_config('app.current_region_id', ?, false), " +
                    "set_config('app.current_country_id', ?, false), " +
                    "set_config('app.current_user_roles', ?, false)")) {
                if (tenantId != null) ps.setString(1, tenantId); else ps.setNull(1, Types.VARCHAR);
                if (userId != null) ps.setString(2, userId); else ps.setNull(2, Types.VARCHAR);
                if (regionId != null) ps.setString(3, regionId); else ps.setNull(3, Types.VARCHAR);
                if (countryId != null) ps.setString(4, countryId); else ps.setNull(4, Types.VARCHAR);
                if (roles != null) ps.setString(5, roles); else ps.setNull(5, Types.VARCHAR);
                ps.execute();
            }
            return readStoreCodes(conn);
        }
    }

    private long queryAiCount(String table, UUID tenantId, UUID userId, UUID storeId) throws SQLException {
        List<String> allowedTables = List.of(
            "ai_documents", "ai_document_chunks", "ai_store_tasks", "ai_store_shifts",
            "ai_reorder_recommendations", "ai_transfer_recommendations", "ai_forecasts",
            "ai_forecast_models", "ai_search_queries", "ai_kpi_snapshots");
        if (!allowedTables.contains(table)) {
            throw new IllegalArgumentException("Unapproved AI RLS test table: " + table);
        }
        try (Connection conn = DriverManager.getConnection(JDBC_URL, "retail_app_user", "app_pass")) {
            conn.setAutoCommit(false);
            DatabaseConfig.applyRlsContext(
                conn, true,
                tenantId != null ? tenantId.toString() : null,
                userId != null ? userId.toString() : null,
                storeId != null ? storeId.toString() : null,
                null, null, null, null, null, false);
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
                assertThat(rs.next()).isTrue();
                long count = rs.getLong(1);
                conn.commit();
                return count;
            }
        }
    }

    private List<String> readStoreCodes(Connection conn) throws SQLException {
        List<String> codes = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT code FROM stores ORDER BY code")) {
            while (rs.next()) {
                codes.add(rs.getString("code"));
            }
        }
        return codes;
    }
}
