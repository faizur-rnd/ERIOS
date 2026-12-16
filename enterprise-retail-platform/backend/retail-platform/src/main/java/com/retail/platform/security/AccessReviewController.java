package com.retail.platform.security;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/access-reviews")
@RequiredArgsConstructor
@Tag(name = "Access Reviews", description = "Periodic access validation and certification workflows")
public class AccessReviewController {

    private final AccessReviewService accessReviewService;

    @GetMapping
    @Operation(summary = "List access reviews")
    @PreAuthorize("@authz.hasPermission('access-review:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<AccessReviewService.AccessReviewDto>>> listReviews(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(accessReviewService.listReviews(pageable))));
    }

    @GetMapping("/{reviewId}")
    @Operation(summary = "Get access review details")
    @PreAuthorize("@authz.hasPermission('access-review:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<AccessReviewService.AccessReviewDto>> getReview(
            @PathVariable UUID reviewId) {
        return ResponseEntity.ok(ApiResponse.success(accessReviewService.getReview(reviewId)));
    }

    @PostMapping
    @Operation(summary = "Create access review")
    @PreAuthorize("@authz.hasPermission('access-review:create', 'TENANT', null)")
    public ResponseEntity<ApiResponse<AccessReviewService.AccessReviewDto>> createReview(
            @Valid @RequestBody AccessReviewService.CreateReviewRequest request) {
        return ResponseEntity.ok(ApiResponse.success(accessReviewService.createReview(request)));
    }

    @PostMapping("/{reviewId}/activate")
    @Operation(summary = "Activate access review")
    @PreAuthorize("@authz.hasPermission('access-review:manage', 'TENANT', null)")
    public ResponseEntity<ApiResponse<AccessReviewService.AccessReviewDto>> activateReview(
            @PathVariable UUID reviewId) {
        return ResponseEntity.ok(ApiResponse.success(accessReviewService.activateReview(reviewId)));
    }

    @PostMapping("/decisions/{decisionId}")
    @Operation(summary = "Submit review decision")
    @PreAuthorize("@authz.hasPermission('access-review:decide', 'TENANT', null)")
    public ResponseEntity<ApiResponse<AccessReviewService.AccessReviewDto>> submitDecision(
            @PathVariable UUID decisionId,
            @Valid @RequestBody AccessReviewService.SubmitDecisionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(accessReviewService.submitDecision(decisionId, request)));
    }

    @PostMapping("/{reviewId}/cancel")
    @Operation(summary = "Cancel access review")
    @PreAuthorize("@authz.hasPermission('access-review:manage', 'TENANT', null)")
    public ResponseEntity<ApiResponse<AccessReviewService.AccessReviewDto>> cancelReview(
            @PathVariable UUID reviewId) {
        return ResponseEntity.ok(ApiResponse.success(accessReviewService.cancelReview(reviewId)));
    }

    @GetMapping("/summary")
    @Operation(summary = "Access review summary")
    @PreAuthorize("@authz.hasPermission('access-review:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> summary() {
        return ResponseEntity.ok(ApiResponse.success(accessReviewService.getSummary()));
    }
}