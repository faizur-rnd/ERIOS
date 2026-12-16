package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cms_brands")
@Getter
@Setter
public class CmsBrand {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Column(nullable = false, unique = true, length = 150)
    private String slug;

    @Column(name = "category_id")
    private UUID categoryId;

    @NotBlank
    @Column(name = "name_en", nullable = false)
    private String nameEn;

    @Column(name = "name_ar")
    private String nameAr;

    @Column(name = "short_desc_en", length = 500)
    private String shortDescEn;

    @Column(name = "short_desc_ar", length = 500)
    private String shortDescAr;

    @Column(name = "description_en", columnDefinition = "TEXT")
    private String descriptionEn;

    @Column(name = "description_ar", columnDefinition = "TEXT")
    private String descriptionAr;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    @Column(name = "website_url", length = 500)
    private String websiteUrl;

    @Column(name = "seo_title_en")
    private String seoTitleEn;

    @Column(name = "seo_title_ar")
    private String seoTitleAr;

    @Column(name = "seo_description_en", length = 500)
    private String seoDescriptionEn;

    @Column(name = "seo_description_ar", length = 500)
    private String seoDescriptionAr;

    @Column(name = "assigned_manager_id")
    private UUID assignedManagerId;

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
