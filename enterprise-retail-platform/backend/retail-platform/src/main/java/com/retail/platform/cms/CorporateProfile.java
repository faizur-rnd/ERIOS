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
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "corporate_profiles")
@Getter
@Setter
public class CorporateProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Column(name = "org_name_en", nullable = false)
    private String orgNameEn;

    @Column(name = "org_name_ar")
    private String orgNameAr;

    @Column(name = "tagline_en", length = 500)
    private String taglineEn;

    @Column(name = "tagline_ar", length = 500)
    private String taglineAr;

    @Column(name = "overview_en", columnDefinition = "TEXT")
    private String overviewEn;

    @Column(name = "overview_ar", columnDefinition = "TEXT")
    private String overviewAr;

    @Column(name = "philosophy_en", columnDefinition = "TEXT")
    private String philosophyEn;

    @Column(name = "philosophy_ar", columnDefinition = "TEXT")
    private String philosophyAr;

    @Column(name = "history_en", columnDefinition = "TEXT")
    private String historyEn;

    @Column(name = "history_ar", columnDefinition = "TEXT")
    private String historyAr;

    @Column(name = "vision_en", columnDefinition = "TEXT")
    private String visionEn;

    @Column(name = "vision_ar", columnDefinition = "TEXT")
    private String visionAr;

    @Column(name = "mission_en", columnDefinition = "TEXT")
    private String missionEn;

    @Column(name = "mission_ar", columnDefinition = "TEXT")
    private String missionAr;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "values_json", columnDefinition = "JSONB", nullable = false)
    private List<Map<String, Object>> valuesJson = List.of();

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "favicon_url", length = 500)
    private String faviconUrl;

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

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;
}
