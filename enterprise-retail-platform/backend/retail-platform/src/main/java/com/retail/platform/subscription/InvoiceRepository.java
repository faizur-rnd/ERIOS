package com.retail.platform.subscription;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    List<Invoice> findByTenantId(UUID tenantId);

    Page<Invoice> findByTenantId(UUID tenantId, Pageable pageable);

    List<Invoice> findBySubscriptionId(UUID subscriptionId);

    List<Invoice> findByStatus(Invoice.InvoiceStatus status);

    List<Invoice> findByTenantIdAndStatusIn(UUID tenantId, List<Invoice.InvoiceStatus> statuses);

    List<Invoice> findByDueDateBeforeAndStatusIn(Instant now, List<Invoice.InvoiceStatus> statuses);

    @Query("SELECT i FROM Invoice i WHERE i.tenantId = :tenantId ORDER BY i.createdAt DESC")
    List<Invoice> findByTenantIdOrderByCreatedAtDesc(@Param("tenantId") UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, Invoice.InvoiceStatus status);
}