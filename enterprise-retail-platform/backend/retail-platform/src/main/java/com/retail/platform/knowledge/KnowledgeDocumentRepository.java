package com.retail.platform.knowledge;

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
public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {

    Page<KnowledgeDocument> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Optional<KnowledgeDocument> findByIdAndTenantId(UUID id, UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, KnowledgeDocument.DocumentStatus status);

    @Query("""
        SELECT d FROM KnowledgeDocument d
        WHERE d.tenant.id = :tenantId
          AND d.status = :status
          AND (LOWER(d.title) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(d.content) LIKE LOWER(CONCAT('%', :query, '%')))
        ORDER BY d.publishedAt DESC
        """)
    List<KnowledgeDocument> searchByStatus(@Param("tenantId") UUID tenantId,
                                           @Param("status") KnowledgeDocument.DocumentStatus status,
                                           @Param("query") String query,
                                           Pageable pageable);
}
