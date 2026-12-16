package com.retail.platform.notifications;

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
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "In-app notifications and alerts")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "List notifications")
    public ResponseEntity<ApiResponse<PageResponse<NotificationService.NotificationDto>>> list(
            @RequestParam(required = false) String scope,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(notificationService.list(scope, pageable))));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Unread notification count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> unreadCount() {
        return ResponseEntity.ok(ApiResponse.success(Map.of("unread", notificationService.unreadCount())));
    }

    @PostMapping
    @Operation(summary = "Create notification")
    @PreAuthorize("@authz.hasPermission('admin:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<NotificationService.NotificationDto>> create(
            @Valid @RequestBody NotificationService.CreateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.create(request)));
    }

    @PostMapping("/{notificationId}/read")
    @Operation(summary = "Mark notification read")
    public ResponseEntity<ApiResponse<NotificationService.NotificationDto>> markRead(@PathVariable UUID notificationId) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.markRead(notificationId)));
    }

    @PostMapping("/read-all")
    @Operation(summary = "Mark all notifications read")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllRead() {
        return ResponseEntity.ok(ApiResponse.success(Map.of("updated", notificationService.markAllRead())));
    }
}
