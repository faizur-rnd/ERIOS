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
@Table(name = "career_vacancies")
@Getter
@Setter
public class CareerVacancy {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Column(nullable = false, unique = true, length = 180)
    private String slug;

    @Column(name = "business_id")
    private UUID businessId;

    @NotBlank
    @Column(name = "title_en", nullable = false)
    private String titleEn;

    @Column(name = "title_ar")
    private String titleAr;

    @NotBlank
    @Column(nullable = false, length = 120)
    private String department;

    @NotBlank
    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @NotBlank
    @Column(name = "location_en", nullable = false)
    private String locationEn;

    @Column(name = "location_ar")
    private String locationAr;

    @Column(name = "employment_type", nullable = false, length = 50)
    private String employmentType = "FULL_TIME";

    @NotBlank
    @Column(name = "description_en", nullable = false, columnDefinition = "TEXT")
    private String descriptionEn;

    @Column(name = "description_ar", columnDefinition = "TEXT")
    private String descriptionAr;

    @Column(name = "responsibilities_en", columnDefinition = "TEXT")
    private String responsibilitiesEn;

    @Column(name = "responsibilities_ar", columnDefinition = "TEXT")
    private String responsibilitiesAr;

    @Column(name = "requirements_en", columnDefinition = "TEXT")
    private String requirementsEn;

    @Column(name = "requirements_ar", columnDefinition = "TEXT")
    private String requirementsAr;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "publishing_status", nullable = false, length = 20)
    private PublishingStatus publishingStatus = PublishingStatus.DRAFT;

    @Column(name = "published_at")
    private Instant publishedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
