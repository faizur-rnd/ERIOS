package com.retail.platform.security;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {

    @Query("SELECT e FROM AuditEvent e WHERE e.tenant.id = :tenantId AND e.timestamp BETWEEN :start AND :end ORDER BY e.timestamp DESC")
    Page<AuditEvent> findByTenantAndTimeRange(@Param("tenantId") UUID tenantId, @Param("start") Instant start, @Param("end") Instant end, Pageable pageable);

    @Query("SELECT e FROM AuditEvent e WHERE e.user.id = :userId AND e.timestamp BETWEEN :start AND :end ORDER BY e.timestamp DESC")
    Page<AuditEvent> findByUserAndTimeRange(@Param("userId") UUID userId, @Param("start") Instant start, @Param("end") Instant end, Pageable pageable);

    @Query("SELECT e FROM AuditEvent e WHERE e.eventType = :eventType AND e.timestamp BETWEEN :start AND :end ORDER BY e.timestamp DESC")
    Page<AuditEvent> findByEventTypeAndTimeRange(@Param("eventType") String eventType, @Param("start") Instant start, @Param("end") Instant end, Pageable pageable);

    @Query("SELECT e FROM AuditEvent e WHERE e.result = :result AND e.timestamp BETWEEN :start AND :end ORDER BY e.timestamp DESC")
    Page<AuditEvent> findByResultAndTimeRange(@Param("result") String result, @Param("start") Instant start, @Param("end") Instant end, Pageable pageable);

    @Query("SELECT COUNT(e) FROM AuditEvent e WHERE e.tenant.id = :tenantId AND e.timestamp > :since")
    long countByTenantSince(@Param("tenantId") UUID tenantId, @Param("since") Instant since);

    List<AuditEvent> findByResourceTypeAndResourceId(String resourceType, UUID resourceId);
}