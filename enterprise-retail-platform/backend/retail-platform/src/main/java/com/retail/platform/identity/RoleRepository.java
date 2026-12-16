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
public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByTenantAndCode(Tenant tenant, String code);

    Optional<Role> findByTenantIdAndCode(UUID tenantId, String code);

    List<Role> findByTenantId(UUID tenantId);

    List<Role> findByTenantIdAndIsSystem(UUID tenantId, boolean isSystem);

    @Query("SELECT rp FROM RolePermission rp WHERE rp.role.id = :roleId")
    List<RolePermission> getPermissionsForRole(@Param("roleId") UUID roleId);
}