package com.retail.platform.application;

import com.retail.platform.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.retail.platform.common.ApiResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Application context service. Manages OAuth2 client registrations and the
 * scope catalog used for scoped application access (Phase 01).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final OAuthClientRepository clientRepository;
    private final OAuthScopeRepository scopeRepository;
    private final PasswordEncoder passwordEncoder;

    // ---------------------------------------------------------------- clients

    @Transactional(readOnly = true)
    public List<ClientDto> listClients() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return List.of();
        }
        return clientRepository.findActiveByTenantId(tenantId).stream()
            .map(this::toClientDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public Optional<ClientDto> getClient(UUID clientId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        return clientRepository.findById(clientId)
            .filter(c -> tenantId != null && tenantId.equals(c.getTenantId()))
            .map(this::toClientDto);
    }

    @Transactional(readOnly = true)
    public Optional<ClientDto> getClientByClientId(String clientId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return Optional.empty();
        }
        return clientRepository.findByClientId(clientId)
            .filter(c -> tenantId.equals(c.getTenantId()))
            .map(this::toClientDto);
    }

    @Transactional
    public ClientDto registerClient(ClientRegisterRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new AccessDeniedException("No tenant context");
        }
        if (clientRepository.existsByClientId(request.getClientId())) {
            throw new IllegalArgumentException("Client with client_id " + request.getClientId() + " already exists");
        }
        String rawSecret = (request.getClientSecret() != null && !request.getClientSecret().isBlank())
            ? request.getClientSecret()
            : generateClientSecret();
        OAuthClient client = new OAuthClient();
        client.setTenantId(tenantId);
        client.setClientId(request.getClientId());
        client.setClientSecret(passwordEncoder.encode(rawSecret));
        client.setName(request.getName());
        client.setDescription(request.getDescription());
        client.setStatus("ACTIVE");
        client.setIsSystem(false);
        client.setRedirectUris(request.getRedirectUris() != null ? request.getRedirectUris() : List.of());
        client.setGrantTypes(request.getGrantTypes() != null ? request.getGrantTypes() : List.of("client_credentials"));
        client.setScopes(request.getScopes() != null ? request.getScopes() : List.of());
        client.setAccessTokenValiditySeconds(request.getAccessTokenValiditySeconds() != null
            ? request.getAccessTokenValiditySeconds() : 3600);
        client.setRefreshTokenValiditySeconds(request.getRefreshTokenValiditySeconds() != null
            ? request.getRefreshTokenValiditySeconds() : 604800);
        return toClientDto(clientRepository.save(client));
    }

    @Transactional
    public ClientDto updateClient(UUID clientId, ClientUpdateRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        OAuthClient client = clientRepository.findById(clientId)
            .filter(c -> tenantId != null && tenantId.equals(c.getTenantId()))
            .orElseThrow(() -> new AccessDeniedException("Client not found in current tenant"));

        if (request.getName() != null) {
            client.setName(request.getName());
        }
        if (request.getDescription() != null) {
            client.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            client.setStatus(request.getStatus());
        }
        if (request.getRedirectUris() != null) {
            client.setRedirectUris(request.getRedirectUris());
        }
        if (request.getGrantTypes() != null) {
            client.setGrantTypes(request.getGrantTypes());
        }
        if (request.getScopes() != null) {
            client.setScopes(request.getScopes());
        }
        if (request.getAccessTokenValiditySeconds() != null) {
            client.setAccessTokenValiditySeconds(request.getAccessTokenValiditySeconds());
        }
        if (request.getRefreshTokenValiditySeconds() != null) {
            client.setRefreshTokenValiditySeconds(request.getRefreshTokenValiditySeconds());
        }
        return toClientDto(clientRepository.save(client));
    }

    @Transactional
    public void deleteClient(UUID clientId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        OAuthClient client = clientRepository.findById(clientId)
            .filter(c -> tenantId != null && tenantId.equals(c.getTenantId()))
            .orElseThrow(() -> new AccessDeniedException("Client not found in current tenant"));
        if (Boolean.TRUE.equals(client.getIsSystem())) {
            throw new AccessDeniedException("System clients cannot be deleted");
        }
        clientRepository.delete(client);
    }

    // ---------------------------------------------------------------- scopes

    @Transactional(readOnly = true)
    public List<ScopeDto> listScopes() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return List.of();
        }
        return scopeRepository.findVisibleToTenant(tenantId).stream()
            .map(this::toScopeDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public Optional<ScopeDto> getScope(UUID scopeId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        return scopeRepository.findById(scopeId)
            .filter(s -> s.getTenantId() == null || (tenantId != null && tenantId.equals(s.getTenantId())))
            .map(this::toScopeDto);
    }

    @Transactional(readOnly = true)
    public Optional<ScopeDto> getScopeByCode(String code) {
        return scopeRepository.findByCode(code).map(this::toScopeDto);
    }

    @Transactional
    public ScopeDto registerScope(ScopeRegisterRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (scopeRepository.existsByCode(request.getCode())) {
            throw new IllegalArgumentException("Scope with code " + request.getCode() + " already exists");
        }
        OAuthScope scope = new OAuthScope();
        scope.setTenantId(tenantId);
        scope.setCode(request.getCode());
        scope.setName(request.getName());
        scope.setDescription(request.getDescription());
        scope.setIsSystem(false);
        return toScopeDto(scopeRepository.save(scope));
    }

    @Transactional
    public ScopeDto updateScope(UUID scopeId, ScopeUpdateRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        OAuthScope scope = scopeRepository.findById(scopeId)
            .filter(s -> s.getTenantId() == null || (tenantId != null && tenantId.equals(s.getTenantId())))
            .orElseThrow(() -> new AccessDeniedException("Scope not found"));
        if (Boolean.TRUE.equals(scope.getIsSystem())) {
            throw new AccessDeniedException("System scopes cannot be modified");
        }
        if (request.getName() != null) {
            scope.setName(request.getName());
        }
        if (request.getDescription() != null) {
            scope.setDescription(request.getDescription());
        }
        return toScopeDto(scopeRepository.save(scope));
    }

    @Transactional
    public void deleteScope(UUID scopeId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        OAuthScope scope = scopeRepository.findById(scopeId)
            .filter(s -> s.getTenantId() == null || (tenantId != null && tenantId.equals(s.getTenantId())))
            .orElseThrow(() -> new AccessDeniedException("Scope not found"));
        if (Boolean.TRUE.equals(scope.getIsSystem())) {
            throw new AccessDeniedException("System scopes cannot be deleted");
        }
        scopeRepository.delete(scope);
    }

    @Transactional
    public ApiResponse<ClientSecretResponse> rotateClientSecret(UUID clientId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        OAuthClient client = clientRepository.findById(clientId)
            .filter(c -> tenantId != null && tenantId.equals(c.getTenantId()))
            .orElseThrow(() -> new AccessDeniedException("Client not found in current tenant"));
        if (Boolean.TRUE.equals(client.getIsSystem())) {
            throw new AccessDeniedException("System clients cannot have secrets rotated");
        }
        String newSecret = generateClientSecret();
        client.setClientSecret(passwordEncoder.encode(newSecret));
        clientRepository.save(client);
        ClientSecretResponse response = new ClientSecretResponse(newSecret);
        return ApiResponse.success(response);
    }

    private String generateClientSecret() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Transactional
    public ApiResponse<ScopeRoleMappingResponse> mapScopesToRoles(UUID clientId, ScopeRoleMappingRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        OAuthClient client = clientRepository.findById(clientId)
            .filter(c -> tenantId != null && tenantId.equals(c.getTenantId()))
            .orElseThrow(() -> new AccessDeniedException("Client not found in current tenant"));

        // Validate that all requested role IDs exist and belong to this tenant
        for (ScopeRoleMappingRequest.RoleMapping mapping : request.getRoleMappings()) {
            // We'll validate later; for now just process
        }

        // Store the scope-role mappings
        for (ScopeRoleMappingRequest.RoleMapping mapping : request.getRoleMappings()) {
            // Check if mapping already exists
            boolean exists = client.hasScopeRoleMapping(mapping.getRoleId(), mapping.getScopeCode());
            if (!exists) {
                client.addScopeRoleMapping(mapping.getRoleId(), mapping.getScopeCode());
            }
        }
        clientRepository.save(client);

        ScopeRoleMappingResponse response = new ScopeRoleMappingResponse(request.getRoleMappings().size());
        return ApiResponse.success(response);
    }

    // DTOs for scope-role mapping

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ClientSecretResponse {
        private String newSecret;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ScopeRoleMappingRequest {
        private List<RoleMapping> roleMappings;

        @lombok.Data
        @lombok.Builder
        @lombok.NoArgsConstructor
        @lombok.AllArgsConstructor
        public static class RoleMapping {
            private UUID roleId;
            private String scopeCode;
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ScopeRoleMappingResponse {
        private int mappingsCreated;
    }

    // ---------------------------------------------------------------- mapping

    private ClientDto toClientDto(OAuthClient client) {
        ClientDto dto = new ClientDto();
        dto.setId(client.getId());
        dto.setClientId(client.getClientId());
        // Never expose stored client secrets or hashes in read responses
        dto.setClientSecret(null);
        dto.setName(client.getName());
        dto.setDescription(client.getDescription());
        dto.setTenantId(client.getTenantId());
        dto.setStatus(client.getStatus());
        dto.setSystem(client.getIsSystem());
        dto.setRedirectUris(client.getRedirectUris());
        dto.setGrantTypes(client.getGrantTypes());
        dto.setScopes(client.getScopes());
        dto.setAccessTokenValiditySeconds(client.getAccessTokenValiditySeconds());
        dto.setRefreshTokenValiditySeconds(client.getRefreshTokenValiditySeconds());
        dto.setCreatedAt(client.getCreatedAt());
        dto.setUpdatedAt(client.getUpdatedAt());
        return dto;
    }

    private ScopeDto toScopeDto(OAuthScope scope) {
        ScopeDto dto = new ScopeDto();
        dto.setId(scope.getId());
        dto.setTenantId(scope.getTenantId());
        dto.setCode(scope.getCode());
        dto.setName(scope.getName());
        dto.setDescription(scope.getDescription());
        dto.setSystem(scope.getIsSystem());
        dto.setCreatedAt(scope.getCreatedAt());
        dto.setUpdatedAt(scope.getUpdatedAt());
        return dto;
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ClientDto {
        private UUID id;
        private String clientId;
        private String clientSecret;
        private String name;
        private String description;
        private UUID tenantId;
        private String status;
        private Boolean system;
        private List<String> redirectUris;
        private List<String> grantTypes;
        private List<String> scopes;
        private Integer accessTokenValiditySeconds;
        private Integer refreshTokenValiditySeconds;
        private java.time.Instant createdAt;
        private java.time.Instant updatedAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ClientRegisterRequest {
        private String clientId;
        private String clientSecret;
        private String name;
        private String description;
        private List<String> redirectUris;
        private List<String> grantTypes;
        private List<String> scopes;
        private Integer accessTokenValiditySeconds;
        private Integer refreshTokenValiditySeconds;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ClientUpdateRequest {
        private String name;
        private String description;
        private String status;
        private List<String> redirectUris;
        private List<String> grantTypes;
        private List<String> scopes;
        private Integer accessTokenValiditySeconds;
        private Integer refreshTokenValiditySeconds;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ScopeDto {
        private UUID id;
        private UUID tenantId;
        private String code;
        private String name;
        private String description;
        private Boolean system;
        private java.time.Instant createdAt;
        private java.time.Instant updatedAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ScopeRegisterRequest {
        private String code;
        private String name;
        private String description;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ScopeUpdateRequest {
        private String name;
        private String description;
    }
}
