package com.retail.platform.security;

import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreContextService;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class TenantContextFilter extends OncePerRequestFilter {

    private final AuthorizationService authorizationService;
    private final StoreRepository storeRepository;
    private final StoreContextService storeContextService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            boolean isPlatformSuperAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_PLATFORM_SUPER_ADMIN".equals(a.getAuthority()));

            // Extract canonical user ID and tenant ID from authenticated JWT principal
            JwtAuthenticationConverter.JwtPrincipal principal = JwtAuthenticationConverter.extractJwtPrincipal(auth);
            if (principal != null) {
                try {
                    if (principal.userId() != null) {
                        UUID.fromString(principal.userId());
                        TenantContext.setCurrentUserId(principal.userId());
                    }
                    if (principal.tenantId() != null) {
                        UUID.fromString(principal.tenantId());
                        TenantContext.setCurrentTenantId(principal.tenantId());
                    }
                } catch (IllegalArgumentException e) {
                    log.warn("Rejected principal with non-UUID identity/tenant context");
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid identity context");
                    return;
                }
            }

            // Only allow X-Tenant-ID header override for platform super admins or unauthenticated public routes
            String headerTenantId = request.getHeader("X-Tenant-ID");
            if (headerTenantId != null && !headerTenantId.isBlank()) {
                if (isPlatformSuperAdmin || (principal == null && TenantContext.getCurrentTenantId() == null)) {
                    try {
                        UUID.fromString(headerTenantId);
                        TenantContext.setCurrentTenantId(headerTenantId);
                    } catch (IllegalArgumentException e) {
                        log.warn("Invalid tenant ID in header: {}", headerTenantId);
                    }
                }
            }

            // Extract store ID from header (for store context switching) - VALIDATE ACCESS
            String storeId = request.getHeader("X-Store-ID");
            UUID priorStoreId = TenantContext.getCurrentStoreIdAsUuid();
            if (storeId != null && !storeId.isBlank()) {
                try {
                    UUID storeUuid = UUID.fromString(storeId);
                    if (principal != null) {
                        if (authorizationService.canAccessStore(storeUuid)) {
                            Store store = storeRepository.findById(storeUuid).orElseThrow();
                            String countryId = store.getRegion() != null && store.getRegion().getCountry() != null
                                ? store.getRegion().getCountry().getId().toString() : null;
                            TenantContext.setStoreScope(storeUuid.toString(),
                                store.getRegion() != null ? store.getRegion().getId().toString() : null,
                                countryId,
                                store.getLegalEntity() != null ? store.getLegalEntity().getId().toString() : null);
                        } else {
                            log.warn("Rejected request with unauthorized store context");
                            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Store access denied");
                            return;
                        }
                    } else {
                        log.debug("Ignoring X-Store-ID header for unauthenticated request");
                    }
                } catch (IllegalArgumentException e) {
                    log.warn("Rejected request with malformed store context");
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid store context");
                    return;
                }
            }

            // Populate RLS context variables and structured logging MDC
            populateRlsContext(auth, storeId, priorStoreId);
            populateMdc();

            filterChain.doFilter(request, response);
        } finally {
            StoreContextService.clearRequestContext();
            TenantContext.clear();
            MDC.remove("tenantId");
            MDC.remove("userId");
            MDC.remove("storeId");
            MDC.remove("requestId");
        }
    }

    /**
     * Populate RLS context variables needed by PostgreSQL policies:
     * - app.current_region_id
     * - app.current_country_id
     * - app.current_legal_entity_id
     * - app.current_user_roles (from DB Role assignments + Spring Security ROLE_* authorities)
     * - app.current_user_permissions
     * - app.is_cross_store_request
     */
    private void populateRlsContext(Authentication auth, String headerStoreId, UUID priorStoreId) {
        UUID storeId = TenantContext.getCurrentStoreIdAsUuid();
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        if (storeId != null) {
            storeRepository.findById(storeId).ifPresent(store -> {
                if (store.getRegion() != null) {
                    TenantContext.setCurrentRegionId(store.getRegion().getId().toString());
                    if (store.getRegion().getCountry() != null) {
                        TenantContext.setCurrentCountryId(store.getRegion().getCountry().getId().toString());
                    }
                }
                if (store.getLegalEntity() != null) {
                    TenantContext.setCurrentLegalEntityId(store.getLegalEntity().getId().toString());
                }
            });
        }

        if (userId != null && tenantId != null) {
            Set<String> roles = new LinkedHashSet<>();

            if (auth != null && auth.getAuthorities() != null) {
                for (GrantedAuthority authority : auth.getAuthorities()) {
                    String name = authority.getAuthority();
                    if (name != null && name.startsWith("ROLE_")) {
                        roles.add(name.substring(5));
                    }
                }
            }

            List<String> dbRoles = authorizationService.getUserRoleCodes(userId);
            if (dbRoles != null) {
                roles.addAll(dbRoles);
            }

            if (!roles.isEmpty()) {
                TenantContext.setCurrentUserRoles(String.join(",", roles));
            }

            Set<String> permissions = authorizationService.resolvePermissions();
            if (permissions != null && !permissions.isEmpty()) {
                TenantContext.setCurrentUserPermissions(String.join(",", permissions));
            }
        }

        boolean isCrossStore = headerStoreId != null && !headerStoreId.isBlank()
            && priorStoreId != null && !priorStoreId.equals(storeId);
        TenantContext.setCurrentCrossStoreRequest(isCrossStore);
    }

    private void populateMdc() {
        String requestId = RequestIdFilter.getCurrentRequestId();
        if (requestId != null) {
            MDC.put("requestId", requestId);
        }
        if (TenantContext.getCurrentTenantId() != null) {
            MDC.put("tenantId", TenantContext.getCurrentTenantId());
        }
        if (TenantContext.getCurrentUserId() != null) {
            MDC.put("userId", TenantContext.getCurrentUserId());
        }
        if (TenantContext.getCurrentStoreId() != null) {
            MDC.put("storeId", TenantContext.getCurrentStoreId());
        }
    }
}
