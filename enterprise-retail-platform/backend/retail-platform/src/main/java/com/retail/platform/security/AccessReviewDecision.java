package com.retail.platform.security;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.identity.Role;
import com.retail.platform.identity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "access_review_decisions", indexes = {
    @Index(name = "idx_access_review_decisions_review", columnList = "review_id"),
    @Index(name = "idx_access_review_decisions_user", columnList = "user_id"),
    @Index(name = "idx_access_review_decisions_role", columnList = "role_id"),
    @Index(name = "idx_access_review_decisions_decision", columnList = "decision")
})
@Getter
@Setter
public class AccessReviewDecision extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "review_id", nullable = false)
    private AccessReview review;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "scope_type", nullable = false, length = 30)
    private String scopeType;

    @Column(name = "scope_id")
    private UUID scopeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 20)
    private Decision decision = Decision.PENDING;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decided_by")
    private UUID decidedBy;

    public enum Decision {
        PENDING, APPROVE, REVOKE
    }
}