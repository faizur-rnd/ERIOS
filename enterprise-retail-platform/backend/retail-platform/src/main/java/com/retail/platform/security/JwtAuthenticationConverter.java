package com.retail.platform.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final IdentityResolutionService identityResolutionService;

    @Autowired
    public JwtAuthenticationConverter(IdentityResolutionService identityResolutionService) {
        this.identityResolutionService = identityResolutionService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        List<String> roleNames = authorities.stream()
            .map(GrantedAuthority::getAuthority)
            .filter(a -> a.startsWith("ROLE_"))
            .map(a -> a.substring(5))
            .toList();

        String externalSubject = jwt.getClaimAsString("sub");
        String claimedTenantId = jwt.getClaimAsString("tenant_id");
        IdentityResolutionService.ResolvedUserIdentity identity =
            identityResolutionService.resolveActiveUser(externalSubject, claimedTenantId, roleNames);

        List<String> permissions = jwt.getClaimAsStringList("permissions");
        String email = identity.email() != null ? identity.email() : jwt.getClaimAsString("email");
        String username = identity.username() != null ? identity.username() : jwt.getClaimAsString("preferred_username");

        JwtPrincipal principal = new JwtPrincipal(
            identity.userId().toString(),
            identity.tenantId().toString(),
            email,
            username,
            roleNames,
            permissions,
            externalSubject
        );
        return new ResolvedJwtAuthenticationToken(jwt, authorities, principal);
    }

    public static JwtPrincipal extractJwtPrincipal(Authentication auth) {
        if (auth == null) {
            return null;
        }
        if (auth instanceof ResolvedJwtAuthenticationToken resolved) {
            return resolved.getResolvedPrincipal();
        }
        if (auth.getPrincipal() instanceof JwtPrincipal principal) {
            return principal;
        }
        if (auth.getDetails() instanceof JwtPrincipal principal) {
            return principal;
        }
        return null;
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        List<String> realmRoles = new ArrayList<>();
        List<String> flatRealmRoles = jwt.getClaimAsStringList("realm_access.roles");
        if (flatRealmRoles != null) {
            realmRoles.addAll(flatRealmRoles);
        }
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> nestedRoles) {
            nestedRoles.stream().map(Object::toString).forEach(realmRoles::add);
        }
        List<String> directRoles = jwt.getClaimAsStringList("roles");
        if (directRoles != null) {
            realmRoles.addAll(directRoles);
        }
        List<GrantedAuthority> realmAuthorities = realmRoles.stream()
            .distinct()
            .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
            .collect(Collectors.toList());

        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        List<GrantedAuthority> clientAuthorities = List.of();
        if (resourceAccess != null) {
            clientAuthorities = resourceAccess.values().stream()
                .filter(Map.class::isInstance)
                .flatMap(client -> {
                    Object rolesObj = ((Map<?, ?>) client).get("roles");
                    if (rolesObj instanceof Collection<?> roles) {
                        return roles.stream().map(Object::toString);
                    }
                    return Stream.empty();
                })
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toList());
        }

        List<String> permissions = jwt.getClaimAsStringList("permissions");
        List<GrantedAuthority> permissionAuthorities = permissions != null ? permissions.stream()
            .map(perm -> new SimpleGrantedAuthority("PERM_" + perm))
            .collect(Collectors.toList()) : List.of();

        String scope = jwt.getClaimAsString("scope");
        List<GrantedAuthority> scopeAuthorities = scope != null && !scope.isBlank() ? List.of(scope.split(" "))
            .stream()
            .filter(s -> !s.isBlank())
            .map(s -> new SimpleGrantedAuthority("SCOPE_" + s))
            .collect(Collectors.toList()) : List.of();

        return Stream.of(realmAuthorities, clientAuthorities, permissionAuthorities, scopeAuthorities)
            .flatMap(Collection::stream)
            .collect(Collectors.toList());
    }

    public static class ResolvedJwtAuthenticationToken extends JwtAuthenticationToken {
        private final JwtPrincipal resolvedPrincipal;

        public ResolvedJwtAuthenticationToken(
                Jwt jwt,
                Collection<? extends GrantedAuthority> authorities,
                JwtPrincipal resolvedPrincipal) {
            super(jwt, authorities, resolvedPrincipal.userId());
            this.resolvedPrincipal = resolvedPrincipal;
        }

        public JwtPrincipal getResolvedPrincipal() {
            return resolvedPrincipal;
        }
    }

    public record JwtPrincipal(
        String userId,
        String tenantId,
        String email,
        String username,
        List<String> roles,
        List<String> permissions,
        String externalId
    ) {
        public JwtPrincipal(
            String userId,
            String tenantId,
            String email,
            String username,
            List<String> roles,
            List<String> permissions
        ) {
            this(userId, tenantId, email, username, roles, permissions, null);
        }
    }
}
