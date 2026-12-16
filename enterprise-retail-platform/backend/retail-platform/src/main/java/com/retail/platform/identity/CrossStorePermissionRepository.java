package com.retail.platform.identity;

import com.retail.platform.security.AuthorizationService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CrossStorePermissionRepository extends JpaRepository<CrossStorePermission, UUID> {

    List<CrossStorePermission> findByUserId(UUID userId);

    @Query("SELECT csp FROM CrossStorePermission csp WHERE csp.user.id = :userId AND csp.active = true AND csp.user.status = 'ACTIVE' AND (csp.expiresAt IS NULL OR csp.expiresAt > CURRENT_TIMESTAMP)")
    List<CrossStorePermission> findActiveByUserId(@Param("userId") UUID userId);

    @Query("SELECT csp FROM CrossStorePermission csp WHERE csp.user.id = :userId AND csp.active = true AND csp.user.status = 'ACTIVE' AND csp.permissionCode = :permissionCode AND csp.scopeType = :scopeType AND csp.scopeId = :scopeId AND (csp.expiresAt IS NULL OR csp.expiresAt > CURRENT_TIMESTAMP)")
    boolean existsActivePermission(@Param("userId") UUID userId, @Param("permissionCode") String permissionCode, @Param("scopeType") AuthorizationService.ScopeType scopeType, @Param("scopeId") UUID scopeId);

    @Query("SELECT csp.scopeId FROM CrossStorePermission csp WHERE csp.user.id = :userId AND csp.active = true AND csp.user.status = 'ACTIVE' AND csp.permissionCode = :permissionCode AND csp.scopeType = :scopeType AND (csp.expiresAt IS NULL OR csp.expiresAt > CURRENT_TIMESTAMP)")
    List<UUID> getGrantedStoreIds(@Param("userId") UUID userId, @Param("permissionCode") String permissionCode, @Param("scopeType") AuthorizationService.ScopeType scopeType);
}