package com.retail.platform.cms;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "content_approvals")
@Getter
@Setter
public class ContentApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotBlank
    @Column(name = "entity_type", nullable = false, length = 60)
    private String entityType;

    @NotNull
    @Column(name = "entity_id", nullable = false)
    private UUID entityId;

    @NotBlank
    @Column(name = "from_status", nullable = false, length = 20)
    private String fromStatus;

    @NotBlank
    @Column(name = "to_status", nullable = false, length = 20)
    private String toStatus;

    @Column(name = "reviewer_id")
    private UUID reviewerId;

    @Column(name = "reviewer_name")
    private String reviewerName;

    @Column(columnDefinition = "TEXT")
    private String comment;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
