package com.retail.platform.config;

import com.retail.platform.tenancy.TenantContext;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.AuditorAware;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

import javax.sql.DataSource;
import java.util.Properties;

@Configuration
@EnableTransactionManagement
public class DatabaseConfig {

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Value("${spring.datasource.username}")
    private String datasourceUsername;

    @Value("${spring.datasource.password}")
    private String datasourcePassword;

    @Value("${spring.datasource.hikari.maximum-pool-size:20}")
    private int maxPoolSize;

    @Value("${spring.datasource.hikari.minimum-idle:5}")
    private int minIdle;

    @Value("${spring.datasource.hikari.idle-timeout:300000}")
    private long idleTimeout;

    @Value("${spring.datasource.hikari.connection-timeout:20000}")
    private long connectionTimeout;

    @Value("${spring.datasource.hikari.leak-detection-threshold:60000}")
    private long leakDetectionThreshold;

    @Value("${spring.jpa.properties.hibernate.format_sql:false}")
    private boolean hibernateFormatSql;

    @Value("${spring.jpa.properties.hibernate.use_sql_comments:false}")
    private boolean hibernateUseSqlComments;

    @Bean
    @Primary
    public DataSource dataSource() {
        String resolvedUrl = datasourceUrl != null ? datasourceUrl.trim() : "";
        String resolvedUser = datasourceUsername;
        String resolvedPass = datasourcePassword;

        // Support libpq-style URLs (postgresql://user:pass@host/db?...) pasted from Neon
        if (resolvedUrl.startsWith("postgres://")) {
            resolvedUrl = "postgresql://" + resolvedUrl.substring("postgres://".length());
        }
        if (resolvedUrl.startsWith("postgresql://")) {
            try {
                java.net.URI uri = java.net.URI.create(resolvedUrl);
                String userInfo = uri.getUserInfo();
                if (userInfo != null && userInfo.contains(":")) {
                    int sep = userInfo.indexOf(':');
                    if (resolvedUser == null || resolvedUser.isBlank() || "postgres".equals(resolvedUser)) {
                        resolvedUser = java.net.URLDecoder.decode(userInfo.substring(0, sep), java.nio.charset.StandardCharsets.UTF_8);
                    }
                    if (resolvedPass == null || resolvedPass.isBlank() || "postgres".equals(resolvedPass)) {
                        resolvedPass = java.net.URLDecoder.decode(userInfo.substring(sep + 1), java.nio.charset.StandardCharsets.UTF_8);
                    }
                }
                StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
                if (uri.getPort() > 0) {
                    jdbc.append(":").append(uri.getPort());
                }
                if (uri.getRawPath() != null) {
                    jdbc.append(uri.getRawPath());
                }
                if (uri.getRawQuery() != null && !uri.getRawQuery().isBlank()) {
                    jdbc.append("?").append(uri.getRawQuery());
                }
                resolvedUrl = jdbc.toString();
            } catch (Exception ignored) {
                resolvedUrl = "jdbc:" + resolvedUrl;
            }
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(resolvedUrl);
        config.setUsername(resolvedUser);
        config.setPassword(resolvedPass);
        config.setMaximumPoolSize(maxPoolSize);
        config.setMinimumIdle(minIdle);
        config.setIdleTimeout(idleTimeout);
        config.setConnectionTimeout(connectionTimeout);
        config.setLeakDetectionThreshold(leakDetectionThreshold);
        config.setPoolName("RetailPlatform-HikariCP");
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");

        HikariDataSource hikariDataSource = new HikariDataSource(config);
        return wrapWithRlsContext(hikariDataSource);
    }

    @Bean
    @Profile("prod")
    public ApplicationRunner productionDatabaseSecurityGuard(
            DataSource dataSource,
            @Value("${app.auth.native.jwt-secret:${app.security.jwt.secret:}}") String jwtSecret) {
        return (ApplicationArguments arguments) -> {
            if (datasourceUsername == null || datasourceUsername.isBlank()
                    || "postgres".equalsIgnoreCase(datasourceUsername)) {
                throw new IllegalStateException(
                    "Production requires SPRING_DATASOURCE_USERNAME to identify a dedicated non-superuser role");
            }
            if (datasourcePassword == null || datasourcePassword.isBlank()
                    || "postgres".equals(datasourcePassword)) {
                throw new IllegalStateException(
                    "Production requires a non-default SPRING_DATASOURCE_PASSWORD");
            }
            if (jwtSecret == null || jwtSecret.isBlank()
                    || jwtSecret.length() < 32
                    || jwtSecret.contains("change-me")) {
                throw new IllegalStateException(
                    "Production requires APP_AUTH_NATIVE_JWT_SECRET or APP_JWT_SECRET with at least 32 characters");
            }

            try (java.sql.Connection connection = dataSource.getConnection();
                 java.sql.PreparedStatement statement = connection.prepareStatement(
                     "SELECT rolsuper, rolbypassrls FROM pg_roles WHERE rolname = current_user");
                 java.sql.ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalStateException("Unable to verify the production database role");
                }
                if (result.getBoolean("rolsuper") || result.getBoolean("rolbypassrls")) {
                    throw new IllegalStateException(
                        "Production database role must not be a superuser or have BYPASSRLS");
                }
            } catch (java.sql.SQLException e) {
                throw new IllegalStateException("Unable to verify production RLS database role", e);
            }
        };
    }

