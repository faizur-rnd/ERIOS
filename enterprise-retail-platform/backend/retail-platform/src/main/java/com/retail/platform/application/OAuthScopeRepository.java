package com.retail.platform.application;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OAuthScopeRepository extends JpaRepository<OAuthScope, UUID> {

    Optional<OAuthScope> findByCode(String code);

    boolean existsByCode(String code);

    List<OAuthScope> findByTenantId(UUID tenantId);

    List<OAuthScope> findByTenantIdIsNull();

    @Query("SELECT s FROM OAuthScope s WHERE s.tenantId IS NULL OR s.tenantId = :tenantId")
    List<OAuthScope> findVisibleToTenant(@Param("tenantId") UUID tenantId);
}
