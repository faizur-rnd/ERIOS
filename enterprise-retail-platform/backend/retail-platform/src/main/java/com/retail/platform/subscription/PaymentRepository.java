package com.retail.platform.subscription;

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
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByProviderPaymentId(String providerPaymentId);

    List<Payment> findByTenantId(UUID tenantId);

    Page<Payment> findByTenantId(UUID tenantId, Pageable pageable);

    List<Payment> findByInvoiceId(UUID invoiceId);

    List<Payment> findByStatus(Payment.PaymentStatus status);

    @Query("SELECT p FROM Payment p WHERE p.tenantId = :tenantId ORDER BY p.createdAt DESC")
    List<Payment> findByTenantIdOrderByCreatedAtDesc(@Param("tenantId") UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, Payment.PaymentStatus status);
}