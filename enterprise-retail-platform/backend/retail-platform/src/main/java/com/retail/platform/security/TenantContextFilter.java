package com.retail.platform.security;

import com.retail.platform.organization.Region;
import com.retail.platform.organization.Country;
import com.retail.platform.organization.LegalEntity;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
            var auth = SecurityContextHolder.getContext().getAuthentication();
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
            // Skip validation for unauthenticated requests on public endpoints (login, refresh, etc.)
            String storeId = request.getHeader("X-Store-ID");
            UUID priorStoreId = TenantContext.getCurrentStoreIdAsUuid();
            if (storeId != null && !storeId.isBlank()) {
                try {
                    UUID storeUuid = UUID.fromString(storeId); // Validate UUID format
                    // Only validate store access if user is authenticated
                    if (principal != null) {
                        // Only apply store context if user has access to this store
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
                        // For unauthenticated requests, ignore the X-Store-ID header
                        log.debug("Ignoring X-Store-ID header for unauthenticated request");
                    }
                } catch (IllegalArgumentException e) {
                    log.warn("Rejected request with malformed store context");
                    response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid store context");
                    return;
                }
            }

            // Populate RLS context variables from store context and user permissions
            String headerStoreId = request.getHeader("X-Store-ID");
            populateRlsContext(headerStoreId, priorStoreId);

            filterChain.doFilter(request, response);
        } finally {
            // Clear context after request
            StoreContextService.clearRequestContext();
            TenantContext.clear();
        }
    }

    /**
     * Populate additional RLS context variables needed by PostgreSQL policies:
     * - app.current_region_id
     * - app.current_country_id
     * - app.current_legal_entity_id
     * - app.current_user_roles
     * - app.current_user_permissions
     * - app.is_cross_store_request
     */
    private void populateRlsContext(String headerStoreId, UUID priorStoreId) {
        UUID storeId = TenantContext.getCurrentStoreIdAsUuid();
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        if (storeId != null) {
            // Get store details and populate region, country, legal entity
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
            // Get user roles as comma-separated string
            Set<String> roles = authorizationService.resolvePermissions().stream()
                .filter(p -> p.startsWith("ROLE_"))
                .map(p -> p.substring(5))
                .collect(Collectors.toSet());
            if (!roles.isEmpty()) {
                TenantContext.setCurrentUserRoles(String.join(",", roles));
            }

            // Get user permissions as comma-separated string
            Set<String> permissions = authorizationService.resolvePermissions().stream()
                .filter(p -> !p.startsWith("ROLE_"))
                .collect(Collectors.toSet());
            if (!permissions.isEmpty()) {
                TenantContext.setCurrentUserPermissions(String.join(",", permissions));
            }
        }

        // Check if this is a cross-store request (X-Store-ID header was provided and differs from user's default)
        boolean isCrossStore = headerStoreId != null && !headerStoreId.isBlank()
            && priorStoreId != null && !priorStoreId.equals(storeId);
        TenantContext.setCurrentCrossStoreRequest(isCrossStore);
    }
}
