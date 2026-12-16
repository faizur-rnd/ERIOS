package com.retail.platform.knowledge;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "knowledge_documents", indexes = {
    @Index(name = "idx_knowledge_documents_tenant", columnList = "tenant_id"),
    @Index(name = "idx_knowledge_documents_status", columnList = "tenant_id, status")
})
@Getter
@Setter
public class KnowledgeDocument extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "store_id")
    private UUID storeId;

    @NotBlank
    @Size(max = 500)
    @Column(name = "title", nullable = false, length = 500)
    private String title;

    @Column(name = "category", nullable = false, length = 100)
    private String category = "GENERAL";

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DocumentStatus status = DocumentStatus.DRAFT;

    @Column(name = "classification", nullable = false, length = 30)
    private String classification = "INTERNAL";

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType = "MANUAL";

    @Size(max = 1000)
    @Column(name = "source_uri", length = 1000)
    private String sourceUri;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tags", columnDefinition = "JSONB", nullable = false)
    private List<String> tags = new ArrayList<>();

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "published_at")
    private Instant publishedAt;

    public enum DocumentStatus {
        DRAFT, PUBLISHED, ARCHIVED
    }
}
