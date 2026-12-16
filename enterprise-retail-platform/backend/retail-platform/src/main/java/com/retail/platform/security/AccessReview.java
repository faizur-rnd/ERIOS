package com.retail.platform.security;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "access_reviews", indexes = {
    @Index(name = "idx_access_reviews_tenant", columnList = "tenant_id"),
    @Index(name = "idx_access_reviews_status", columnList = "status"),
    @Index(name = "idx_access_reviews_due_date", columnList = "due_date"),
    @Index(name = "idx_access_reviews_scope", columnList = "scope_type, scope_id")
})
@Getter
@Setter
public class AccessReview extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Size(max = 30)
    @Column(name = "scope_type", nullable = false, length = 30)
    private String scopeType;

    @Column(name = "scope_id")
    private UUID scopeId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReviewStatus status = ReviewStatus.DRAFT;

    @NotNull
    @Column(name = "due_date", nullable = false)
    private Instant dueDate;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "completed_at")
    private Instant completedAt;

    public enum ReviewStatus {
        DRAFT, ACTIVE, COMPLETED, CANCELLED
    }
}