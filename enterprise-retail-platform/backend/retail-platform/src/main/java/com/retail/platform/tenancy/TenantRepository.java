package com.retail.platform.tenancy;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    Optional<Tenant> findByCode(String code);

    @Query("SELECT t FROM Tenant t WHERE t.code = :code AND t.status = 'ACTIVE'")
    Optional<Tenant> findActiveByCode(@Param("code") String code);

    boolean existsByCode(String code);
}