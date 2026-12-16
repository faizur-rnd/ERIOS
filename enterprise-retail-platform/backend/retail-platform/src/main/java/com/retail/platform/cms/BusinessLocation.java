package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "business_locations")
@Getter
@Setter
public class BusinessLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Column(name = "business_id", nullable = false)
    private UUID businessId;

    @NotBlank
    @Column(name = "name_en", nullable = false)
    private String nameEn;

    @Column(name = "name_ar")
    private String nameAr;

    @Column(name = "address_en", length = 500)
    private String addressEn;

    @Column(name = "address_ar", length = 500)
    private String addressAr;

    @NotBlank
    @Column(nullable = false, length = 120)
    private String city;

    @NotBlank
    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @NotBlank
    @Column(name = "country_name_en", nullable = false, length = 100)
    private String countryNameEn;

    @Column(name = "country_name_ar", length = 100)
    private String countryNameAr;

    @Column(precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "location_category", nullable = false, length = 60)
    private String locationCategory = "OFFICE";

    @Column(name = "description_en", columnDefinition = "TEXT")
    private String descriptionEn;

    @Column(name = "description_ar", columnDefinition = "TEXT")
    private String descriptionAr;

    @Column(length = 50)
    private String phone;

    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "publishing_status", nullable = false, length = 20)
    private PublishingStatus publishingStatus = PublishingStatus.DRAFT;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
