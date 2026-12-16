package com.retail.platform.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {

    Optional<Category> findByTenantIdAndCode(UUID tenantId, String code);

    @Query("SELECT c FROM Category c WHERE c.tenant.id = :tenantId AND c.isActive = true ORDER BY c.displayOrder, c.name")
    List<Category> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT c FROM Category c WHERE c.tenant.id = :tenantId AND c.legalEntity.id = :legalEntityId AND c.isActive = true ORDER BY c.displayOrder, c.name")
    List<Category> findActiveByTenantIdAndLegalEntityId(@Param("tenantId") UUID tenantId, @Param("legalEntityId") UUID legalEntityId);

    @Query("SELECT c FROM Category c WHERE c.parentCategory.id = :parentId AND c.isActive = true ORDER BY c.displayOrder, c.name")
    List<Category> findActiveByParentId(@Param("parentId") UUID parentId);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);
}