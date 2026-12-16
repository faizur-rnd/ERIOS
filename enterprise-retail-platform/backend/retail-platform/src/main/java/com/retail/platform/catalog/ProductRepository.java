package com.retail.platform.catalog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findByTenantIdAndSku(UUID tenantId, String sku);

    Optional<Product> findByTenantIdAndBarcode(UUID tenantId, String barcode);

    @Query("SELECT p FROM Product p WHERE p.tenant.id = :tenantId AND p.status = 'ACTIVE' ORDER BY p.name")
    List<Product> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT p FROM Product p WHERE p.tenant.id = :tenantId AND p.category.id = :categoryId AND p.status = 'ACTIVE' ORDER BY p.name")
    List<Product> findActiveByTenantIdAndCategoryId(@Param("tenantId") UUID tenantId, @Param("categoryId") UUID categoryId);

    @Query("SELECT p FROM Product p WHERE p.tenant.id = :tenantId AND p.brand.id = :brandId AND p.status = 'ACTIVE' ORDER BY p.name")
    List<Product> findActiveByTenantIdAndBrandId(@Param("tenantId") UUID tenantId, @Param("brandId") UUID brandId);

    @Query("SELECT p FROM Product p WHERE p.tenant.id = :tenantId AND p.status = 'ACTIVE' AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(p.barcode) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR LOWER(p.description) LIKE LOWER(CONCAT('%', :searchTerm, '%'))) ORDER BY p.name")
    List<Product> searchActiveByTenantId(@Param("tenantId") UUID tenantId, @Param("searchTerm") String searchTerm);

    Page<Product> findByTenantIdAndStatus(UUID tenantId, Product.ProductStatus status, Pageable pageable);

    boolean existsByTenantIdAndSku(UUID tenantId, String sku);

    boolean existsByTenantIdAndBarcode(UUID tenantId, String barcode);
}