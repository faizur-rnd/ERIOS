package com.retail.platform.notifications;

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
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final TenantRepository tenantRepository;

    public Page<NotificationDto> list(String scope, Pageable pageable) {
        UUID tenantId = requireTenantId();
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        Page<Notification> page = "tenant".equalsIgnoreCase(scope) || userId == null
            ? notificationRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable)
            : notificationRepository.findByTenantIdAndUserIdOrderByCreatedAtDesc(tenantId, userId, pageable);
        return page.map(this::toDto);
    }

    public long unreadCount() {
        UUID tenantId = requireTenantId();
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        if (userId == null) {
            return 0;
        }
        return notificationRepository.countByTenantIdAndUserIdAndStatus(
            tenantId, userId, Notification.NotificationStatus.UNREAD);
    }

    @Transactional
    public NotificationDto create(CreateRequest request) {
        UUID tenantId = requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        Notification notification = new Notification();
        notification.setTenant(tenant);
        notification.setUserId(request.getUserId() != null ? request.getUserId() : TenantContext.getCurrentUserIdAsUuid());
        notification.setStoreId(request.getStoreId());
        notification.setType(request.getType() != null ? request.getType() : "SYSTEM");
        notification.setChannel(request.getChannel() != null ? request.getChannel() : Notification.Channel.IN_APP);
        notification.setSeverity(request.getSeverity() != null ? request.getSeverity() : Notification.Severity.INFO);
        notification.setTitle(request.getTitle());
        notification.setMessage(request.getMessage());
        notification.setResourceType(request.getResourceType());
        notification.setResourceId(request.getResourceId());
        notification = notificationRepository.save(notification);
        log.info("Created notification '{}' for tenant {}", notification.getTitle(), tenantId);
        return toDto(notification);
    }

    @Transactional
    public NotificationDto markRead(UUID id) {
        UUID tenantId = requireTenantId();
        Notification notification = notificationRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Notification not found: " + id));
        notification.setStatus(Notification.NotificationStatus.READ);
        notification.setReadAt(Instant.now());
        return toDto(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllRead() {
        UUID tenantId = requireTenantId();
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        if (userId == null) {
            return 0;
        }
        Page<Notification> unread = notificationRepository.findByTenantIdAndUserIdOrderByCreatedAtDesc(
            tenantId, userId, Pageable.ofSize(500));
        int updated = 0;
        for (Notification notification : unread.getContent()) {
            if (notification.getStatus() == Notification.NotificationStatus.UNREAD) {
                notification.setStatus(Notification.NotificationStatus.READ);
                notification.setReadAt(Instant.now());
                notificationRepository.save(notification);
                updated++;
            }
        }
        return updated;
    }

    private NotificationDto toDto(Notification n) {
        NotificationDto dto = new NotificationDto();
        dto.setId(n.getId());
        dto.setType(n.getType());
        dto.setChannel(n.getChannel() != null ? n.getChannel().name() : null);
        dto.setSeverity(n.getSeverity() != null ? n.getSeverity().name() : null);
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setResourceType(n.getResourceType());
        dto.setResourceId(n.getResourceId());
        dto.setStatus(n.getStatus() != null ? n.getStatus().name() : null);
        dto.setReadAt(n.getReadAt());
        dto.setCreatedAt(n.getCreatedAt());
        return dto;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class NotificationDto {
        private UUID id;
        private String type;
        private String channel;
        private String severity;
        private String title;
        private String message;
        private String resourceType;
        private UUID resourceId;
        private String status;
        private Instant readAt;
        private Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class CreateRequest {
        private UUID userId;
        private UUID storeId;
        private String type;
        private Notification.Channel channel;
        private Notification.Severity severity;
        @jakarta.validation.constraints.NotBlank
        private String title;
        private String message;
        private String resourceType;
        private UUID resourceId;
    }
}
