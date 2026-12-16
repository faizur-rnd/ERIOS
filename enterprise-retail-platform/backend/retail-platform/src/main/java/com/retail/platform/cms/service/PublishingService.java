package com.retail.platform.cms.service;

import com.retail.platform.cms.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PublishingService {

    private static final Map<PublishingStatus, Map<PublishingStatus, Set<String>>> TRANSITIONS = Map.of(
        PublishingStatus.DRAFT, Map.of(
            PublishingStatus.REVIEW, Set.of("CMS_ADMIN", "CMS_EDITOR", "TENANT_ADMIN"),
            PublishingStatus.PUBLISHED, Set.of("CMS_ADMIN", "CMS_PUBLISHER", "TENANT_ADMIN")
        ),
        PublishingStatus.REVIEW, Map.of(
            PublishingStatus.APPROVED, Set.of("CMS_ADMIN", "CMS_REVIEWER", "TENANT_ADMIN"),
            PublishingStatus.DRAFT, Set.of("CMS_ADMIN", "CMS_REVIEWER", "TENANT_ADMIN")
        ),
        PublishingStatus.APPROVED, Map.of(
            PublishingStatus.SCHEDULED, Set.of("CMS_ADMIN", "CMS_PUBLISHER", "TENANT_ADMIN"),
            PublishingStatus.PUBLISHED, Set.of("CMS_ADMIN", "CMS_PUBLISHER", "TENANT_ADMIN")
        ),
        PublishingStatus.SCHEDULED, Map.of(
            PublishingStatus.PUBLISHED, Set.of("CMS_ADMIN", "CMS_PUBLISHER", "TENANT_ADMIN"),
            PublishingStatus.DRAFT, Set.of("CMS_ADMIN", "CMS_PUBLISHER", "TENANT_ADMIN")
        ),
        PublishingStatus.PUBLISHED, Map.of(
            PublishingStatus.ARCHIVED, Set.of("CMS_ADMIN", "CMS_PUBLISHER", "TENANT_ADMIN"),
            PublishingStatus.DRAFT, Set.of("CMS_ADMIN", "CMS_PUBLISHER", "TENANT_ADMIN")
        ),
        PublishingStatus.ARCHIVED, Map.of(
            PublishingStatus.DRAFT, Set.of("CMS_ADMIN", "CMS_EDITOR", "TENANT_ADMIN")
        )
    );

    private final ContentApprovalRepository approvalRepository;
    private final ContentRevisionRepository revisionRepository;
    private final AuditService auditService;
    private final CmsEventService cmsEventService;

    public void validateTransition(PublishingStatus from, PublishingStatus to, Authentication auth) {
        if (from == to) return;
        Map<PublishingStatus, Set<String>> allowedTargets = TRANSITIONS.get(from);
        if (allowedTargets == null || !allowedTargets.containsKey(to)) {
            throw new IllegalStateException("Invalid publishing transition from " + from + " to " + to);
        }
        Set<String> requiredRoles = allowedTargets.get(to);
        if (auth == null) {
            throw new AccessDeniedException("Authentication required for publishing transition");
        }
        Set<String> userRoles = auth.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .map(r -> r.startsWith("ROLE_") ? r.substring(5) : r)
            .collect(Collectors.toSet());
        boolean authorized = requiredRoles.stream().anyMatch(userRoles::contains);
        if (!authorized) {
            throw new AccessDeniedException("Insufficient role for transition " + from + " -> " + to);
        }
    }

    @Transactional
    public ContentApproval recordTransition(
            String entityType,
            UUID entityId,
            PublishingStatus from,
            PublishingStatus to,
            String comment,
            Authentication auth) {
        ContentApproval approval = new ContentApproval();
        approval.setEntityType(entityType);
        approval.setEntityId(entityId);
        approval.setFromStatus(from.name());
        approval.setToStatus(to.name());
        approval.setReviewerName(auth != null ? auth.getName() : "system");
        approval.setComment(comment);
        ContentApproval saved = approvalRepository.save(approval);
        auditService.log(auth, "TRANSITION_" + to.name(), entityType, entityId,
            Map.of("from", from.name(), "to", to.name(), "comment", comment != null ? comment : ""));
        if (to == PublishingStatus.PUBLISHED || from == PublishingStatus.PUBLISHED) {
            cmsEventService.publishContentUpdate(entityType, entityId, "TRANSITION_" + to.name());
        }
        return saved;
    }

    @Transactional
    public ContentRevision createRevision(
            String entityType,
            UUID entityId,
            Map<String, Object> snapshot,
            String changeNote,
            Authentication auth) {
        int nextVersion = revisionRepository
            .findTopByEntityTypeAndEntityIdOrderByVersionNumberDesc(entityType, entityId)
            .map(r -> r.getVersionNumber() + 1)
            .orElse(1);

        ContentRevision rev = new ContentRevision();
        rev.setEntityType(entityType);
        rev.setEntityId(entityId);
        rev.setVersionNumber(nextVersion);
        rev.setSnapshot(snapshot != null ? snapshot : Map.of());
        rev.setChangeNote(changeNote);
        return revisionRepository.save(rev);
    }

    public List<ContentRevision> getRevisions(String entityType, UUID entityId) {
        return revisionRepository.findByEntityTypeAndEntityIdOrderByVersionNumberDesc(entityType, entityId);
    }

    public List<ContentApproval> getApprovals(String entityType, UUID entityId) {
        return approvalRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId);
    }
}
