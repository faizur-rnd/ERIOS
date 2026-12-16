package com.retail.platform.identity;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import com.retail.platform.security.AuthorizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/identity")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Identity", description = "User, role and permission identity context")
public class IdentityController {

    private final IdentityService identityService;

    @GetMapping("/context")
    @Operation(summary = "Resolve identity context", description = "Returns the authenticated user, tenant, roles and permissions")
    public ResponseEntity<ApiResponse<IdentityService.UserContext>> resolveContext() {
        return ResponseEntity.ok(ApiResponse.success(identityService.resolveContext()));
    }

    @GetMapping("/users")
    @Operation(summary = "List users", description = "Get paginated list of users in the current tenant")
    @PreAuthorize("@authz.hasPermission('users:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<IdentityService.UserDto>>> listUsers(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(identityService.listUsers(pageable))));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get user", description = "Get a user by ID within the current tenant")
    @PreAuthorize("@authz.hasPermission('users:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<IdentityService.UserDto>> getUser(@PathVariable("userId") UUID userId) {
        return identityService.getUser(userId)
            .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/users/{userId}")
    @Operation(summary = "Update user", description = "Update a user's profile within the current tenant")
    @PreAuthorize("@authz.hasPermission('users:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<IdentityService.UserDto>> updateUser(
            @PathVariable("userId") UUID userId,
            @Valid @RequestBody IdentityService.UserUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(identityService.updateUser(userId, request)));
    }

    @PostMapping("/users")
    @Operation(summary = "Create user", description = "Create a user in the current tenant")
    @PreAuthorize("@authz.hasPermission('users:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<IdentityService.UserDto>> createUser(
            @Valid @RequestBody IdentityService.CreateUserRequest request) {
        return ResponseEntity.ok(ApiResponse.success(identityService.createUser(request)));
    }

    @DeleteMapping("/users/{userId}")
    @Operation(summary = "Delete user", description = "Soft-delete a user in the current tenant")
    @PreAuthorize("@authz.hasPermission('users:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable("userId") UUID userId) {
        identityService.deleteUser(userId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/users/{userId}/roles")
    @Operation(summary = "Get user roles", description = "Get all role assignments for a user with scope information")
    @PreAuthorize("@authz.hasPermission('users:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<List<IdentityService.UserRoleAssignmentDto>>> getUserRoles(@PathVariable("userId") UUID userId) {
        return ResponseEntity.ok(ApiResponse.success(identityService.getUserRoleAssignments(userId)));
    }

    @PostMapping("/users/{userId}/roles")
    @Operation(summary = "Assign role to user", description = "Assign a role to a user with optional scope")
    @PreAuthorize("@authz.hasPermission('users:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<IdentityService.UserRoleAssignmentDto>> assignRole(
            @PathVariable("userId") UUID userId,
            @Valid @RequestBody IdentityService.RoleAssignmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(identityService.assignRole(userId, request)));
    }

    @DeleteMapping("/users/{userId}/roles/{roleId}")
    @Operation(summary = "Remove role from user", description = "Remove a role assignment from a user")
    @PreAuthorize("@authz.hasPermission('users:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> removeRole(
            @PathVariable("userId") UUID userId,
            @PathVariable("roleId") UUID roleId,
            @RequestParam(required = false) String scopeType,
            @RequestParam(required = false) UUID scopeId) {
        identityService.removeRole(userId, roleId, scopeType, scopeId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/users/{userId}/store-assignments")
    @Operation(summary = "Get user store assignments", description = "Get all store assignments for a user")
    @PreAuthorize("@authz.hasPermission('users:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<List<IdentityService.UserStoreAssignmentDto>>> getUserStoreAssignments(@PathVariable("userId") UUID userId) {
        return ResponseEntity.ok(ApiResponse.success(identityService.getUserStoreAssignments(userId)));
    }

    @PostMapping("/users/{userId}/store-assignments")
    @Operation(summary = "Assign store to user", description = "Assign a store to a user with role")
    @PreAuthorize("@authz.hasPermission('users:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<IdentityService.UserStoreAssignmentDto>> assignStore(
            @PathVariable("userId") UUID userId,
            @Valid @RequestBody IdentityService.StoreAssignmentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(identityService.assignStore(userId, request)));
    }

    @DeleteMapping("/users/{userId}/store-assignments/{storeId}")
    @Operation(summary = "Remove store assignment", description = "Remove a store assignment from a user")
    @PreAuthorize("@authz.hasPermission('users:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> removeStoreAssignment(
            @PathVariable("userId") UUID userId,
            @PathVariable("storeId") UUID storeId) {
        identityService.removeStoreAssignment(userId, storeId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/roles")
    @Operation(summary = "List roles", description = "Get all roles in the current tenant")
    public ResponseEntity<ApiResponse<List<IdentityService.RoleDto>>> listRoles() {
        return ResponseEntity.ok(ApiResponse.success(identityService.listRoles()));
    }

    @GetMapping("/permissions")
    @Operation(summary = "List permissions", description = "Get the permission catalog")
    public ResponseEntity<ApiResponse<List<IdentityService.PermissionDto>>> listPermissions() {
        return ResponseEntity.ok(ApiResponse.success(identityService.listPermissions()));
    }
}
