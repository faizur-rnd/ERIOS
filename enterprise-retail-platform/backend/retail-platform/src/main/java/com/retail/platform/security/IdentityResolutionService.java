package com.retail.platform.security;

import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Narrowly scoped identity resolution service that maps an external Keycloak subject (sub)
 * to the application's canonical local user UUID and authoritative tenant UUID.
 */
@Service
@Slf4j
public class IdentityResolutionService {

    private static final String RESOLVE_SQL =
        "SELECT user_id, tenant_id, status, email, username FROM public.resolve_active_user_identity(?)";
    private static final String RESOLVE_BY_ID_SQL =
        "SELECT user_id, tenant_id, external_id, status, email, username FROM public.resolve_active_user_identity_by_id(?)";

    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public IdentityResolutionService(UserRepository userRepository, ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplateProvider != null ? jdbcTemplateProvider.getIfAvailable() : null;
    }

    public IdentityResolutionService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.jdbcTemplate = null;
    }

    public IdentityResolutionService(UserRepository userRepository, JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public ResolvedUserIdentity resolveActiveUser(String externalSubject) {
        return resolveActiveUser(externalSubject, null, List.of());
    }

    @Transactional(readOnly = true)
    public ResolvedUserIdentity resolveActiveUser(
            String externalSubject,
            String claimedTenantId,
            Collection<String> roles) {
        if (externalSubject == null || externalSubject.isBlank()) {
            throw new IdentityResolutionException("MISSING_SUBJECT", "External subject (sub) is missing");
        }

        List<ResolvedUserIdentity> matches = lookupByExternalId(externalSubject);
        if (matches.isEmpty()) {
            UUID canonicalUuid = tryParseUuid(externalSubject);
            if (canonicalUuid != null) {
                matches = lookupByUserId(canonicalUuid);
            }
        }
        if (matches.isEmpty()) {
            log.warn("Rejected authentication for unknown subject");
            throw new IdentityResolutionException("UNKNOWN_USER", "No local user mapped to external subject");
        }
        if (matches.size() > 1) {
            log.error("Rejected authentication due to ambiguous external subject mapping (count={})", matches.size());
            throw new IdentityResolutionException("AMBIGUOUS_IDENTITY", "Ambiguous external identity mapping");
        }

        ResolvedUserIdentity identity = matches.get(0);
        if (identity.userId() == null || identity.tenantId() == null) {
            throw new IdentityResolutionException("INVALID_IDENTITY", "Resolved user is missing canonical ID or tenant");
        }
        if (!"ACTIVE".equalsIgnoreCase(identity.status())) {
            log.warn("Rejected authentication for inactive local user {} (status={})", identity.userId(), identity.status());
            throw new IdentityResolutionException("INACTIVE_USER", "Local user account is not active");
        }

        boolean isPlatformSuperAdmin = roles != null && roles.stream()
            .anyMatch(r -> "PLATFORM_SUPER_ADMIN".equals(r) || "ROLE_PLATFORM_SUPER_ADMIN".equals(r));

        if (claimedTenantId != null && !claimedTenantId.isBlank()) {
            UUID parsedClaimedTenant;
            try {
                parsedClaimedTenant = UUID.fromString(claimedTenantId);
            } catch (IllegalArgumentException e) {
                throw new IdentityResolutionException("INVALID_TENANT_CLAIM", "Invalid tenant_id claim format");
            }
            if (!isPlatformSuperAdmin && !parsedClaimedTenant.equals(identity.tenantId())) {
                log.warn("Rejected authentication due to tenant claim mismatch for user {}", identity.userId());
                throw new IdentityResolutionException("TENANT_MISMATCH", "JWT tenant_id claim does not match user tenant");
            }
        }

        return identity;
    }

    private UUID tryParseUuid(String value) {
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private List<ResolvedUserIdentity> lookupByExternalId(String externalSubject) {
        if (jdbcTemplate != null) {
            return jdbcTemplate.query(
                RESOLVE_SQL,
                (rs, rowNum) -> new ResolvedUserIdentity(
                    rs.getObject("user_id", UUID.class),
                    rs.getObject("tenant_id", UUID.class),
                    externalSubject,
                    rs.getString("status"),
                    rs.getString("email"),
                    rs.getString("username")
                ),
                externalSubject
            );
        }

        List<User> users = userRepository.findAllByExternalId(externalSubject);
        if (users == null) {
            return List.of();
        }
        return users.stream()
            .map(u -> new ResolvedUserIdentity(
                u.getId(),
                u.getTenant() != null ? u.getTenant().getId() : null,
                u.getExternalId(),
                u.getStatus(),
                u.getEmail(),
                u.getUsername()
            ))
            .toList();
    }

    private List<ResolvedUserIdentity> lookupByUserId(UUID userId) {
        if (jdbcTemplate != null) {
            return jdbcTemplate.query(
                RESOLVE_BY_ID_SQL,
                (rs, rowNum) -> new ResolvedUserIdentity(
                    rs.getObject("user_id", UUID.class),
                    rs.getObject("tenant_id", UUID.class),
                    rs.getString("external_id"),
                    rs.getString("status"),
                    rs.getString("email"),
                    rs.getString("username")
                ),
                userId
            );
        }

        return userRepository.findById(userId)
            .map(u -> List.of(new ResolvedUserIdentity(
                u.getId(),
                u.getTenant() != null ? u.getTenant().getId() : null,
                u.getExternalId(),
                u.getStatus(),
                u.getEmail(),
                u.getUsername()
            )))
            .orElse(List.of());
    }

    public record ResolvedUserIdentity(
        UUID userId,
        UUID tenantId,
        String externalId,
        String status,
        String email,
        String username
    ) {}

    public static class IdentityResolutionException extends AuthenticationException {
        private final String errorCode;

        public IdentityResolutionException(String errorCode, String msg) {
            super(msg);
            this.errorCode = errorCode;
        }

        public String getErrorCode() {
            return errorCode;
        }
    }
}
