package com.retail.platform.security;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.identity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "access_review_reviewers", indexes = {
    @Index(name = "idx_access_review_reviewers_review", columnList = "review_id"),
    @Index(name = "idx_access_review_reviewers_user", columnList = "user_id")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_access_review_reviewers_review_user", columnNames = {"review_id", "user_id"})
})
@Getter
@Setter
public class AccessReviewReviewer extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "review_id", nullable = false)
    private AccessReview review;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt = Instant.now();
}