    public static DataSource wrapWithRlsContext(DataSource delegate) {
        return new org.springframework.jdbc.datasource.DelegatingDataSource(delegate) {
            @Override
            public java.sql.Connection getConnection() throws java.sql.SQLException {
                java.sql.Connection conn = super.getConnection();
                return initializeAndWrap(conn);
            }

            @Override
            public java.sql.Connection getConnection(String username, String password) throws java.sql.SQLException {
                java.sql.Connection conn = super.getConnection(username, password);
                return initializeAndWrap(conn);
            }

            private java.sql.Connection initializeAndWrap(java.sql.Connection conn) throws java.sql.SQLException {
                try {
                    // Checkout only scrubs pooled session state. Identity and scope are
                    // installed by the transaction manager after the transaction begins.
                    clearRlsContext(conn);
                    return wrapConnection(conn);
                } catch (java.sql.SQLException e) {
                    try {
                        conn.close();
                    } catch (java.sql.SQLException suppressed) {
                        e.addSuppressed(suppressed);
                    }
                    throw e;
                }
            }

            private java.sql.Connection wrapConnection(java.sql.Connection raw) {
                return (java.sql.Connection) java.lang.reflect.Proxy.newProxyInstance(
                    java.sql.Connection.class.getClassLoader(),
                    new Class<?>[] { java.sql.Connection.class },
                    (proxy, method, args) -> {
                        if ("close".equals(method.getName())) {
                            try {
                                if (!raw.isClosed()) {
                                    if (!raw.getAutoCommit()) {
                                        raw.rollback();
                                    }
                                    clearRlsContext(raw);
                                }
                            } catch (java.sql.SQLException cleanupEx) {
                                try {
                                    raw.abort(Runnable::run);
                                } catch (Exception ignored) {
                                }
                                throw cleanupEx;
                            }
                        }
                        try {
                            return method.invoke(raw, args);
                        } catch (java.lang.reflect.InvocationTargetException e) {
                            throw e.getTargetException();
                        }
                    }
                );
            }
        };
    }

    public static void applyCurrentContext(java.sql.Connection conn, boolean isLocal) throws java.sql.SQLException {
        applyRlsContext(
            conn,
            isLocal,
            TenantContext.getCurrentTenantId(),
            TenantContext.getCurrentUserId(),
            TenantContext.getCurrentStoreId(),
            TenantContext.getCurrentRegionId(),
            TenantContext.getCurrentCountryId(),
            TenantContext.getCurrentLegalEntityId(),
            TenantContext.getCurrentUserRoles(),
            TenantContext.getCurrentUserPermissions(),
            TenantContext.isCurrentCrossStoreRequest(),
            TenantContext.isBootstrapMode()
        );
    }

    private static void clearRlsContext(java.sql.Connection conn) throws java.sql.SQLException {
        applyRlsContext(conn, false, "", "", "", "", "", "", "", "", false, false);
    }

    public static void applyRlsContext(
            java.sql.Connection conn,
            boolean isLocal,
            String tenantId,
            String userId,
            String storeId,
            String regionId,
            String countryId,
            String legalEntityId,
            String userRoles,
            String userPermissions,
            Boolean isCrossStoreRequest) throws java.sql.SQLException {
        applyRlsContext(
            conn,
            isLocal,
            tenantId,
            userId,
            storeId,
            regionId,
            countryId,
            legalEntityId,
            userRoles,
            userPermissions,
            isCrossStoreRequest,
            null
        );
    }

