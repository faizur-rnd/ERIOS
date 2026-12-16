package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "job_applications")
@Getter
@Setter
public class JobApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Column(name = "vacancy_id", nullable = false)
    private UUID vacancyId;

    @NotBlank
    @Column(name = "applicant_name", nullable = false)
    private String applicantName;

    @NotBlank
    @Email
    @Column(name = "applicant_email", nullable = false)
    private String applicantEmail;

    @Column(length = 50)
    private String phone;

    @Column(name = "country_code", length = 2)
    private String countryCode;

    @Column(name = "cover_letter", columnDefinition = "TEXT")
    private String coverLetter;

    @Column(name = "cv_file_url", length = 500)
    private String cvFileUrl;

    @Column(name = "cv_file_name")
    private String cvFileName;

    @Column(nullable = false, length = 30)
    private String status = "RECEIVED";

    @Column(name = "assigned_to")
    private UUID assignedTo;

    @Column(name = "consent_given", nullable = false)
    private Boolean consentGiven = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
