package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "page_sections")
@Getter
@Setter
public class PageSection {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Column(name = "page_id", nullable = false)
    private UUID pageId;

    @NotBlank
    @Column(name = "section_key", nullable = false, length = 100)
    private String sectionKey;

    @NotBlank
    @Column(name = "section_type", nullable = false, length = 50)
    private String sectionType;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    @Column(name = "is_visible", nullable = false)
    private Boolean isVisible = true;

    @Column(name = "is_locked", nullable = false)
    private Boolean isLocked = false;

    @Column(name = "schema_version", nullable = false)
    private Integer schemaVersion = 1;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_en", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> payloadEn = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_ar", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> payloadAr = Map.of();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
