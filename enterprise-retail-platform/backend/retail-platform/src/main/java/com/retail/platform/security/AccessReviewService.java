package com.retail.platform.security;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import com.retail.platform.identity.Role;
import com.retail.platform.identity.RoleRepository;
import com.retail.platform.identity.User;
import com.retail.platform.identity.UserRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccessReviewService {

    private final AccessReviewRepository reviewRepository;
    private final AccessReviewReviewerRepository reviewerRepository;
    private final AccessReviewDecisionRepository decisionRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TenantRepository tenantRepository;

    public Page<AccessReviewDto> listReviews(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return reviewRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toDto);
    }

    public AccessReviewDto getReview(UUID reviewId) {
        UUID tenantId = requireTenantId();
        AccessReview review = reviewRepository.findByIdAndTenantId(reviewId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Access review not found: " + reviewId));
        return toDtoWithDecisions(review);
    }

    @Transactional
    public AccessReviewDto createReview(CreateReviewRequest request) {
        UUID tenantId = requireTenantId();
        Tenant tenant = requireTenant(tenantId);

        AccessReview review = new AccessReview();
        review.setTenant(tenant);
        review.setName(request.getName());
        review.setDescription(request.getDescription());
        review.setScopeType(request.getScopeType());
        review.setScopeId(request.getScopeId());
        review.setStatus(AccessReview.ReviewStatus.DRAFT);
        review.setDueDate(request.getDueDate());
        review.setCreatedBy(TenantContext.getCurrentUserIdAsUuid());

        review = reviewRepository.save(review);

        // Add reviewers
        if (request.getReviewerIds() != null && !request.getReviewerIds().isEmpty()) {
            for (UUID reviewerId : request.getReviewerIds()) {
                User reviewer = userRepository.findById(reviewerId)
                    .orElseThrow(() -> new EntityNotFoundException("Reviewer not found: " + reviewerId));
                AccessReviewReviewer rev = new AccessReviewReviewer();
                rev.setReview(review);
                rev.setUser(reviewer);
                reviewerRepository.save(rev);
            }
        }

        // Initialize decisions for all role assignments in scope
        initializeDecisions(review, request.getScopeType(), request.getScopeId());

        log.info("Created access review {} for tenant {}", review.getName(), tenantId);
        return toDtoWithDecisions(review);
    }

    @Transactional
    public AccessReviewDto activateReview(UUID reviewId) {
        UUID tenantId = requireTenantId();
        AccessReview review = reviewRepository.findByIdAndTenantId(reviewId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Access review not found: " + reviewId));

        if (review.getStatus() != AccessReview.ReviewStatus.DRAFT) {
            throw new IllegalStateException("Can only activate DRAFT reviews");
        }

        review.setStatus(AccessReview.ReviewStatus.ACTIVE);
        review = reviewRepository.save(review);
        log.info("Activated access review {} for tenant {}", review.getName(), tenantId);
        return toDtoWithDecisions(review);
    }

    @Transactional
    public AccessReviewDto submitDecision(UUID decisionId, SubmitDecisionRequest request) {
        UUID tenantId = requireTenantId();
        AccessReviewDecision decision = decisionRepository.findById(decisionId)
            .orElseThrow(() -> new EntityNotFoundException("Decision not found: " + decisionId));

        // Verify the decision belongs to this tenant
        if (!decision.getReview().getTenant().getId().equals(tenantId)) {
            throw new EntityNotFoundException("Decision not found: " + decisionId);
        }

        // Verify the current user is a reviewer for this review
        UUID currentUserId = TenantContext.getCurrentUserIdAsUuid();
        boolean isReviewer = reviewerRepository.findByReviewId(decision.getReview().getId()).stream()
            .anyMatch(r -> r.getUser().getId().equals(currentUserId));

        if (!isReviewer) {
            throw new SecurityException("User is not a reviewer for this access review");
        }

        if (decision.getDecision() != AccessReviewDecision.Decision.PENDING) {
            throw new IllegalStateException("Decision already submitted");
        }

        decision.setDecision(request.getDecision());
        decision.setComment(request.getComment());
        decision.setDecidedAt(Instant.now());
        decision.setDecidedBy(currentUserId);

        decision = decisionRepository.save(decision);

        // Check if all decisions are complete
        checkReviewCompletion(decision.getReview());

        log.info("Submitted decision {} for review {} by user {}", request.getDecision(), decision.getReview().getName(), currentUserId);
        return toDtoWithDecisions(decision.getReview());
    }

    @Transactional
    public AccessReviewDto cancelReview(UUID reviewId) {
        UUID tenantId = requireTenantId();
        AccessReview review = reviewRepository.findByIdAndTenantId(reviewId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Access review not found: " + reviewId));

        if (review.getStatus() == AccessReview.ReviewStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel completed review");
        }

        review.setStatus(AccessReview.ReviewStatus.CANCELLED);
        review = reviewRepository.save(review);
        log.info("Cancelled access review {} for tenant {}", review.getName(), tenantId);
        return toDto(review);
    }

    public Map<String, Object> getSummary() {
        UUID tenantId = requireTenantId();
        long draftCount = reviewRepository.countByTenantIdAndStatus(tenantId, AccessReview.ReviewStatus.DRAFT);
        long activeCount = reviewRepository.countByTenantIdAndStatus(tenantId, AccessReview.ReviewStatus.ACTIVE);
        long completedCount = reviewRepository.countByTenantIdAndStatus(tenantId, AccessReview.ReviewStatus.COMPLETED);
        long overdueCount = reviewRepository.findByTenantIdAndDueDateBefore(tenantId, Instant.now()).stream()
            .filter(r -> r.getStatus() != AccessReview.ReviewStatus.COMPLETED)
            .count();

        return Map.of(
            "draftReviews", draftCount,
            "activeReviews", activeCount,
            "completedReviews", completedCount,
            "overdueReviews", overdueCount
        );
    }

    private void initializeDecisions(AccessReview review, String scopeType, UUID scopeId) {
        // Get all role assignments matching the scope
        List<Role> roles = roleRepository.findByTenantId(review.getTenant().getId());

        for (Role role : roles) {
            // Get users with this role in the specified scope
            // This would typically join with user_role_assignments table
            // For now, we'll create a placeholder decision for each role
            AccessReviewDecision decision = new AccessReviewDecision();
            decision.setReview(review);
            decision.setRole(role);
            decision.setScopeType(scopeType);
            decision.setScopeId(scopeId);
            decision.setDecision(AccessReviewDecision.Decision.PENDING);
            // User will be set when reviewer makes decision
            decisionRepository.save(decision);
        }
    }

    private void checkReviewCompletion(AccessReview review) {
        List<AccessReviewDecision> decisions = decisionRepository.findByReviewId(review.getId());
        boolean allDecided = decisions.stream()
            .allMatch(d -> d.getDecision() != AccessReviewDecision.Decision.PENDING);

        if (allDecided && !decisions.isEmpty()) {
            review.setStatus(AccessReview.ReviewStatus.COMPLETED);
            review.setCompletedAt(Instant.now());
            reviewRepository.save(review);
            log.info("Access review {} completed automatically", review.getName());
        }
    }

    private AccessReviewDto toDto(AccessReview review) {
        AccessReviewDto dto = new AccessReviewDto();
        dto.setId(review.getId());
        dto.setName(review.getName());
        dto.setDescription(review.getDescription());
        dto.setScopeType(review.getScopeType());
        dto.setScopeId(review.getScopeId());
        dto.setStatus(review.getStatus().name());
        dto.setDueDate(review.getDueDate());
        dto.setCreatedAt(review.getCreatedAt());
        dto.setCompletedAt(review.getCompletedAt());

        // Add reviewer IDs
        List<AccessReviewReviewer> reviewers = reviewerRepository.findByReviewId(review.getId());
        dto.setReviewerIds(reviewers.stream()
            .map(r -> r.getUser().getId())
            .collect(Collectors.toList()));

        return dto;
    }

    private AccessReviewDto toDtoWithDecisions(AccessReview review) {
        AccessReviewDto dto = toDto(review);
        List<AccessReviewDecision> decisions = decisionRepository.findByReviewId(review.getId());
        dto.setDecisions(decisions.stream().map(this::toDecisionDto).collect(Collectors.toList()));
        return dto;
    }

    private AccessReviewDecisionDto toDecisionDto(AccessReviewDecision decision) {
        AccessReviewDecisionDto dto = new AccessReviewDecisionDto();
        dto.setId(decision.getId());
        dto.setReviewId(decision.getReview().getId());
        dto.setUserId(decision.getUser() != null ? decision.getUser().getId() : null);
        dto.setUserName(decision.getUser() != null ?
            decision.getUser().getFirstName() + " " + decision.getUser().getLastName() : "Unassigned");
        dto.setRoleId(decision.getRole().getId());
        dto.setRoleName(decision.getRole().getName());
        dto.setDecision(decision.getDecision().name());
        dto.setComment(decision.getComment());
        dto.setDecidedAt(decision.getDecidedAt());
        return dto;
    }

    private Tenant requireTenant(UUID tenantId) {
        return tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    // DTOs
    @lombok.Data
    public static class AccessReviewDto {
        private UUID id;
        private String name;
        private String description;
        private String scopeType;
        private UUID scopeId;
        private String status;
        private Instant dueDate;
        private Instant createdAt;
        private Instant completedAt;
        private List<UUID> reviewerIds;
        private List<AccessReviewDecisionDto> decisions;
    }

    @lombok.Data
    public static class AccessReviewDecisionDto {
        private UUID id;
        private UUID reviewId;
        private UUID userId;
        private String userName;
        private UUID roleId;
        private String roleName;
        private String decision;
        private String comment;
        private Instant decidedAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class CreateReviewRequest {
        @jakarta.validation.constraints.NotBlank
        private String name;
        private String description;
        @jakarta.validation.constraints.NotBlank
        private String scopeType;
        private UUID scopeId;
        private List<UUID> reviewerIds;
        @jakarta.validation.constraints.NotNull
        private Instant dueDate;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class SubmitDecisionRequest {
        @jakarta.validation.constraints.NotNull
        private AccessReviewDecision.Decision decision;
        private String comment;
    }
}