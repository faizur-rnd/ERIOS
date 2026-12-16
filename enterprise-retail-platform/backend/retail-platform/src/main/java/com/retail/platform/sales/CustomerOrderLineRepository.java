package com.retail.platform.sales;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CustomerOrderLineRepository extends JpaRepository<CustomerOrderLine, UUID> {

    List<CustomerOrderLine> findByOrderId(UUID orderId);

    @Query("""
        SELECT l.productName, SUM(l.lineTotal), SUM(l.quantity)
        FROM CustomerOrderLine l
        WHERE l.tenant.id = :tenantId
        GROUP BY l.productName
        ORDER BY SUM(l.lineTotal) DESC
        """)
    List<Object[]> topProducts(@Param("tenantId") UUID tenantId, Pageable pageable);

    @Query("""
        SELECT l.productName, SUM(l.lineTotal), SUM(l.quantity)
        FROM CustomerOrderLine l
        WHERE l.tenant.id = :tenantId
        AND l.order.store.id IN :storeIds
        GROUP BY l.productName
        ORDER BY SUM(l.lineTotal) DESC
        """)
    List<Object[]> topProductsByStoreIds(@Param("tenantId") UUID tenantId,
                                         @Param("storeIds") List<UUID> storeIds,
                                         Pageable pageable);
}