    private static void applyRlsContext(
            java.sql.Connection conn,
            boolean isLocal,
            String tenantId,
            String userId,
            String storeId,
            String regionId,
            String countryId,
            String legalEntityId,
            String userRoles,
            String userPermissions,
            Boolean isCrossStoreRequest,
            Boolean bootstrapMode) throws java.sql.SQLException {
        validateOptionalUuid(tenantId, "app.current_tenant_id");
        validateOptionalUuid(userId, "app.current_user_id");
        validateOptionalUuid(storeId, "app.current_store_id");
        validateOptionalUuid(regionId, "app.current_region_id");
        validateOptionalUuid(countryId, "app.current_country_id");
        validateOptionalUuid(legalEntityId, "app.current_legal_entity_id");

        String sql = bootstrapMode != null
            ? "SELECT set_config('app.current_tenant_id', ?, ?), " +
              "set_config('app.current_user_id', ?, ?), " +
              "set_config('app.current_store_id', ?, ?), " +
              "set_config('app.current_region_id', ?, ?), " +
              "set_config('app.current_country_id', ?, ?), " +
              "set_config('app.current_legal_entity_id', ?, ?), " +
              "set_config('app.current_user_roles', ?, ?), " +
              "set_config('app.current_user_permissions', ?, ?), " +
              "set_config('app.is_cross_store_request', ?, ?), " +
              "set_config('app.bootstrap_mode', ?, ?)"
            : "SELECT set_config('app.current_tenant_id', ?, ?), " +
              "set_config('app.current_user_id', ?, ?), " +
              "set_config('app.current_store_id', ?, ?), " +
              "set_config('app.current_region_id', ?, ?), " +
              "set_config('app.current_country_id', ?, ?), " +
              "set_config('app.current_legal_entity_id', ?, ?), " +
              "set_config('app.current_user_roles', ?, ?), " +
              "set_config('app.current_user_permissions', ?, ?), " +
              "set_config('app.is_cross_store_request', ?, ?)";

        try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            setNullableString(ps, 1, tenantId);
            ps.setBoolean(2, isLocal);
            setNullableString(ps, 3, userId);
            ps.setBoolean(4, isLocal);
            setNullableString(ps, 5, storeId);
            ps.setBoolean(6, isLocal);
            setNullableString(ps, 7, regionId);
            ps.setBoolean(8, isLocal);
            setNullableString(ps, 9, countryId);
            ps.setBoolean(10, isLocal);
            setNullableString(ps, 11, legalEntityId);
            ps.setBoolean(12, isLocal);
            setNullableString(ps, 13, userRoles);
            ps.setBoolean(14, isLocal);
            setNullableString(ps, 15, userPermissions);
            ps.setBoolean(16, isLocal);
            setNullableString(ps, 17, isCrossStoreRequest != null ? isCrossStoreRequest.toString() : null);
            ps.setBoolean(18, isLocal);
            if (bootstrapMode != null) {
                ps.setString(19, Boolean.TRUE.equals(bootstrapMode) ? "true" : "");
                ps.setBoolean(20, isLocal);
            }
            ps.execute();
        }
    }

    private static void setNullableString(java.sql.PreparedStatement ps, int idx, String value) throws java.sql.SQLException {
        if (value != null && !value.isBlank()) {
            ps.setString(idx, value);
        } else {
            // Empty custom-GUC values are the explicit no-context sentinel used by
            // the policies' NULLIF(current_setting(...), '') checks.
            ps.setString(idx, "");
        }
    }

    private static void validateOptionalUuid(String value, String settingName) throws java.sql.SQLException {
        if (value != null && !value.isBlank()) {
            try {
                java.util.UUID.fromString(value);
            } catch (IllegalArgumentException e) {
                throw new java.sql.SQLException("Invalid UUID for RLS setting " + settingName, e);
            }
        }
    }

    @Bean("auditorAware")
    public AuditorAware<java.util.UUID> auditorAware() {
        return () -> java.util.Optional.ofNullable(TenantContext.getCurrentUserIdAsUuid());
    }

    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
        LocalContainerEntityManagerFactoryBean em = new LocalContainerEntityManagerFactoryBean();
        em.setDataSource(dataSource);
        em.setPackagesToScan("com.retail.platform");

        HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
        vendorAdapter.setGenerateDdl(false);
        vendorAdapter.setShowSql(false);
        em.setJpaVendorAdapter(vendorAdapter);

        Properties properties = new Properties();
        properties.setProperty("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect");
        properties.setProperty("hibernate.format_sql", String.valueOf(hibernateFormatSql));
        properties.setProperty("hibernate.use_sql_comments", String.valueOf(hibernateUseSqlComments));
        properties.setProperty("hibernate.jdbc.time_zone", "UTC");
        properties.setProperty("hibernate.default_batch_fetch_size", "20");
        properties.setProperty("hibernate.jdbc.batch_size", "20");
        properties.setProperty("hibernate.order_inserts", "true");
        properties.setProperty("hibernate.order_updates", "true");
        properties.setProperty("hibernate.batch_versioned_data", "true");
        em.setJpaProperties(properties);

        return em;
    }

    @Bean
    public PlatformTransactionManager transactionManager(LocalContainerEntityManagerFactoryBean entityManagerFactory) {
        JpaTransactionManager transactionManager = new JpaTransactionManager() {
            @Override
            protected void doBegin(Object transaction, org.springframework.transaction.TransactionDefinition definition) {
                super.doBegin(transaction, definition);
                DataSource ds = getDataSource();
                if (ds != null) {
                    Object resource = org.springframework.transaction.support.TransactionSynchronizationManager.getResource(ds);
                    if (resource instanceof org.springframework.jdbc.datasource.ConnectionHolder holder) {
                        try {
                            applyCurrentContext(holder.getConnection(), true);
                        } catch (java.sql.SQLException e) {
                            throw new org.springframework.transaction.CannotCreateTransactionException(
                                "Failed to initialize transaction-local RLS context", e);
                        }
                    }
                }
            }
        };
        transactionManager.setEntityManagerFactory(entityManagerFactory.getObject());
        return transactionManager;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
