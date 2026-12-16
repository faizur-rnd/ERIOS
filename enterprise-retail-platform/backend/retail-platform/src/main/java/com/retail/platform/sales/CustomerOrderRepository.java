package com.retail.platform.sales;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, UUID> {

    Optional<CustomerOrder> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndOrderNumber(UUID tenantId, String orderNumber);

    @Query("""
        SELECT o FROM CustomerOrder o
        WHERE o.tenant.id = :tenantId
        AND (:status IS NULL OR o.status = :status)
        AND (:search IS NULL OR LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :search, '%'))
             OR LOWER(o.customerEmail) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY o.placedAt DESC
        """)
    Page<CustomerOrder> search(
        @Param("tenantId") UUID tenantId,
        @Param("status") CustomerOrder.OrderStatus status,
        @Param("search") String search,
        Pageable pageable
    );

    @Query("""
        SELECT o FROM CustomerOrder o
        WHERE o.tenant.id = :tenantId
        AND o.status <> 'CANCELLED'
        AND o.placedAt >= :start AND o.placedAt < :end
        ORDER BY o.placedAt
        """)
    List<CustomerOrder> findInPeriod(@Param("tenantId") UUID tenantId,
                                     @Param("start") Instant start,
                                     @Param("end") Instant end);

    @Query("""
        SELECT COALESCE(SUM(o.total), 0) FROM CustomerOrder o
        WHERE o.tenant.id = :tenantId AND o.status <> 'CANCELLED'
        AND o.placedAt >= :start AND o.placedAt < :end
        """)
    BigDecimal sumRevenue(@Param("tenantId") UUID tenantId,
                          @Param("start") Instant start,
                          @Param("end") Instant end);

    @Query("""
        SELECT COUNT(o) FROM CustomerOrder o
        WHERE o.tenant.id = :tenantId AND o.status <> 'CANCELLED'
        AND o.placedAt >= :start AND o.placedAt < :end
        """)
    long countInPeriod(@Param("tenantId") UUID tenantId,
                       @Param("start") Instant start,
                       @Param("end") Instant end);

    long countByTenantIdAndStatus(UUID tenantId, CustomerOrder.OrderStatus status);
}
