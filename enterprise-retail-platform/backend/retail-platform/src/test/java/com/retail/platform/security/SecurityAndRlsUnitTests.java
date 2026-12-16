package com.retail.platform.security;

import com.retail.platform.auth.RateLimitService;
import com.retail.platform.auth.RefreshTokenService;
import com.retail.platform.identity.CrossStorePermissionRepository;
import com.retail.platform.identity.PermissionRepository;
import com.retail.platform.identity.RoleRepository;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.identity.UserRoleRepository;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreContextService;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityAndRlsUnitTests {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PermissionRepository permissionRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private CrossStorePermissionRepository crossStorePermissionRepository;
    @Mock private AuditService auditService;
    @Mock private StoreRepository storeRepository;
    @Mock private RefreshTokenService.RefreshTokenRepository refreshTokenRepository;
    @Mock private RateLimitService rateLimitService;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
        StoreContextService.clearRequestContext();
    }

    @Test
    void authorizationServiceDeniesByDefaultAndAuditsWhenContextMissing() {
        AuthorizationService service = new AuthorizationService(
            userRepository, roleRepository, permissionRepository,
            userRoleRepository, crossStorePermissionRepository, auditService, storeRepository
        );

        boolean allowed = service.hasPermission("stores:read", AuthorizationService.ScopeType.TENANT, null);

        assertThat(allowed).isFalse();
        verify(auditService).logAuthorizationEvent(
            isNull(), isNull(), eq("stores:read"),
            eq(AuthorizationService.ScopeType.TENANT), isNull(),
            eq(false), eq("No user/tenant context")
        );
    }

    @Test
    void securityExpressionsReadsJwtAuthenticationConverterPrincipal() {
        UUID userId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        var principal = new JwtAuthenticationConverter.JwtPrincipal(
            userId.toString(), tenantId.toString(), "user@example.com", "user",
            List.of("TENANT_ADMIN"), List.of()
        );
        var auth = new UsernamePasswordAuthenticationToken(
            principal, "token", List.of(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);

        AuthorizationService authzService = mock(AuthorizationService.class);
        SecurityExpressions expr = new SecurityExpressions(authzService);

        assertThat(expr.isCurrentTenant(tenantId.toString())).isTrue();
        assertThat(expr.isCurrentTenant(UUID.randomUUID().toString())).isFalse();
        assertThat(expr.isSelf(userId)).isTrue();
        assertThat(expr.isSelf(UUID.randomUUID())).isFalse();
    }

    @Test
    void tenantContextFilterIgnoresSpoofedTenantHeaderForNonSuperAdminAndClearsContext() throws Exception {
        UUID jwtUserId = UUID.randomUUID();
        UUID jwtTenantId = UUID.randomUUID();
        UUID spoofedTenantId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        var principal = new JwtAuthenticationConverter.JwtPrincipal(
            jwtUserId.toString(), jwtTenantId.toString(), "staff@example.com", "staff",
            List.of("STAFF"), List.of()
        );
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(
                principal, "token", List.of(new SimpleGrantedAuthority("ROLE_STAFF"))
            )
        );

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/stores");
        request.addHeader("X-Tenant-ID", spoofedTenantId.toString());
        request.addHeader("X-Store-ID", storeId.toString());
        MockHttpServletResponse response = new MockHttpServletResponse();

        AuthorizationService authz = mock(AuthorizationService.class);
        StoreContextService storeCtx = mock(StoreContextService.class);
        when(authz.canAccessStore(storeId)).thenReturn(true);
        Tenant tenant = new Tenant();
        tenant.setId(jwtTenantId);
        Store store = new Store();
        store.setId(storeId);
        store.setTenant(tenant);
        when(storeRepository.findById(storeId)).thenReturn(Optional.of(store));
        TenantContextFilter filter = new TenantContextFilter(authz, storeRepository, storeCtx);
        final String[] observedTenant = new String[1];
        final String[] observedUser = new String[1];
        final String[] observedStore = new String[1];

        FilterChain chain = (req, res) -> {
            observedTenant[0] = TenantContext.getCurrentTenantId();
            observedUser[0] = TenantContext.getCurrentUserId();
            observedStore[0] = TenantContext.getCurrentStoreId();
        };

        filter.doFilter(request, response, chain);

        assertThat(observedTenant[0]).isEqualTo(jwtTenantId.toString());
        assertThat(observedUser[0]).isEqualTo(jwtUserId.toString());
        assertThat(observedStore[0]).isEqualTo(storeId.toString());
        assertThat(TenantContext.getCurrentTenantId()).isNull();
        assertThat(TenantContext.getCurrentUserId()).isNull();
        assertThat(TenantContext.getCurrentStoreId()).isNull();
    }

    @Test
    void rateLimitFilterReturns429WhenLimitExceeded() throws Exception {
        doThrow(new RateLimitService.RateLimitExceededException(
            "Rate limit exceeded", "auth:login", "ip:127.0.0.1", 10, 60, 10L
        )).when(rateLimitService).checkLimit(eq("auth:login"), anyString(), eq(10), eq(60));

        RateLimitFilter filter = new RateLimitFilter(rateLimitService);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        request.setRemoteAddr("127.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getContentAsString()).contains("RATE_LIMIT_EXCEEDED");
        verifyNoInteractions(chain);
    }

    @Test
    void refreshTokenReplayRevokesAllActiveUserTokens() {
        RefreshTokenService service = new RefreshTokenService(refreshTokenRepository, userRepository);
        UUID userId = UUID.randomUUID();
        Tenant tenant = new Tenant();
        tenant.setId(UUID.randomUUID());
        User user = new User();
        user.setId(userId);
        user.setTenant(tenant);
        user.setStatus("ACTIVE");

        RefreshTokenService.RefreshToken rotatedToken = new RefreshTokenService.RefreshToken();
        rotatedToken.setUser(user);
        rotatedToken.setTenantId(tenant.getId());
        rotatedToken.setRevokedAt(Instant.now().minusSeconds(30));
        rotatedToken.setRevocationReason("ROTATED");

        RefreshTokenService.RefreshToken activeToken = new RefreshTokenService.RefreshToken();
        activeToken.setUser(user);
        activeToken.setTenantId(tenant.getId());
        activeToken.setExpiresAt(Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(anyString()))
            .thenReturn(Optional.empty());
        when(refreshTokenRepository.findByTokenHash(anyString()))
            .thenReturn(Optional.of(rotatedToken));
        when(refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId))
            .thenReturn(List.of(activeToken));

        var result = service.rotateRefreshToken("replayed-raw-token");

        assertThat(result.isSuccess()).isFalse();
        assertThat(activeToken.getRevokedAt()).isNotNull();
        assertThat(activeToken.getRevocationReason()).isEqualTo("TOKEN_REPLAY_DETECTED");
        verify(refreshTokenRepository).save(activeToken);
    }

    @Test
    void refreshTokenRotationSucceedsAndRejectsExpiredToken() {
        RefreshTokenService service = new RefreshTokenService(refreshTokenRepository, userRepository);
        UUID userId = UUID.randomUUID();
        Tenant tenant = new Tenant();
        tenant.setId(UUID.randomUUID());
        User user = new User();
        user.setId(userId);
        user.setTenant(tenant);
        user.setStatus("ACTIVE");

        RefreshTokenService.RefreshToken valid = new RefreshTokenService.RefreshToken();
        valid.setUser(user);
        valid.setTenantId(tenant.getId());
        valid.setDeviceId("dev-1");
        valid.setExpiresAt(Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(anyString()))
            .thenReturn(Optional.of(valid));

        var ok = service.rotateRefreshToken("valid-raw-token");
        assertThat(ok.isSuccess()).isTrue();
        assertThat(ok.getNewRefreshToken()).isNotBlank();
        assertThat(valid.getRevocationReason()).isEqualTo("ROTATED");

        RefreshTokenService.RefreshToken expired = new RefreshTokenService.RefreshToken();
        expired.setUser(user);
        expired.setTenantId(tenant.getId());
        expired.setExpiresAt(Instant.now().minusSeconds(60));
        when(refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(anyString()))
            .thenReturn(Optional.of(expired));

        var fail = service.rotateRefreshToken("expired-raw-token");
        assertThat(fail.isSuccess()).isFalse();
        assertThat(fail.getError()).isEqualTo("Token expired");
    }

    @Test
    void storeContextSwitchValidatesAuthorizationAndPreservesSelection() {
        AuthorizationService authz = mock(AuthorizationService.class);
        StoreContextService service = new StoreContextService(storeRepository, userRepository, authz, auditService);

        UUID tenantId = UUID.randomUUID();
        UUID store1Id = UUID.randomUUID();
        UUID store2Id = UUID.randomUUID();

        Tenant tenant = new Tenant();
        tenant.setId(tenantId);
        tenant.setCode("T1");
        tenant.setName("Tenant 1");

        Store store1 = new Store();
        store1.setId(store1Id);
        store1.setCode("STR-1");
        store1.setName("Store 1");
        store1.setStoreType(Store.StoreType.PHYSICAL);
        store1.setTenant(tenant);

        when(authz.canAccessStore(store1Id)).thenReturn(true);
        when(authz.canAccessStore(store2Id)).thenReturn(false);
        when(storeRepository.findById(store1Id)).thenReturn(Optional.of(store1));

        var ctx = service.switchContext(store1Id);
        assertThat(ctx.getStoreId()).isEqualTo(store1Id);
        // Subsequent getCurrentContext() preserves the selected store rather than auto-switching
        assertThat(service.getCurrentContext().getStoreId()).isEqualTo(store1Id);

        assertThatThrownBy(() -> service.switchContext(store2Id))
            .isInstanceOf(SecurityException.class);
    }
}
