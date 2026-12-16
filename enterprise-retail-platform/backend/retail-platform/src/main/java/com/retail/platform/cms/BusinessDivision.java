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
@Table(name = "business_divisions")
@Getter
@Setter
public class BusinessDivision {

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

    @Column(name = "tagline_en", length = 500)
    private String taglineEn;

    @Column(name = "tagline_ar", length = 500)
    private String taglineAr;

    @Column(name = "intro_en", columnDefinition = "TEXT")
    private String introEn;

    @Column(name = "intro_ar", columnDefinition = "TEXT")
    private String introAr;

    @Column(name = "overview_en", columnDefinition = "TEXT")
    private String overviewEn;

    @Column(name = "overview_ar", columnDefinition = "TEXT")
    private String overviewAr;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "banner_url", length = 500)
    private String bannerUrl;

    @Column(name = "contact_email")
    private String contactEmail;

    @Column(name = "contact_phone", length = 50)
    private String contactPhone;

    @Column(name = "whatsapp_number", length = 50)
    private String whatsappNumber;

    @Column(name = "seo_title_en")
    private String seoTitleEn;

    @Column(name = "seo_title_ar")
    private String seoTitleAr;

    @Column(name = "seo_description_en", length = 500)
    private String seoDescriptionEn;

    @Column(name = "seo_description_ar", length = 500)
    private String seoDescriptionAr;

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

    @Column(name = "assigned_manager_id")
    private UUID assignedManagerId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
