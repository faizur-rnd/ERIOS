package com.retail.platform.identity;

import com.retail.platform.security.AuthorizationService;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Identity context service. Resolves the authenticated user's canonical identity
 * (user, tenant, roles, permissions) and provides tenant-scoped user/role/permission
 * administration used by the Phase 01 identity context.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IdentityService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final TenantRepository tenantRepository;
    private final UserStoreAssignmentRepository userStoreAssignmentRepository;
    private final StoreRepository storeRepository;

    /**
     * Resolve the full identity context for the currently authenticated user.
     */
    @Transactional(readOnly = true)
    public UserContext resolveContext() {
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (userId == null || tenantId == null) {
            return UserContext.empty();
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return UserContext.empty();
        }
        User user = userOpt.get();

        Optional<Tenant> tenantOpt = tenantRepository.findById(tenantId);
        TenantDto tenant = tenantOpt.map(this::toTenantDto).orElse(null);

        List<String> roles = roleRepository.findByTenantId(tenantId).stream()
            .map(Role::getCode)
            .toList();

        Set<String> permissions = userRolePermissions(userId);

        return new UserContext(
            toUserDto(user),
            tenant,
            roles,
            permissions
        );
    }

    /**
     * List users visible to the current tenant context.
     */
    @Transactional(readOnly = true)
    public Page<UserDto> listUsers(Pageable pageable) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return Page.empty();
        }
        return userRepository.findByTenantId(tenantId, pageable)
            .map(this::toUserDto);
    }

    @Transactional(readOnly = true)
    public Optional<UserDto> getUser(UUID userId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        return userRepository.findById(userId)
            .filter(u -> tenantId != null && tenantId.equals(u.getTenant().getId()))
            .map(this::toUserDto);
    }

    @Transactional
    public UserDto updateUser(UUID userId, UserUpdateRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        User user = userRepository.findById(userId)
            .filter(u -> tenantId != null && tenantId.equals(u.getTenant().getId()))
            .orElseThrow(() -> new AccessDeniedException("User not found in current tenant"));

        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getUsername() != null) {
            user.setUsername(request.getUsername());
        }
        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getLocale() != null) {
            user.setLocale(request.getLocale());
        }
        if (request.getTimezone() != null) {
            user.setTimezone(request.getTimezone());
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }

        return toUserDto(userRepository.save(user));
    }

    @Transactional
    public UserDto createUser(CreateUserRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new AccessDeniedException("No tenant context");
        }
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new AccessDeniedException("Tenant not found"));

        userRepository.findByEmail(request.getEmail())
            .filter(u -> tenantId.equals(u.getTenant().getId()))
            .ifPresent(u -> {
                throw new IllegalArgumentException("A user with this email already exists in this tenant");
            });

        User user = new User();
        user.setExternalId(UUID.randomUUID().toString());
        user.setEmail(request.getEmail());
        user.setUsername(request.getUsername() != null && !request.getUsername().isBlank()
            ? request.getUsername()
            : request.getEmail());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setStatus("ACTIVE");
        user.setTenant(tenant);

        return toUserDto(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(UUID userId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        UUID currentUserId = TenantContext.getCurrentUserIdAsUuid();
        if (userId.equals(currentUserId)) {
            throw new IllegalArgumentException("You cannot delete your own account");
        }
        User user = userRepository.findById(userId)
            .filter(u -> tenantId != null && tenantId.equals(u.getTenant().getId()))
            .orElseThrow(() -> new AccessDeniedException("User not found in current tenant"));

        user.setStatus("DELETED");
        userRepository.save(user);
    }

    // ============================================================================
    // Role Assignment Management
    // ============================================================================

    @Transactional(readOnly = true)
    public List<UserRoleAssignmentDto> getUserRoleAssignments(UUID userId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        return userRoleRepository.findActiveByUserIdAndTenant(userId, tenantId).stream()
            .map(this::toUserRoleAssignmentDto)
            .toList();
    }

    @Transactional
    public UserRoleAssignmentDto assignRole(UUID userId, RoleAssignmentRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        User user = userRepository.findById(userId)
            .filter(u -> tenantId != null && tenantId.equals(u.getTenant().getId()))
            .orElseThrow(() -> new AccessDeniedException("User not found in current tenant"));

        Role role = roleRepository.findById(request.getRoleId())
            .filter(r -> tenantId != null && tenantId.equals(r.getTenant().getId()))
            .orElseThrow(() -> new AccessDeniedException("Role not found in current tenant"));

        // Check if assignment already exists
        AuthorizationService.ScopeType scopeType = request.getScopeType() != null
            ? request.getScopeType()
            : AuthorizationService.ScopeType.TENANT;
        Optional<UserRole> existing = userRoleRepository.findByUserIdAndRoleIdAndScope(
            userId, request.getRoleId(), scopeType, request.getScopeId()).stream().findFirst();
        if (existing.isPresent()) {
            UserRole ur = existing.get();
            ur.setActive(true);
            ur.setExpiresAt(request.getExpiresAt());
            return toUserRoleAssignmentDto(userRoleRepository.save(ur));
        }

        UserRole userRole = new UserRole();
        userRole.setUser(user);
        userRole.setRole(role);
        userRole.setScopeType(scopeType);
        userRole.setScopeId(request.getScopeId());
        userRole.setAssignedBy(TenantContext.getCurrentUserIdAsUuid());
        userRole.setActive(true);
        userRole.setExpiresAt(request.getExpiresAt());

        return toUserRoleAssignmentDto(userRoleRepository.save(userRole));
    }

    @Transactional
    public void removeRole(UUID userId, UUID roleId, String scopeType, UUID scopeId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        AuthorizationService.ScopeType parsedScopeType = scopeType != null
            ? AuthorizationService.ScopeType.valueOf(scopeType)
            : null;

        List<UserRole> matches;
        if (parsedScopeType == null) {
            matches = userRoleRepository.findByUserId(userId).stream()
                .filter(ur -> roleId.equals(ur.getRole().getId()))
                .toList();
        } else {
            matches = userRoleRepository.findByUserIdAndRoleIdAndScope(userId, roleId, parsedScopeType, scopeId);
        }

        matches.stream()
            .filter(ur -> tenantId == null || tenantId.equals(getTenantIdForUserRole(ur)))
            .forEach(ur -> {
                ur.setActive(false);
                userRoleRepository.save(ur);
            });
    }

    // ============================================================================
    // Store Assignment Management
    // ============================================================================

    @Transactional(readOnly = true)
    public List<UserStoreAssignmentDto> getUserStoreAssignments(UUID userId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        return userStoreAssignmentRepository.findByUserIdAndTenantId(userId, tenantId).stream()
            .map(this::toUserStoreAssignmentDto)
            .toList();
    }

    @Transactional
    public UserStoreAssignmentDto assignStore(UUID userId, StoreAssignmentRequest request) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();

        User user = userRepository.findById(userId)
            .filter(u -> tenantId != null && tenantId.equals(u.getTenant().getId()))
            .orElseThrow(() -> new AccessDeniedException("User not found in current tenant"));

        com.retail.platform.stores.Store store = storeRepository.findById(request.getStoreId())
            .filter(s -> tenantId != null && tenantId.equals(s.getTenant().getId()))
            .orElseThrow(() -> new AccessDeniedException("Store not found in current tenant"));

        // Check if assignment already exists
        String roleCode = request.getRole() != null ? request.getRole() : "STAFF";
        List<UserStoreAssignment> existing = userStoreAssignmentRepository.findByUserIdAndStoreId(userId, request.getStoreId());
        if (!existing.isEmpty()) {
            UserStoreAssignment usa = existing.get(0);
            usa.setRoleCode(roleCode);
            if (request.getIsDefault() != null) {
                usa.setIsDefault(request.getIsDefault());
            }
            usa.setActive(true);
            return toUserStoreAssignmentDto(userStoreAssignmentRepository.save(usa));
        }

        UserStoreAssignment assignment = new UserStoreAssignment();
        assignment.setTenant(user.getTenant());
        assignment.setUser(user);
        assignment.setStore(store);
        assignment.setRoleCode(roleCode);
        assignment.setIsDefault(request.getIsDefault() != null ? request.getIsDefault() : false);
        assignment.setActive(true);

        return toUserStoreAssignmentDto(userStoreAssignmentRepository.save(assignment));
    }

    @Transactional
    public void removeStoreAssignment(UUID userId, UUID storeId) {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        userStoreAssignmentRepository.findByUserIdAndStoreId(userId, storeId).stream()
            .filter(usa -> tenantId == null || tenantId.equals(usa.getTenant().getId()))
            .findFirst()
            .ifPresent(usa -> {
                usa.setActive(false);
                userStoreAssignmentRepository.save(usa);
            });
    }

    private UUID getTenantIdForUserRole(UserRole ur) {
        return ur.getRole() != null && ur.getRole().getTenant() != null
            ? ur.getRole().getTenant().getId()
            : null;
    }

    @Transactional(readOnly = true)
    public List<RoleDto> listRoles() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            return List.of();
        }
        return roleRepository.findByTenantId(tenantId).stream()
            .map(this::toRoleDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionDto> listPermissions() {
        return permissionRepository.findAll().stream()
            .map(this::toPermissionDto)
            .toList();
    }

    private Set<String> userRolePermissions(UUID userId) {
        Set<String> permissions = new HashSet<>();
        List<UserRole> userRoles = userRoleRepository.findActiveByUserId(userId);
        for (UserRole ur : userRoles) {
            List<RolePermission> rolePermissions = roleRepository.getPermissionsForRole(ur.getRole().getId());
            for (RolePermission rp : rolePermissions) {
                permissions.add(rp.getPermission().getCode());
            }
        }
        return permissions;
    }

    private UserDto toUserDto(User user) {
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setExternalId(user.getExternalId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPhone(user.getPhone());
        dto.setAvatarUrl(user.getAvatarUrl());
        dto.setLocale(user.getLocale());
        dto.setTimezone(user.getTimezone());
        dto.setStatus(user.getStatus());
        dto.setTenantId(user.getTenant() != null ? user.getTenant().getId() : null);
        dto.setTenantCode(user.getTenant() != null ? user.getTenant().getCode() : null);
        dto.setTenantName(user.getTenant() != null ? user.getTenant().getName() : null);
        dto.setLastLoginAt(user.getLastLoginAt());
        return dto;
    }

    private TenantDto toTenantDto(Tenant tenant) {
        TenantDto dto = new TenantDto();
        dto.setId(tenant.getId());
        dto.setCode(tenant.getCode());
        dto.setName(tenant.getName());
        dto.setDisplayName(tenant.getDisplayName());
        dto.setDescription(tenant.getDescription());
        dto.setStatus(tenant.getStatus());
        dto.setSettings(tenant.getSettings());
        dto.setBranding(tenant.getBranding());
        return dto;
    }

    private RoleDto toRoleDto(Role role) {
        RoleDto dto = new RoleDto();
        dto.setId(role.getId());
        dto.setCode(role.getCode());
        dto.setName(role.getName());
        dto.setDescription(role.getDescription());
        dto.setSystem(role.getIsSystem());
        return dto;
    }

    private PermissionDto toPermissionDto(Permission permission) {
        PermissionDto dto = new PermissionDto();
        dto.setId(permission.getId());
        dto.setCode(permission.getCode());
        dto.setName(permission.getName());
        dto.setDescription(permission.getDescription());
        dto.setCategory(permission.getCategory());
        dto.setResource(permission.getResource());
        dto.setAction(permission.getAction());
        dto.setSystem(permission.getIsSystem());
        return dto;
    }

    private UserRoleAssignmentDto toUserRoleAssignmentDto(UserRole ur) {
        Role role = ur.getRole();
        UserRoleAssignmentDto dto = new UserRoleAssignmentDto();
        dto.setId(ur.getId());
        dto.setUserId(ur.getUser().getId());
        dto.setRoleId(role.getId());
        dto.setRoleCode(role.getCode());
        dto.setRoleName(role.getName());
        dto.setScopeType(ur.getScopeType());
        dto.setScopeId(ur.getScopeId());
        dto.setAssignedBy(ur.getAssignedBy());
        dto.setAssignedAt(ur.getAssignedAt());
        dto.setExpiresAt(ur.getExpiresAt());
        dto.setActive(ur.getActive());
        return dto;
    }

    private UserStoreAssignmentDto toUserStoreAssignmentDto(UserStoreAssignment usa) {
        com.retail.platform.stores.Store store = usa.getStore();
        UserStoreAssignmentDto dto = new UserStoreAssignmentDto();
        dto.setId(usa.getId());
        dto.setUserId(usa.getUser().getId());
        dto.setStoreId(store.getId());
        dto.setStoreCode(store.getCode());
        dto.setStoreName(store.getName());
        dto.setRole(usa.getRoleCode());
        dto.setIsDefault(usa.getIsDefault());
        dto.setActive(usa.getActive());
        dto.setAssignedAt(usa.getAssignedAt());
        return dto;
    }

    // ============================================================================
    // DTOs
    // ============================================================================

    public record UserContext(
        UserDto user,
        TenantDto tenant,
        List<String> roles,
        Set<String> permissions
    ) {
        public static UserContext empty() {
            return new UserContext(null, null, List.of(), Set.of());
        }
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UserDto {
        private UUID id;
        private String externalId;
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private String phone;
        private String avatarUrl;
        private String locale;
        private String timezone;
        private String status;
        private UUID tenantId;
        private String tenantCode;
        private String tenantName;
        private List<String> roles;
        private java.util.Set<String> permissions;
        private java.time.Instant lastLoginAt;
    }

    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TenantDto {
        private UUID id;
        private String code;
        private String name;
        private String displayName;
        private String description;
        private String status;
        private java.util.Map<String, Object> settings;
        private java.util.Map<String, Object> branding;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class RoleDto {
        private UUID id;
        private String code;
        private String name;
        private String description;
        private Boolean system;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class PermissionDto {
        private UUID id;
        private String code;
        private String name;
        private String description;
        private String category;
        private String resource;
        private String action;
        private Boolean system;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UserUpdateRequest {
        private String email;
        private String username;
        private String firstName;
        private String lastName;
        private String phone;
        private String locale;
        private String timezone;
        private String status;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class CreateUserRequest {
        @jakarta.validation.constraints.Email
        @jakarta.validation.constraints.NotBlank
        private String email;
        private String username;
        private String firstName;
        private String lastName;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UserRoleAssignmentDto {
        private UUID id;
        private UUID userId;
        private UUID roleId;
        private String roleCode;
        private String roleName;
        private AuthorizationService.ScopeType scopeType;
        private UUID scopeId;
        private UUID assignedBy;
        private java.time.Instant assignedAt;
        private java.time.Instant expiresAt;
        private Boolean active;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class RoleAssignmentRequest {
        private UUID roleId;
        private AuthorizationService.ScopeType scopeType;
        private UUID scopeId;
        private java.time.Instant expiresAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class UserStoreAssignmentDto {
        private UUID id;
        private UUID userId;
        private UUID storeId;
        private String storeCode;
        private String storeName;
        private String role;
        private Boolean isDefault;
        private Boolean active;
        private java.time.Instant assignedAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class StoreAssignmentRequest {
        private UUID storeId;
        private String role;
        private Boolean isDefault;
    }
}
