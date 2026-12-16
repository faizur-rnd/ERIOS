package com.retail.platform.auth;

import com.retail.platform.auth.AuthController.UserDto;
import com.retail.platform.common.ApiResponse;
import com.retail.platform.identity.KeycloakRoleMapping;
import com.retail.platform.identity.KeycloakRoleMappingRepository;
import com.retail.platform.identity.RoleAssignmentAudit;
import com.retail.platform.identity.RoleAssignmentAuditRepository;
import com.retail.platform.identity.UserRole;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeycloakService {

    @Value("${keycloak.auth-server-url:http://localhost:8081}")
    private String authServerUrl;

    @Value("${keycloak.realm:retail-platform}")
    private String realm;

    @Value("${keycloak.resource:retail-platform-backend}")
    private String clientId;

    @Value("${keycloak.credentials.secret:}")
    private String clientSecret;

    @Value("${keycloak.admin.username:admin}")
    private String adminUsername;

    @Value("${keycloak.admin.password:admin}")
    private String adminPassword;

    private final RestTemplate restTemplate = new RestTemplate();
    private final TenantRepository tenantRepository;
    private final com.retail.platform.identity.UserRepository userRepository;
    private final com.retail.platform.identity.RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final KeycloakRoleMappingRepository keycloakRoleMappingRepository;
    private final RoleAssignmentAuditRepository roleAssignmentAuditRepository;

    // Cache for admin token
    private String adminToken;
    private Instant adminTokenExpiry;

    // Admin token is fetched lazily on demand in getAdminToken()

    // ============================================================================
    // Token Operations
    // ============================================================================

    public KeycloakTokenResponse getToken(String username, String password, String totp) {
        String tokenUrl = authServerUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "password");
        body.add("client_id", clientId);
        body.add("username", username);
        body.add("password", password);
        body.add("scope", "openid profile email");
        if (clientSecret != null && !clientSecret.isEmpty()) {
            body.add("client_secret", clientSecret);
        }
        if (totp != null && !totp.isEmpty()) {
            body.add("totp", totp);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<KeycloakTokenResponse> response = restTemplate.postForEntity(tokenUrl, request, KeycloakTokenResponse.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody();
            }
        } catch (Exception e) {
            System.err.println("Keycloak token request failed: " + e.getMessage());
        }
        return null;
    }

    public KeycloakTokenResponse refreshToken(String refreshToken) {
        String tokenUrl = authServerUrl + "/realms/" + realm + "/protocol/openid-connect/token";

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "refresh_token");
        body.add("client_id", clientId);
        body.add("refresh_token", refreshToken);
        if (clientSecret != null && !clientSecret.isEmpty()) {
            body.add("client_secret", clientSecret);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<KeycloakTokenResponse> response = restTemplate.postForEntity(tokenUrl, request, KeycloakTokenResponse.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody();
            }
        } catch (Exception e) {
            System.err.println("Keycloak token refresh failed: " + e.getMessage());
        }
        return null;
    }

    public void revokeToken(String token) {
        String revokeUrl = authServerUrl + "/realms/" + realm + "/protocol/openid-connect/revoke";

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("client_id", clientId);
        body.add("token", token);
        if (clientSecret != null && !clientSecret.isEmpty()) {
            body.add("client_secret", clientSecret);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        try {
            restTemplate.postForEntity(revokeUrl, request, Void.class);
        } catch (Exception e) {
            System.err.println("Keycloak token revocation failed: " + e.getMessage());
        }
    }

    public void logoutSession(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        String logoutUrl = authServerUrl + "/realms/" + realm + "/protocol/openid-connect/logout";

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("client_id", clientId);
        body.add("refresh_token", refreshToken);
        if (clientSecret != null && !clientSecret.isEmpty()) {
            body.add("client_secret", clientSecret);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        try {
            restTemplate.postForEntity(logoutUrl, request, Void.class);
        } catch (Exception e) {
            System.err.println("Keycloak session logout failed: " + e.getMessage());
        }
    }

    // ============================================================================
    // User Info Operations
    // ============================================================================

    public KeycloakUserInfo getUserInfo(String accessToken) {
        String userInfoUrl = authServerUrl + "/realms/" + realm + "/protocol/openid-connect/userinfo";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        HttpEntity<Void> request = new HttpEntity<>(headers);

        try {
            ResponseEntity<KeycloakUserInfo> response = restTemplate.exchange(
                userInfoUrl, HttpMethod.GET, request, KeycloakUserInfo.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return response.getBody();
            }
        } catch (Exception e) {
            System.err.println("Keycloak userinfo request failed: " + e.getMessage());
        }
        return null;
    }

    public UserDto syncUser(KeycloakUserInfo userInfo, String accessToken) {
        if (userInfo == null || userInfo.getSub() == null) {
            return null;
        }

        String keycloakId = userInfo.getSub();
        UUID tenantId = extractTenantId(userInfo);

        // Find or create tenant
        Tenant tenant = tenantId != null ? tenantRepository.findById(tenantId).orElse(null) : getDefaultTenant();
        if (tenant == null) {
            System.err.println("No tenant found for user: " + userInfo.getSub());
            return null;
        }

        // Find or create local user
        com.retail.platform.identity.User user = userRepository.findByExternalId(keycloakId)
            .orElseGet(() -> createLocalUser(userInfo, tenant));

        // Update user from Keycloak
        updateLocalUser(user, userInfo, tenant);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        // Sync roles with provenance preservation
        syncUserRolesWithProvenance(user, userInfo, tenant);

        return mapToUserDto(user);
    }

    public UserDto getLocalUser(UUID userId) {
        return userRepository.findById(userId)
            .map(this::mapToUserDto)
            .orElse(null);
    }

    public UserDto getLocalUserByExternalId(String externalId) {
        if (externalId == null || externalId.isBlank()) {
            return null;
        }
        return userRepository.findByExternalId(externalId)
            .map(this::mapToUserDto)
            .orElse(null);
    }

    // ============================================================================
    // Admin Operations
    // ============================================================================

    private String getAdminToken() {
        if (adminToken != null && adminTokenExpiry != null && adminTokenExpiry.isAfter(Instant.now().plusSeconds(60))) {
            return adminToken;
        }

        String tokenUrl = authServerUrl + "/realms/master/protocol/openid-connect/token";

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "password");
        body.add("client_id", "admin-cli");
        body.add("username", adminUsername);
        body.add("password", adminPassword);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(tokenUrl, request, Map.class);
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                adminToken = (String) response.getBody().get("access_token");
                int expiresIn = (Integer) response.getBody().get("expires_in");
                adminTokenExpiry = Instant.now().plusSeconds(expiresIn);
                return adminToken;
            }
        } catch (Exception e) {
            System.err.println("Failed to get admin token: " + e.getMessage());
        }
        return null;
    }

    public boolean createKeycloakUser(String username, String email, String firstName, String lastName, String password) {
        String adminToken = getAdminToken();
        if (adminToken == null) {
            return false;
        }

        String createUserUrl = authServerUrl + "/admin/realms/" + realm + "/users";

        Map<String, Object> userRepresentation = new HashMap<>();
        userRepresentation.put("username", username);
        userRepresentation.put("email", email);
        userRepresentation.put("firstName", firstName);
        userRepresentation.put("lastName", lastName);
        userRepresentation.put("enabled", true);
        userRepresentation.put("emailVerified", true);

        Map<String, Object> credentials = new HashMap<>();
        credentials.put("type", "password");
        credentials.put("value", password);
        credentials.put("temporary", false);
        userRepresentation.put("credentials", List.of(credentials));

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(userRepresentation, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(createUserUrl, request, String.class);
            if (response.getStatusCode() == HttpStatus.CREATED) {
                // Set password
                String location = response.getHeaders().getLocation().toString();
                String userId = location.substring(location.lastIndexOf('/') + 1);
                setUserPassword(userId, password);
                return true;
            }
        } catch (Exception e) {
            System.err.println("Failed to create Keycloak user: " + e.getMessage());
        }
        return false;
    }

    public boolean setUserPassword(String userId, String password) {
        String adminToken = getAdminToken();
        if (adminToken == null) return false;

        String setPasswordUrl = authServerUrl + "/admin/realms/" + realm + "/users/" + userId + "/reset-password";

        Map<String, Object> credential = new HashMap<>();
        credential.put("type", "password");
        credential.put("value", password);
        credential.put("temporary", false);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(credential, headers);

        try {
            restTemplate.postForEntity(setPasswordUrl, request, Void.class);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to set Keycloak user password: " + e.getMessage());
            return false;
        }
    }

    /**
     * Looks up the Keycloak user id for an exact email match.
     */
    public Optional<String> findUserIdByEmail(String email) {
        String adminToken = getAdminToken();
        if (adminToken == null || email == null || email.isBlank()) {
            return Optional.empty();
        }

        String lookupUrl = authServerUrl + "/admin/realms/" + realm + "/users?email="
            + URLEncoder.encode(email, StandardCharsets.UTF_8) + "&exact=true";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);

        try {
            ResponseEntity<List> response = restTemplate.exchange(
                lookupUrl, HttpMethod.GET, new HttpEntity<>(headers), List.class);
            List<?> users = response.getBody();
            if (users != null && !users.isEmpty() && users.get(0) instanceof Map<?, ?> user) {
                Object id = user.get("id");
                if (id != null) {
                    return Optional.of(id.toString());
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to look up Keycloak user by email: " + e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Triggers Keycloak's UPDATE_PASSWORD action email for the given user.
     * Requires SMTP to be configured on the Keycloak realm.
     */
    public boolean sendPasswordResetEmail(String userId) {
        String adminToken = getAdminToken();
        if (adminToken == null || userId == null || userId.isBlank()) {
            return false;
        }

        String url = authServerUrl + "/admin/realms/" + realm + "/users/" + userId
            + "/execute-actions-email?lifespan=900";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            restTemplate.exchange(url, HttpMethod.PUT,
                new HttpEntity<>(List.of("UPDATE_PASSWORD"), headers), Void.class);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to send password reset email: " + e.getMessage());
            return false;
        }
    }

    /**
     * Assigns a realm role to a Keycloak user.
     */
    public boolean assignRealmRole(String userId, String roleName) {
        String adminToken = getAdminToken();
        if (adminToken == null || userId == null || roleName == null) {
            return false;
        }

        String roleUrl = authServerUrl + "/admin/realms/" + realm + "/roles/" + roleName;
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            ResponseEntity<Map> roleResponse = restTemplate.exchange(
                roleUrl, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
            Map role = roleResponse.getBody();
            if (role == null) {
                return false;
            }
            String mappingUrl = authServerUrl + "/admin/realms/" + realm
                + "/users/" + userId + "/role-mappings/realm";
            restTemplate.postForEntity(mappingUrl, new HttpEntity<>(List.of(role), headers), Void.class);
            return true;
        } catch (Exception e) {
            System.err.println("Failed to assign realm role " + roleName + ": " + e.getMessage());
            return false;
        }
    }

    // ============================================================================
    // Role Synchronization with Provenance Preservation (R8)
    // ============================================================================

    /**
     * Synchronizes user roles from Keycloak while preserving manual grants.
     *
     * Strategy:
     * 1. Build a map of Keycloak roles the user currently has (from realm + client roles)
     * 2. For each Keycloak role, check if there's a mapping to a local role
     * 3. Grant/update Keycloak-sourced roles (assignment_source = KEYCLOAK)
     * 4. Preserve MANUAL and SYSTEM sourced roles (do not revoke)
     * 5. Revoke KEYCLOAK-sourced roles that are no longer present in Keycloak
     * 6. Audit all changes
     */
    private void syncUserRolesWithProvenance(com.retail.platform.identity.User user, KeycloakUserInfo userInfo, Tenant tenant) {
        // Collect all Keycloak roles the user currently has
        Set<KeycloakRoleKey> currentKeycloakRoles = collectKeycloakRoles(userInfo);

        // Get existing user role assignments for this tenant
        List<UserRole> existingAssignments = userRoleRepository.findByUserId(user.getId()).stream()
            .filter(ur -> ur.getRole().getTenant().getId().equals(tenant.getId()))
            .toList();

        // Separate by provenance
        Map<KeycloakRoleKey, UserRole> keycloakSourcedRoles = new HashMap<>();
        List<UserRole> manualRoles = new ArrayList<>();
        List<UserRole> systemRoles = new ArrayList<>();

        for (UserRole ur : existingAssignments) {
            UserRole.AssignmentSource src = ur.getAssignmentSource();
            if (src == UserRole.AssignmentSource.KEYCLOAK && ur.getKeycloakRoleCode() != null) {
                KeycloakRoleKey key = new KeycloakRoleKey(ur.getKeycloakRoleCode(), ur.getScopeType().name(), null);
                // Include client ID if available - we'll match by role code primarily
                keycloakSourcedRoles.put(key, ur);
            } else if (src == UserRole.AssignmentSource.MANUAL) {
                manualRoles.add(ur);
            } else if (src == UserRole.AssignmentSource.SYSTEM) {
                systemRoles.add(ur);
            }
        }

        // Track which Keycloak roles were seen during this sync
        Set<KeycloakRoleKey> seenKeycloakRoles = new HashSet<>();

        // Process each Keycloak role the user currently has
        for (KeycloakRoleKey keycloakRole : currentKeycloakRoles) {
            seenKeycloakRoles.add(keycloakRole);

            // Find mapping for this Keycloak role
            Optional<KeycloakRoleMapping> mappingOpt = findRoleMapping(tenant, keycloakRole);
            if (mappingOpt.isEmpty()) {
                log.warn("No mapping found for Keycloak role: {} (client: {})", keycloakRole.roleCode(), keycloakRole.clientId());
                continue;
            }

            KeycloakRoleMapping mapping = mappingOpt.get();
            com.retail.platform.identity.Role localRole = mapping.getLocalRole();
            AuthorizationService.ScopeType scopeType = mapping.getScopeType();
            // A role mapping stores the scope type but no target entity identifier.
            // Never substitute a tenant UUID for a store/region/etc. scope.
            if (scopeType != AuthorizationService.ScopeType.TENANT &&
                scopeType != AuthorizationService.ScopeType.PLATFORM) {
                log.warn("Skipping Keycloak role mapping {} because scope {} has no configured target", keycloakRole.roleCode(), scopeType);
                continue;
            }
            UUID scopeId = resolveScopeId(scopeType, tenant, user);

            // Check if user already has this role from Keycloak
            UserRole existingKeycloakRole = keycloakSourcedRoles.get(keycloakRole);
            if (existingKeycloakRole != null) {
                // Update last_synced_at
                existingKeycloakRole.setLastSyncedAt(Instant.now());
                userRoleRepository.save(existingKeycloakRole);
                log.info("Updated Keycloak-sourced role: {} for user {}", localRole.getCode(), user.getUsername());
            } else {
                // Check if user has this role from MANUAL source - if so, don't create duplicate
                boolean hasManualEquivalent = manualRoles.stream()
                    .anyMatch(ur -> ur.getRole().getId().equals(localRole.getId())
                        && ur.getScopeType() == scopeType
                        && Objects.equals(ur.getScopeId(), scopeId));

                if (hasManualEquivalent) {
                    log.info("User {} already has manual grant for role {}, skipping Keycloak sync", user.getUsername(), localRole.getCode());
                    continue;
                }

                // Create new Keycloak-sourced role assignment
                UserRole newRole = new UserRole();
                newRole.setUser(user);
                newRole.setRole(localRole);
                newRole.setScopeType(scopeType);
                newRole.setScopeId(scopeId);
                newRole.setActive(true);
                newRole.setAssignmentSource(UserRole.AssignmentSource.KEYCLOAK);
                newRole.setKeycloakRoleCode(keycloakRole.roleCode());
                newRole.setLastSyncedAt(Instant.now());
                userRoleRepository.save(newRole);

                // Audit the grant
                auditRoleChange(user, localRole, scopeType, scopeId,
                    UserRole.AssignmentSource.KEYCLOAK, RoleAssignmentAudit.Action.GRANTED,
                    "Synced from Keycloak role: " + keycloakRole.roleCode(), null);

                log.info("Granted Keycloak-sourced role: {} to user {}", localRole.getCode(), user.getUsername());
            }
        }

        // Revoke Keycloak-sourced roles that are no longer in Keycloak
        // Only revoke roles that were sourced from Keycloak AND are not MANUAL/SYSTEM
        for (Map.Entry<KeycloakRoleKey, UserRole> entry : keycloakSourcedRoles.entrySet()) {
            if (!seenKeycloakRoles.contains(entry.getKey())) {
                UserRole ur = entry.getValue();

                // Double-check: don't revoke if there's also a MANUAL grant for same role+scope
                boolean hasManualEquivalent = manualRoles.stream()
                    .anyMatch(mur -> mur.getRole().getId().equals(ur.getRole().getId())
                        && mur.getScopeType() == ur.getScopeType()
                        && Objects.equals(mur.getScopeId(), ur.getScopeId()));

                if (hasManualEquivalent) {
                    log.info("Preserving Keycloak role {} for user {} because manual grant exists", ur.getRole().getCode(), user.getUsername());
                    continue;
                }

                // Revoke the Keycloak-sourced role
                ur.setActive(false);
                userRoleRepository.save(ur);

                // Audit the revocation
                auditRoleChange(user, ur.getRole(), ur.getScopeType(), ur.getScopeId(),
                    UserRole.AssignmentSource.KEYCLOAK, RoleAssignmentAudit.Action.REVOKED,
                    "Role no longer present in Keycloak: " + entry.getKey().roleCode(), null);

                log.info("Revoked Keycloak-sourced role: {} from user {} (no longer in Keycloak)", ur.getRole().getCode(), user.getUsername());
            }
        }
    }

    /**
     * Collects all Keycloak roles from user info (realm + client roles)
     */
    private Set<KeycloakRoleKey> collectKeycloakRoles(KeycloakUserInfo userInfo) {
        Set<KeycloakRoleKey> roles = new HashSet<>();

        // Realm roles
        if (userInfo.getRealmAccess() != null && userInfo.getRealmAccess().getRoles() != null) {
            for (String roleCode : userInfo.getRealmAccess().getRoles()) {
                roles.add(new KeycloakRoleKey(roleCode, "PLATFORM", null));
            }
        }

        // Client roles
        if (userInfo.getResourceAccess() != null) {
            for (Map.Entry<String, KeycloakResourceAccess> entry : userInfo.getResourceAccess().entrySet()) {
                String clientId = entry.getKey();
                if (entry.getValue() != null && entry.getValue().getRoles() != null) {
                    for (String roleCode : entry.getValue().getRoles()) {
                        roles.add(new KeycloakRoleKey(roleCode, "TENANT", clientId));
                    }
                }
            }
        }

        return roles;
    }

    /**
     * Finds a role mapping for the given Keycloak role.
     * Tries exact client match first, then realm role (null client).
     */
    private Optional<KeycloakRoleMapping> findRoleMapping(Tenant tenant, KeycloakRoleKey keycloakRole) {
        // Try exact client match first
        if (keycloakRole.clientId() != null) {
            Optional<KeycloakRoleMapping> exact = keycloakRoleMappingRepository
                .findByTenantAndKeycloakRoleAndClient(tenant.getId(), keycloakRole.roleCode(), keycloakRole.clientId());
            if (exact.isPresent() && exact.get().getActive()) {
                return exact;
            }
        }

        // Try realm role mapping (clientId = null)
        Optional<KeycloakRoleMapping> realm = keycloakRoleMappingRepository
            .findByTenantAndKeycloakRole(tenant.getId(), keycloakRole.roleCode(), null);
        if (realm.isPresent() && realm.get().getActive()) {
            return realm;
        }

        return Optional.empty();
    }

    /**
     * Resolves the scope ID based on scope type.
     */
    private UUID resolveScopeId(AuthorizationService.ScopeType scopeType, Tenant tenant,
                                 com.retail.platform.identity.User user) {
        return switch (scopeType) {
            case PLATFORM -> null;
            case TENANT -> tenant.getId();
            case COUNTRY, REGION, LEGAL_ENTITY, STORE, DEPARTMENT -> null;
        };
    }

    /**
     * Audits a role assignment change.
     */
    private void auditRoleChange(com.retail.platform.identity.User user,
                                  com.retail.platform.identity.Role role,
                                  AuthorizationService.ScopeType scopeType,
                                  UUID scopeId,
                                  UserRole.AssignmentSource source,
                                  RoleAssignmentAudit.Action action,
                                  String reason,
                                  String previousStateJson) {
        try {
            RoleAssignmentAudit audit = new RoleAssignmentAudit();
            audit.setUser(user);
            audit.setRole(role);
            audit.setRoleCode(role != null ? role.getCode() : null);
            audit.setScopeType(scopeType);
            audit.setScopeId(scopeId);
            audit.setAction(action);
            audit.setAssignmentSource(source);
            audit.setReason(reason);
            audit.setPerformedAt(Instant.now());
            // performedBy is null for system actions
            roleAssignmentAuditRepository.save(audit);
        } catch (Exception e) {
            System.err.println("Failed to audit role change: " + e.getMessage());
        }
    }

    // ============================================================================
    // Helper Methods (Legacy - kept for backward compatibility)
    // ============================================================================

    private UUID extractTenantId(KeycloakUserInfo userInfo) {
        // Try to get tenant from realm roles or custom claims
        if (userInfo.getRealmAccess() != null && userInfo.getRealmAccess().getRoles() != null) {
            for (String role : userInfo.getRealmAccess().getRoles()) {
                if (role.startsWith("tenant:")) {
                    String tenantCode = role.substring("tenant:".length());
                    Tenant tenant = tenantRepository.findByCode(tenantCode).orElse(null);
                    if (tenant != null) {
                        return tenant.getId();
                    }
                }
            }
        }
        // Try custom claim
        if (userInfo.getTenantId() != null) {
            return UUID.fromString(userInfo.getTenantId());
        }
        return null;
    }

    private Tenant getDefaultTenant() {
        return tenantRepository.findByCode("default").orElse(
            tenantRepository.findAll().stream().findFirst().orElse(null)
        );
    }

    private com.retail.platform.identity.User createLocalUser(KeycloakUserInfo userInfo, Tenant tenant) {
        com.retail.platform.identity.User user = new com.retail.platform.identity.User();
        user.setExternalId(userInfo.getSub());
        user.setUsername(userInfo.getPreferredUsername() != null ? userInfo.getPreferredUsername() : userInfo.getEmail());
        user.setEmail(userInfo.getEmail());
        user.setFirstName(userInfo.getGivenName());
        user.setLastName(userInfo.getFamilyName());
        user.setPhone(userInfo.getPhoneNumber());
        user.setLocale(userInfo.getLocale());
        user.setTimezone(userInfo.getZoneinfo());
        user.setStatus("ACTIVE");
        user.setTenant(tenant);
        return userRepository.save(user);
    }

    private void updateLocalUser(com.retail.platform.identity.User user, KeycloakUserInfo userInfo, Tenant tenant) {
        user.setUsername(userInfo.getPreferredUsername() != null ? userInfo.getPreferredUsername() : userInfo.getEmail());
        user.setEmail(userInfo.getEmail());
        user.setFirstName(userInfo.getGivenName());
        user.setLastName(userInfo.getFamilyName());
        user.setPhone(userInfo.getPhoneNumber());
        user.setLocale(userInfo.getLocale());
        user.setTimezone(userInfo.getZoneinfo());
        user.setTenant(tenant);
    }

    @Deprecated
    private void syncUserRoles(com.retail.platform.identity.User user, KeycloakUserInfo userInfo, Tenant tenant) {
        // Legacy method - replaced by syncUserRolesWithProvenance
        log.warn("Legacy syncUserRoles called - use syncUserRolesWithProvenance instead");
    }

    @Deprecated
    private void assignRoleIfExists(com.retail.platform.identity.User user, String roleCode, Tenant tenant,
                                     AuthorizationService.ScopeType scopeType, UUID scopeId) {
        // Legacy method - replaced by mapping-based sync
        log.warn("Legacy assignRoleIfExists called - use mapping-based sync instead");
    }

    private UserDto mapToUserDto(com.retail.platform.identity.User user) {
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setExternalId(user.getExternalId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPhone(user.getPhone());
        dto.setLocale(user.getLocale());
        dto.setTimezone(user.getTimezone());
        dto.setStatus(user.getStatus());
        dto.setTenantId(user.getTenant().getId());
        dto.setTenantCode(user.getTenant().getCode());
        dto.setTenantName(user.getTenant().getName());
        dto.setLastLoginAt(user.getLastLoginAt());

        // Get roles
        List<String> roles = userRoleRepository.findActiveByUserId(user.getId()).stream()
            .map(ur -> ur.getRole().getCode())
            .distinct()
            .toList();
        dto.setRoles(roles);

        return dto;
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    @lombok.Data
    public static class KeycloakTokenResponse {
        @com.fasterxml.jackson.annotation.JsonProperty("access_token")
        private String accessToken;
        @com.fasterxml.jackson.annotation.JsonProperty("expires_in")
        private int expiresIn;
        @com.fasterxml.jackson.annotation.JsonProperty("refresh_expires_in")
        private int refreshExpiresIn;
        @com.fasterxml.jackson.annotation.JsonProperty("token_type")
        private String tokenType;
        @com.fasterxml.jackson.annotation.JsonProperty("refresh_token")
        private String refreshToken;
        @com.fasterxml.jackson.annotation.JsonProperty("id_token")
        private String idToken;
        @com.fasterxml.jackson.annotation.JsonProperty("not_before_policy")
        private int notBeforePolicy;
        @com.fasterxml.jackson.annotation.JsonProperty("session_state")
        private String sessionState;
        private String scope;
    }

    @lombok.Data
    public static class KeycloakUserInfo {
        private String sub;
        @com.fasterxml.jackson.annotation.JsonProperty("preferred_username")
        private String preferredUsername;
        private String email;
        @com.fasterxml.jackson.annotation.JsonProperty("given_name")
        private String givenName;
        @com.fasterxml.jackson.annotation.JsonProperty("family_name")
        private String familyName;
        @com.fasterxml.jackson.annotation.JsonProperty("phone_number")
        private String phoneNumber;
        private String locale;
        private String zoneinfo;
        private String tenantId;
        @com.fasterxml.jackson.annotation.JsonProperty("realm_access")
        private KeycloakRealmAccess realmAccess;
        @com.fasterxml.jackson.annotation.JsonProperty("resource_access")
        private Map<String, KeycloakResourceAccess> resourceAccess;
    }

    @lombok.Data
    public static class KeycloakRealmAccess {
        private List<String> roles;
    }

    @lombok.Data
    public static class KeycloakResourceAccess {
        private List<String> roles;
    }

    // Internal record for Keycloak role identification
    private record KeycloakRoleKey(String roleCode, String scopeType, String clientId) {
        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof KeycloakRoleKey that)) return false;
            // Match by role code only. Realm roles are collected with a synthetic
            // scope label while persisted assignments use the mapped scope, and
            // UserRole does not persist the originating client id. Keying on
            // either would cause the same role to be revoked and re-granted on
            // every login.
            return Objects.equals(roleCode, that.roleCode);
        }

        @Override
        public int hashCode() {
            return Objects.hash(roleCode);
        }
    }

    // Repository interfaces (to be implemented as Spring Data JPA repositories)
    public interface UserRepository extends org.springframework.data.jpa.repository.JpaRepository<com.retail.platform.identity.User, UUID> {
        Optional<com.retail.platform.identity.User> findByExternalId(String externalId);
    }

    public interface RoleRepository extends org.springframework.data.jpa.repository.JpaRepository<com.retail.platform.identity.Role, UUID> {
        Optional<com.retail.platform.identity.Role> findByTenantAndCode(Tenant tenant, String code);
    }

    public interface UserRoleRepository extends org.springframework.data.jpa.repository.JpaRepository<com.retail.platform.identity.UserRole, UUID> {
        List<com.retail.platform.identity.UserRole> findActiveByUserId(UUID userId);
        List<com.retail.platform.identity.UserRole> findByUserId(UUID userId);
        boolean existsByUserAndRoleAndScopeTypeAndScopeId(com.retail.platform.identity.User user, com.retail.platform.identity.Role role,
                                             AuthorizationService.ScopeType scopeType, UUID scopeId);
    }
}
