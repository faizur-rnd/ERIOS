package com.retail.platform.identity;

import com.retail.platform.security.AuthorizationService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

    List<UserRole> findByUserId(UUID userId);

    @Query("SELECT ur FROM UserRole ur WHERE ur.user.id = :userId AND ur.active = true AND ur.user.status = 'ACTIVE' AND ur.role.tenant.id = ur.user.tenant.id AND (ur.expiresAt IS NULL OR ur.expiresAt > CURRENT_TIMESTAMP)")
    List<UserRole> findActiveByUserId(@Param("userId") UUID userId);

    @Query("SELECT ur FROM UserRole ur WHERE ur.user.id = :userId AND ur.active = true AND ur.user.status = 'ACTIVE' AND ur.role.tenant.id = ur.user.tenant.id AND ur.scopeType = :scopeType AND (ur.scopeId = :scopeId OR ur.scopeId IS NULL) AND (ur.expiresAt IS NULL OR ur.expiresAt > CURRENT_TIMESTAMP)")
    List<UserRole> findActiveByUserIdAndScope(@Param("userId") UUID userId, @Param("scopeType") AuthorizationService.ScopeType scopeType, @Param("scopeId") UUID scopeId);

    @Query("SELECT COUNT(ur) > 0 FROM UserRole ur WHERE ur.user.id = :userId AND ur.active = true AND ur.user.status = 'ACTIVE' AND ur.role.tenant.id = ur.user.tenant.id AND ur.role.code = :roleCode AND ur.scopeType = :scopeType AND (ur.scopeId = :scopeId OR ur.scopeId IS NULL) AND (ur.expiresAt IS NULL OR ur.expiresAt > CURRENT_TIMESTAMP)")
    boolean existsActiveRoleForUserInScope(@Param("userId") UUID userId, @Param("roleCode") String roleCode, @Param("scopeType") AuthorizationService.ScopeType scopeType, @Param("scopeId") UUID scopeId);

    @Query("SELECT COUNT(ur) > 0 FROM UserRole ur WHERE ur.user = :user AND ur.role = :role AND ur.scopeType = :scopeType AND ur.scopeId = :scopeId")
    boolean existsByUserAndRoleAndScope(@Param("user") User user, @Param("role") Role role, @Param("scopeType") AuthorizationService.ScopeType scopeType, @Param("scopeId") UUID scopeId);

    @Query("SELECT ur FROM UserRole ur WHERE ur.user.id = :userId AND ur.assignmentSource = :source")
    List<UserRole> findByUserIdAndAssignmentSource(@Param("userId") UUID userId, @Param("source") UserRole.AssignmentSource source);

    @Query("SELECT ur FROM UserRole ur WHERE ur.user.id = :userId AND ur.keycloakRoleCode = :keycloakRoleCode AND ur.assignmentSource = 'KEYCLOAK'")
    List<UserRole> findByUserIdAndKeycloakRoleCode(@Param("userId") UUID userId, @Param("keycloakRoleCode") String keycloakRoleCode);

    @Query("SELECT ur FROM UserRole ur WHERE ur.user.id = :userId AND ur.active = true AND ur.role.tenant.id = :tenantId")
    List<UserRole> findActiveByUserIdAndTenant(@Param("userId") UUID userId, @Param("tenantId") UUID tenantId);

    @Query("SELECT ur FROM UserRole ur WHERE ur.user.id = :userId AND ur.role.id = :roleId AND ur.scopeType = :scopeType AND (ur.scopeId = :scopeId OR (:scopeId IS NULL AND ur.scopeId IS NULL))")
    List<UserRole> findByUserIdAndRoleIdAndScope(@Param("userId") UUID userId, @Param("roleId") UUID roleId, @Param("scopeType") AuthorizationService.ScopeType scopeType, @Param("scopeId") UUID scopeId);
}