package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
@Table(name = "cms_store_profiles")
@Getter
@Setter
public class CmsStoreProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, unique = true, length = 150)
    private String slug;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name_en", nullable = false)
    private String nameEn;

    @Size(max = 255)
    @Column(name = "name_ar")
    private String nameAr;

    @Size(max = 500)
    @Column(name = "short_desc_en", length = 500)
    private String shortDescEn;

    @Size(max = 500)
    @Column(name = "short_desc_ar", length = 500)
    private String shortDescAr;

    @Column(name = "description_en", columnDefinition = "TEXT")
    private String descriptionEn;

    @Column(name = "description_ar", columnDefinition = "TEXT")
    private String descriptionAr;

    @Size(max = 500)
    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Size(max = 500)
    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    @NotBlank
    @Size(max = 500)
    @Column(name = "storefront_url", nullable = false, length = 500)
    private String storefrontUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "branding_json", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> brandingJson = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content_json", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> contentJson = Map.of();

    @Enumerated(EnumType.STRING)
    @Column(name = "translation_status_ar", nullable = false, length = 20)
    private TranslationStatus translationStatusAr = TranslationStatus.NOT_STARTED;

    @Enumerated(EnumType.STRING)
    @Column(name = "publishing_status", nullable = false, length = 20)
    private PublishingStatus publishingStatus = PublishingStatus.DRAFT;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
