package com.retail.platform.suppliers;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    Optional<Supplier> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);

    @Query("""
        SELECT s FROM Supplier s
        WHERE s.tenant.id = :tenantId
        AND (:status IS NULL OR s.status = :status)
        AND (:category IS NULL OR s.category = :category)
        AND (:search IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
             OR LOWER(s.code) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY s.name
        """)
    Page<Supplier> search(
        @Param("tenantId") UUID tenantId,
        @Param("status") Supplier.SupplierStatus status,
        @Param("category") String category,
        @Param("search") String search,
        Pageable pageable
    );

    long countByTenantIdAndStatus(UUID tenantId, Supplier.SupplierStatus status);

    @Query("SELECT COALESCE(AVG(s.leadTimeDays), 0) FROM Supplier s WHERE s.tenant.id = :tenantId")
    Double averageLeadTime(@Param("tenantId") UUID tenantId);
}
