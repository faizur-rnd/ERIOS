package com.retail.platform.knowledge;

import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class KnowledgeService {

    private final KnowledgeDocumentRepository documentRepository;
    private final TenantRepository tenantRepository;

    public Page<DocumentDto> list(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return documentRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toDto);
    }

    public DocumentDto get(UUID id) {
        UUID tenantId = requireTenantId();
        return toDto(documentRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Knowledge document not found: " + id)));
    }

    @Transactional
    public DocumentDto create(DocumentRequest request) {
        UUID tenantId = requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        KnowledgeDocument document = new KnowledgeDocument();
        document.setTenant(tenant);
        document.setStoreId(request.getStoreId());
        document.setTitle(request.getTitle());
        document.setCategory(request.getCategory() != null ? request.getCategory() : "GENERAL");
        document.setStatus(KnowledgeDocument.DocumentStatus.DRAFT);
        document.setClassification(request.getClassification() != null ? request.getClassification() : "INTERNAL");
        document.setSourceType(request.getSourceType() != null ? request.getSourceType() : "MANUAL");
        document.setSourceUri(request.getSourceUri());
        document.setContent(request.getContent());
        document.setTags(request.getTags() != null ? request.getTags() : new ArrayList<>());
        document.setCreatedBy(TenantContext.getCurrentUserIdAsUuid());
        document = documentRepository.save(document);
        log.info("Created knowledge document '{}' for tenant {}", document.getTitle(), tenantId);
        return toDto(document);
    }

    @Transactional
    public DocumentDto update(UUID id, DocumentRequest request) {
        UUID tenantId = requireTenantId();
        KnowledgeDocument document = documentRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Knowledge document not found: " + id));
        document.setTitle(request.getTitle());
        if (request.getCategory() != null) document.setCategory(request.getCategory());
        if (request.getClassification() != null) document.setClassification(request.getClassification());
        if (request.getSourceType() != null) document.setSourceType(request.getSourceType());
        document.setSourceUri(request.getSourceUri());
        document.setContent(request.getContent());
        if (request.getTags() != null) document.setTags(request.getTags());
        return toDto(documentRepository.save(document));
    }

    @Transactional
    public DocumentDto publish(UUID id) {
        UUID tenantId = requireTenantId();
        KnowledgeDocument document = documentRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Knowledge document not found: " + id));
        document.setStatus(KnowledgeDocument.DocumentStatus.PUBLISHED);
        if (document.getPublishedAt() == null) {
            document.setPublishedAt(Instant.now());
        }
        return toDto(documentRepository.save(document));
    }

    @Transactional
    public void delete(UUID id) {
        UUID tenantId = requireTenantId();
        KnowledgeDocument document = documentRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Knowledge document not found: " + id));
        documentRepository.delete(document);
    }

    public List<DocumentDto> search(String query) {
        UUID tenantId = requireTenantId();
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return documentRepository.searchByStatus(tenantId, KnowledgeDocument.DocumentStatus.PUBLISHED,
            query.trim(), Pageable.ofSize(10)).stream().map(this::toDto).toList();
    }

    public Map<String, Object> summary() {
        UUID tenantId = requireTenantId();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("published", documentRepository.countByTenantIdAndStatus(
            tenantId, KnowledgeDocument.DocumentStatus.PUBLISHED));
        summary.put("drafts", documentRepository.countByTenantIdAndStatus(
            tenantId, KnowledgeDocument.DocumentStatus.DRAFT));
        summary.put("archived", documentRepository.countByTenantIdAndStatus(
            tenantId, KnowledgeDocument.DocumentStatus.ARCHIVED));
        return summary;
    }

    private DocumentDto toDto(KnowledgeDocument d) {
        DocumentDto dto = new DocumentDto();
        dto.setId(d.getId());
        dto.setTitle(d.getTitle());
        dto.setCategory(d.getCategory());
        dto.setStatus(d.getStatus() != null ? d.getStatus().name() : null);
        dto.setClassification(d.getClassification());
        dto.setSourceType(d.getSourceType());
        dto.setSourceUri(d.getSourceUri());
        dto.setContent(d.getContent());
        dto.setTags(d.getTags());
        dto.setPublishedAt(d.getPublishedAt());
        dto.setCreatedAt(d.getCreatedAt());
        dto.setUpdatedAt(d.getUpdatedAt());
        return dto;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class DocumentDto {
        private UUID id;
        private String title;
        private String category;
        private String status;
        private String classification;
        private String sourceType;
        private String sourceUri;
        private String content;
        private List<String> tags;
        private Instant publishedAt;
        private Instant createdAt;
        private Instant updatedAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class DocumentRequest {
        @jakarta.validation.constraints.NotBlank
        private String title;
        private String category;
        private String classification;
        private String sourceType;
        private String sourceUri;
        private String content;
        private List<String> tags;
        private UUID storeId;
    }
}
