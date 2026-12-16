package com.retail.platform.identity;

import com.retail.platform.tenancy.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface KeycloakRoleMappingRepository extends JpaRepository<KeycloakRoleMapping, UUID> {

    @Query("SELECT krm FROM KeycloakRoleMapping krm WHERE krm.tenant.id = :tenantId AND krm.active = true")
    List<KeycloakRoleMapping> findActiveByTenant(@Param("tenantId") UUID tenantId);

    @Query("SELECT krm FROM KeycloakRoleMapping krm WHERE krm.tenant.id = :tenantId AND krm.keycloakRoleCode = :keycloakRoleCode AND (krm.keycloakClientId = :clientId OR krm.keycloakClientId IS NULL) AND krm.active = true")
    Optional<KeycloakRoleMapping> findByTenantAndKeycloakRole(@Param("tenantId") UUID tenantId, @Param("keycloakRoleCode") String keycloakRoleCode, @Param("clientId") String clientId);

    @Query("SELECT krm FROM KeycloakRoleMapping krm WHERE krm.tenant.id = :tenantId AND krm.keycloakRoleCode = :keycloakRoleCode AND krm.keycloakClientId = :clientId AND krm.active = true")
    Optional<KeycloakRoleMapping> findByTenantAndKeycloakRoleAndClient(@Param("tenantId") UUID tenantId, @Param("keycloakRoleCode") String keycloakRoleCode, @Param("clientId") String clientId);

    @Query("SELECT krm FROM KeycloakRoleMapping krm WHERE krm.tenant.id = :tenantId AND krm.keycloakClientId IS NOT NULL AND krm.active = true")
    List<KeycloakRoleMapping> findActiveClientRoleMappingsByTenant(@Param("tenantId") UUID tenantId);

    @Query("SELECT krm FROM KeycloakRoleMapping krm WHERE krm.tenant.id = :tenantId AND krm.keycloakClientId IS NULL AND krm.active = true")
    List<KeycloakRoleMapping> findActiveRealmRoleMappingsByTenant(@Param("tenantId") UUID tenantId);
}