package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "corporate_pages")
@Getter
@Setter
public class CorporatePage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Column(nullable = false, unique = true, length = 150)
    private String slug;

    @Column(name = "page_type", nullable = false, length = 50)
    private String pageType = "STANDARD";

    @NotBlank
    @Column(name = "title_en", nullable = false)
    private String titleEn;

    @Column(name = "title_ar")
    private String titleAr;

    @Column(name = "subtitle_en", length = 500)
    private String subtitleEn;

    @Column(name = "subtitle_ar", length = 500)
    private String subtitleAr;

    @Column(name = "seo_title_en")
    private String seoTitleEn;

    @Column(name = "seo_title_ar")
    private String seoTitleAr;

    @Column(name = "seo_description_en", length = 500)
    private String seoDescriptionEn;

    @Column(name = "seo_description_ar", length = 500)
    private String seoDescriptionAr;

    @Column(name = "canonical_url", length = 500)
    private String canonicalUrl;

    @Column(name = "og_image_url", length = 500)
    private String ogImageUrl;

    @Column(name = "is_indexable", nullable = false)
    private Boolean isIndexable = true;

    @Column(name = "is_enabled", nullable = false)
    private Boolean isEnabled = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "allowed_section_types", columnDefinition = "JSONB", nullable = false)
    private List<String> allowedSectionTypes = List.of();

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

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
