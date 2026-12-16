package com.retail.platform.security;

import com.retail.platform.config.DatabaseConfig;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdentityResolutionAndRlsContextUnitTests {

    @Mock
    private UserRepository userRepository;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void resolvesExternalSubjectToCanonicalLocalUserUuid() {
        UUID localUserId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        String externalSub = "kc-sub-12345";

        User user = buildUser(localUserId, tenantId, externalSub, "ACTIVE");
        when(userRepository.findAllByExternalId(externalSub)).thenReturn(List.of(user));

        IdentityResolutionService service = new IdentityResolutionService(userRepository);
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter(service);

        Jwt jwt = buildJwt(externalSub, tenantId.toString(), List.of("STORE_MANAGER"));
        Authentication auth = converter.convert(jwt);

        assertThat(auth).isNotNull();
        assertThat(auth.getName()).isEqualTo(localUserId.toString());
        assertThat(auth.getName()).isNotEqualTo(externalSub);
        assertThat(auth.getPrincipal()).isSameAs(jwt);

        JwtAuthenticationConverter.JwtPrincipal principal = JwtAuthenticationConverter.extractJwtPrincipal(auth);
        assertThat(principal).isNotNull();
        assertThat(principal.userId()).isEqualTo(localUserId.toString());
        assertThat(principal.tenantId()).isEqualTo(tenantId.toString());
        assertThat(principal.externalId()).isEqualTo(externalSub);
    }

    @Test
    void rejectsUnknownExternalSubject() {
        when(userRepository.findAllByExternalId("unknown-sub")).thenReturn(List.of());

        IdentityResolutionService service = new IdentityResolutionService(userRepository);
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter(service);
        Jwt jwt = buildJwt("unknown-sub", null, List.of("STAFF"));

        assertThatThrownBy(() -> converter.convert(jwt))
            .isInstanceOf(IdentityResolutionService.IdentityResolutionException.class)
            .hasMessageContaining("No local user mapped");
    }

    @Test
    void rejectsInactiveLocalUser() {
        UUID localUserId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        User inactive = buildUser(localUserId, tenantId, "kc-inactive", "INACTIVE");
        when(userRepository.findAllByExternalId("kc-inactive")).thenReturn(List.of(inactive));

        IdentityResolutionService service = new IdentityResolutionService(userRepository);
        assertThatThrownBy(() -> service.resolveActiveUser("kc-inactive"))
            .isInstanceOf(IdentityResolutionService.IdentityResolutionException.class)
            .hasMessageContaining("not active");
    }

    @Test
    void rejectsAmbiguousIdentityMapping() {
        UUID tenantId = UUID.randomUUID();
        User u1 = buildUser(UUID.randomUUID(), tenantId, "kc-dup", "ACTIVE");
        User u2 = buildUser(UUID.randomUUID(), tenantId, "kc-dup", "ACTIVE");
        when(userRepository.findAllByExternalId("kc-dup")).thenReturn(List.of(u1, u2));

        IdentityResolutionService service = new IdentityResolutionService(userRepository);
        assertThatThrownBy(() -> service.resolveActiveUser("kc-dup"))
            .isInstanceOf(IdentityResolutionService.IdentityResolutionException.class)
            .hasMessageContaining("Ambiguous");
    }

    @Test
    void rejectsTenantClaimMismatchForNonSuperAdmin() {
        UUID localUserId = UUID.randomUUID();
        UUID userTenantId = UUID.randomUUID();
        UUID claimedTenantId = UUID.randomUUID();
        User user = buildUser(localUserId, userTenantId, "kc-sub-1", "ACTIVE");
        when(userRepository.findAllByExternalId("kc-sub-1")).thenReturn(List.of(user));

        IdentityResolutionService service = new IdentityResolutionService(userRepository);
        assertThatThrownBy(() -> service.resolveActiveUser("kc-sub-1", claimedTenantId.toString(), List.of("STORE_MANAGER")))
            .isInstanceOf(IdentityResolutionService.IdentityResolutionException.class)
            .hasMessageContaining("does not match user tenant");
    }

    @Test
    void applyRlsContextFailsClosedOnInvalidUuidAndSqlException() throws Exception {
        Connection conn = mock(Connection.class);
        assertThatThrownBy(() -> DatabaseConfig.applyRlsContext(
            conn, true, "not-a-uuid", null, null, null, null, null, null, null, false
        )).isInstanceOf(SQLException.class)
          .hasMessageContaining("Invalid UUID");

        PreparedStatement ps = mock(PreparedStatement.class);
        when(conn.prepareStatement(anyString())).thenReturn(ps);
        when(ps.execute()).thenThrow(new SQLException("DB error"));

        assertThatThrownBy(() -> DatabaseConfig.applyRlsContext(
            conn, true, UUID.randomUUID().toString(), UUID.randomUUID().toString(),
            null, null, null, null, null, null, false
        )).isInstanceOf(SQLException.class)
          .hasMessageContaining("DB error");
    }

    @Test
    void missingRlsContextUsesTransactionLocalEmptySentinels() throws Exception {
        Connection conn = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        when(conn.prepareStatement(anyString())).thenReturn(ps);

        DatabaseConfig.applyRlsContext(conn, true, null, null, null, null, null, null, null, null, null);

        verify(ps).setString(1, "");
        verify(ps).setBoolean(2, true);
        verify(ps).setString(3, "");
        verify(ps).setBoolean(4, true);
        verify(ps).setString(5, "");
        verify(ps).setBoolean(6, true);
        verify(ps).setString(17, "");
        verify(ps).setBoolean(18, true);
        verify(ps).execute();
    }

    private User buildUser(UUID id, UUID tenantId, String externalId, String status) {
        Tenant t = new Tenant();
        t.setId(tenantId);
        User u = new User();
        u.setId(id);
        u.setTenant(t);
        u.setExternalId(externalId);
        u.setStatus(status);
        u.setEmail("user@example.com");
        u.setUsername("user");
        return u;
    }

    private Jwt buildJwt(String sub, String tenantId, List<String> roles) {
        Jwt.Builder builder = Jwt.withTokenValue("mock-token")
            .header("alg", "RS256")
            .claim("sub", sub)
            .claim("preferred_username", "user")
            .claim("email", "user@example.com")
            .claim("realm_access", Map.of("roles", roles))
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(300));
        if (tenantId != null) {
            builder.claim("tenant_id", tenantId);
        }
        return builder.build();
    }
}
