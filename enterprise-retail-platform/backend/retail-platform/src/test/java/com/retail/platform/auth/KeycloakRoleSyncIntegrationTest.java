package com.retail.platform.auth;

import com.retail.platform.identity.KeycloakRoleMapping;
import com.retail.platform.identity.KeycloakRoleMappingRepository;
import com.retail.platform.identity.Role;
import com.retail.platform.identity.RoleAssignmentAudit;
import com.retail.platform.identity.RoleAssignmentAuditRepository;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.identity.UserRole;
import com.retail.platform.identity.UserRoleRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for Keycloak role synchronization with manual grant preservation (R8).
 *
 * Tests:
 * - Keycloak-sourced roles are granted on sync
 * - Manual grants are preserved during sync
 * - Keycloak-sourced roles are revoked when removed from Keycloak
 * - Manual grants prevent revocation of equivalent Keycloak roles
 * - Audit trail is created for all role changes
 *
 * To run: set RLS_TEST_DB_URL, RLS_TEST_DB_USER, RLS_TEST_DB_PASSWORD env vars
 * to point to a clean PostgreSQL instance, and RLS_TEST_DISPOSABLE=1
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RLS_TEST_DISPOSABLE", matches = "1")
class KeycloakRoleSyncIntegrationTest {

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> requiredTestSetting("RLS_TEST_DB_URL"));
        registry.add("spring.datasource.username", () -> requiredTestSetting("RLS_TEST_DB_USER"));
        registry.add("spring.datasource.password", () -> requiredTestSetting("RLS_TEST_DB_PASSWORD"));
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "2");
        registry.add("spring.datasource.hikari.minimum-idle", () -> "1");
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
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
    private KeycloakService keycloakService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleAssignmentAuditRepository auditRepository;

    @Autowired
    private KeycloakRoleMappingRepository mappingRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static UUID tenantId;
    private static UUID userId;
    private static UUID storeManagerRoleId;
    private static UUID regionManagerRoleId;
    private static String externalId;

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

        // Run migrations
        Flyway flyway = Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .load();
        flyway.migrate();

        // Seed test data
        tenantId = UUID.randomUUID();
        userId = UUID.randomUUID();
        storeManagerRoleId = UUID.randomUUID();
        regionManagerRoleId = UUID.randomUUID();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        externalId = "ext-test-" + suffix;

        JdbcTemplate jt = new JdbcTemplate(dataSource);
        jt.update("INSERT INTO tenants (id, code, name, display_name, status) VALUES (?, ?, 'Test Tenant', 'Test Tenant', 'ACTIVE')",
            tenantId, "TEST_" + suffix);

        jt.update("INSERT INTO users (id, tenant_id, external_id, username, email, status) VALUES (?, ?, ?, ?, ?, 'ACTIVE')",
            userId, tenantId, externalId, "testuser_" + suffix, "test+" + suffix + "@example.com");

        // Create roles
        jt.update("INSERT INTO roles (id, tenant_id, code, name, is_system) VALUES (?, ?, 'STORE_MANAGER', 'Store Manager', false)",
            storeManagerRoleId, tenantId);
        jt.update("INSERT INTO roles (id, tenant_id, code, name, is_system) VALUES (?, ?, 'REGION_MANAGER', 'Region Manager', false)",
            regionManagerRoleId, tenantId);

        // Create Keycloak role mappings
        jt.update("""
            INSERT INTO keycloak_role_mappings (id, tenant_id, keycloak_role_code, keycloak_client_id, local_role_id, scope_type, is_active)
            VALUES (?, ?, 'keycloak-store-manager', NULL, ?, 'TENANT', true)
            """, UUID.randomUUID(), tenantId, storeManagerRoleId);

        jt.update("""
            INSERT INTO keycloak_role_mappings (id, tenant_id, keycloak_role_code, keycloak_client_id, local_role_id, scope_type, is_active)
            VALUES (?, ?, 'keycloak-region-manager', 'retail-platform-backend', ?, 'REGION', true)
            """, UUID.randomUUID(), tenantId, regionManagerRoleId);
    }

    @AfterEach
    void cleanup() {
        // Clear any active user roles for clean test state
        userRoleRepository.findByUserId(userId).forEach(ur -> {
            ur.setActive(false);
            userRoleRepository.save(ur);
        });
    }

    @Test
    void syncUser_grantsKeycloakRolesWhenMappingExists() {
        // Given: User with no roles
        assertThat(userRoleRepository.findActiveByUserId(userId)).isEmpty();

        // When: Sync with Keycloak user info containing mapped realm role
        KeycloakService.KeycloakUserInfo userInfo = createUserInfo(
            externalId,
            List.of("keycloak-store-manager"),  // realm role
            Map.of()  // no client roles
        );

        keycloakService.syncUser(userInfo, "dummy-token");

        // Then: Keycloak-sourced role should be granted
        List<UserRole> roles = userRoleRepository.findActiveByUserId(userId);
        assertThat(roles).hasSize(1);
        UserRole ur = roles.get(0);
        assertThat(ur.getRole().getCode()).isEqualTo("STORE_MANAGER");
        assertThat(ur.getAssignmentSource()).isEqualTo(UserRole.AssignmentSource.KEYCLOAK);
        assertThat(ur.getKeycloakRoleCode()).isEqualTo("keycloak-store-manager");
        assertThat(ur.getLastSyncedAt()).isNotNull();
    }

    @Test
    void syncUser_preservesManualGrants() {
        // Given: User has a MANUAL grant for STORE_MANAGER
        grantManualRole(userId, storeManagerRoleId, AuthorizationService.ScopeType.TENANT, tenantId);

        // When: Sync with Keycloak user info containing the same role
        KeycloakService.KeycloakUserInfo userInfo = createUserInfo(
            externalId,
            List.of("keycloak-store-manager"),
            Map.of()
        );

        keycloakService.syncUser(userInfo, "dummy-token");

        // Then: Manual grant should be preserved (not duplicated, not revoked)
        List<UserRole> roles = userRoleRepository.findByUserId(userId);
        assertThat(roles).hasSize(1);
        UserRole ur = roles.get(0);
        assertThat(ur.getAssignmentSource()).isEqualTo(UserRole.AssignmentSource.MANUAL);
        assertThat(ur.getRole().getCode()).isEqualTo("STORE_MANAGER");
    }

    @Test
    void syncUser_revokesKeycloakRolesNotInKeycloak() {
        // Given: User has a Keycloak-sourced role
        grantKeycloakRole(userId, storeManagerRoleId, "keycloak-store-manager",
            AuthorizationService.ScopeType.TENANT, tenantId);

        // When: Sync with Keycloak user info WITHOUT that role
        KeycloakService.KeycloakUserInfo userInfo = createUserInfo(
            externalId,
            List.of(),  // no realm roles
            Map.of()    // no client roles
        );

        keycloakService.syncUser(userInfo, "dummy-token");

        // Then: Keycloak-sourced role should be revoked
        List<UserRole> activeRoles = userRoleRepository.findActiveByUserId(userId);
        assertThat(activeRoles).isEmpty();

        // But inactive role should still exist for audit
        List<UserRole> allRoles = userRoleRepository.findByUserId(userId);
        assertThat(allRoles).hasSize(1);
        assertThat(allRoles.get(0).getActive()).isFalse();
    }

    @Test
    void syncUser_manualGrantPreventsRevocationOfEquivalentKeycloakRole() {
        // Given: User has BOTH a manual grant AND a Keycloak-sourced grant for same role
        grantManualRole(userId, storeManagerRoleId, AuthorizationService.ScopeType.TENANT, tenantId);
        grantKeycloakRole(userId, storeManagerRoleId, "keycloak-store-manager",
            AuthorizationService.ScopeType.TENANT, tenantId);

        // When: Sync with Keycloak user info WITHOUT that role
        KeycloakService.KeycloakUserInfo userInfo = createUserInfo(
            externalId,
            List.of(),
            Map.of()
        );

        keycloakService.syncUser(userInfo, "dummy-token");

        // Then: Manual grant should still be active (Keycloak one revoked but manual preserved)
        List<UserRole> activeRoles = userRoleRepository.findActiveByUserId(userId);
        assertThat(activeRoles).hasSize(1);
        UserRole ur = activeRoles.get(0);
        assertThat(ur.getAssignmentSource()).isEqualTo(UserRole.AssignmentSource.MANUAL);
        assertThat(ur.getRole().getCode()).isEqualTo("STORE_MANAGER");
    }

    @Test
    void syncUser_auditsRoleChanges() {
        // Given: User with no roles
        // When: Grant a Keycloak role
        KeycloakService.KeycloakUserInfo userInfo = createUserInfo(
            externalId,
            List.of("keycloak-store-manager"),
            Map.of()
        );

        keycloakService.syncUser(userInfo, "dummy-token");

        // Then: Audit entry should exist for GRANT
        List<RoleAssignmentAudit> audits = auditRepository.findByUserIdOrderByPerformedAtDesc(userId);
        assertThat(audits).hasSize(1);
        assertThat(audits.get(0).getAction()).isEqualTo(RoleAssignmentAudit.Action.GRANTED);
        assertThat(audits.get(0).getAssignmentSource()).isEqualTo(UserRole.AssignmentSource.KEYCLOAK);
        assertThat(audits.get(0).getRoleCode()).isEqualTo("STORE_MANAGER");

        // When: Revoke the role
        userInfo = createUserInfo(externalId, List.of(), Map.of());
        keycloakService.syncUser(userInfo, "dummy-token");

        // Then: Audit entry should exist for REVOKED
        audits = auditRepository.findByUserIdOrderByPerformedAtDesc(userId);
        assertThat(audits).hasSize(2);
        assertThat(audits.get(0).getAction()).isEqualTo(RoleAssignmentAudit.Action.REVOKED);
        assertThat(audits.get(0).getAssignmentSource()).isEqualTo(UserRole.AssignmentSource.KEYCLOAK);
    }

    @Test
    void syncUser_handlesClientRoles() {
        // Given: Mapping for client role
        // When: Sync with Keycloak user info containing client role
        KeycloakService.KeycloakUserInfo userInfo = createUserInfo(
            externalId,
            List.of(),  // no realm roles
            Map.of("retail-platform-backend", List.of("keycloak-region-manager"))
        );

        keycloakService.syncUser(userInfo, "dummy-token");

        // Then: Client role should be mapped and granted
        List<UserRole> roles = userRoleRepository.findActiveByUserId(userId);
        assertThat(roles).hasSize(1);
        UserRole ur = roles.get(0);
        assertThat(ur.getRole().getCode()).isEqualTo("REGION_MANAGER");
        assertThat(ur.getAssignmentSource()).isEqualTo(UserRole.AssignmentSource.KEYCLOAK);
        assertThat(ur.getKeycloakRoleCode()).isEqualTo("keycloak-region-manager");
    }

    @Test
    void syncUser_doesNotCreateDuplicateKeycloakRoles() {
        // Given: User already has Keycloak-sourced role
        grantKeycloakRole(userId, storeManagerRoleId, "keycloak-store-manager",
            AuthorizationService.ScopeType.TENANT, tenantId);

        // When: Sync again with same Keycloak roles
        KeycloakService.KeycloakUserInfo userInfo = createUserInfo(
            externalId,
            List.of("keycloak-store-manager"),
            Map.of()
        );

        keycloakService.syncUser(userInfo, "dummy-token");

        // Then: Should not create duplicate
        List<UserRole> roles = userRoleRepository.findActiveByUserId(userId);
        assertThat(roles).hasSize(1);

        // And last_synced_at should be updated
        UserRole ur = roles.get(0);
        assertThat(ur.getLastSyncedAt()).isNotNull();
    }

    // ============================================================================
    // Helper Methods
    // ============================================================================

    private KeycloakService.KeycloakUserInfo createUserInfo(String sub, List<String> realmRoles, Map<String, List<String>> clientRoles) {
        KeycloakService.KeycloakUserInfo info = new KeycloakService.KeycloakUserInfo();
        info.setSub(sub);
        info.setPreferredUsername("testuser");
        info.setEmail("test@example.com");
        info.setGivenName("Test");
        info.setFamilyName("User");
        info.setPhoneNumber("+1234567890");
        info.setLocale("en");
        info.setZoneinfo("UTC");

        KeycloakService.KeycloakRealmAccess realmAccess = new KeycloakService.KeycloakRealmAccess();
        realmAccess.setRoles(realmRoles);
        info.setRealmAccess(realmAccess);

        Map<String, KeycloakService.KeycloakResourceAccess> resourceAccess = new HashMap<>();
        for (Map.Entry<String, List<String>> entry : clientRoles.entrySet()) {
            KeycloakService.KeycloakResourceAccess ra = new KeycloakService.KeycloakResourceAccess();
            ra.setRoles(entry.getValue());
            resourceAccess.put(entry.getKey(), ra);
        }
        info.setResourceAccess(resourceAccess);

        return info;
    }

    private void grantManualRole(UUID userId, UUID roleId, AuthorizationService.ScopeType scopeType, UUID scopeId) {
        UserRole ur = new UserRole();
        User user = new User();
        user.setId(userId);
        ur.setUser(user);

        Role role = new Role();
        role.setId(roleId);
        ur.setRole(role);

        ur.setScopeType(scopeType);
        ur.setScopeId(scopeId);
        ur.setActive(true);
        ur.setAssignmentSource(UserRole.AssignmentSource.MANUAL);
        userRoleRepository.save(ur);
    }

    private void grantKeycloakRole(UUID userId, UUID roleId, String keycloakRoleCode,
                                    AuthorizationService.ScopeType scopeType, UUID scopeId) {
        UserRole ur = new UserRole();
        User user = new User();
        user.setId(userId);
        ur.setUser(user);

        Role role = new Role();
        role.setId(roleId);
        ur.setRole(role);

        ur.setScopeType(scopeType);
        ur.setScopeId(scopeId);
        ur.setActive(true);
        ur.setAssignmentSource(UserRole.AssignmentSource.KEYCLOAK);
        ur.setKeycloakRoleCode(keycloakRoleCode);
        ur.setLastSyncedAt(java.time.Instant.now().minusSeconds(100));
        userRoleRepository.save(ur);
    }
}