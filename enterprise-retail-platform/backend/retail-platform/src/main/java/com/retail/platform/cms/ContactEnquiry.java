package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "contact_enquiries")
@Getter
@Setter
public class ContactEnquiry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reference_number", nullable = false, unique = true, length = 50)
    private String referenceNumber;

    @NotBlank
    @Column(nullable = false)
    private String name;

    private String company;

    @NotBlank
    @Email
    @Column(nullable = false)
    private String email;

    @Column(length = 50)
    private String phone;

    @Column(name = "country_code", length = 2)
    private String countryCode;

    @NotBlank
    @Column(name = "enquiry_type", nullable = false, length = 50)
    private String enquiryType;

    @Column(name = "business_id")
    private UUID businessId;

    @NotBlank
    @Column(nullable = false, length = 300)
    private String subject;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "consent_given", nullable = false)
    private Boolean consentGiven = true;

    @Column(nullable = false, length = 30)
    private String status = "NEW";

    @Column(name = "assigned_to")
    private UUID assignedTo;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
