package com.retail.platform.identity;

import com.retail.platform.security.AuthorizationService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {

    List<RolePermission> findByRoleId(UUID roleId);

    @Query("SELECT rp FROM RolePermission rp WHERE rp.role.id = :roleId AND rp.scopeType = :scopeType AND (rp.scopeId = :scopeId OR rp.scopeId IS NULL)")
    List<RolePermission> findByRoleIdAndScope(@Param("roleId") UUID roleId, @Param("scopeType") AuthorizationService.ScopeType scopeType, @Param("scopeId") UUID scopeId);
}