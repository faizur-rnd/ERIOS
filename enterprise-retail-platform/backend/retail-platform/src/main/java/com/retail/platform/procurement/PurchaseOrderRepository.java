package com.retail.platform.procurement;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    Optional<PurchaseOrder> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndPoNumber(UUID tenantId, String poNumber);

    long countByTenantIdAndStatus(UUID tenantId, PurchaseOrder.PurchaseOrderStatus status);

    @Query("""
        SELECT o FROM PurchaseOrder o
        WHERE o.tenant.id = :tenantId
        AND (:status IS NULL OR o.status = :status)
        AND (:priority IS NULL OR o.priority = :priority)
        AND (:search IS NULL OR LOWER(o.poNumber) LIKE LOWER(CONCAT('%', :search, '%'))
             OR LOWER(o.supplier.name) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY o.createdAt DESC
        """)
    Page<PurchaseOrder> search(
        @Param("tenantId") UUID tenantId,
        @Param("status") PurchaseOrder.PurchaseOrderStatus status,
        @Param("priority") PurchaseOrder.Priority priority,
        @Param("search") String search,
        Pageable pageable
    );

    @Query("SELECT COALESCE(SUM(o.total), 0) FROM PurchaseOrder o WHERE o.tenant.id = :tenantId AND o.status = :status")
    java.math.BigDecimal sumTotalByStatus(@Param("tenantId") UUID tenantId,
                                          @Param("status") PurchaseOrder.PurchaseOrderStatus status);
}
