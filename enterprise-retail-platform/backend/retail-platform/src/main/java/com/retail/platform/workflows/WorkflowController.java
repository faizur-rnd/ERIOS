package com.retail.platform.workflows;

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
@RequestMapping("/api/workflows")
@RequiredArgsConstructor
@Tag(name = "Workflows", description = "Configurable workflow definitions, instances and approvals")
public class WorkflowController {

    private final WorkflowService workflowService;

    @GetMapping("/definitions")
    @Operation(summary = "List workflow definitions")
    @PreAuthorize("@authz.hasPermission('workflows:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<WorkflowService.DefinitionDto>>> listDefinitions(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(workflowService.listDefinitions(pageable))));
    }

    @PostMapping("/definitions")
    @Operation(summary = "Create workflow definition")
    @PreAuthorize("@authz.hasPermission('workflows:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<WorkflowService.DefinitionDto>> createDefinition(
            @Valid @RequestBody WorkflowService.DefinitionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(workflowService.createDefinition(request)));
    }

    @GetMapping("/instances")
    @Operation(summary = "List workflow instances")
    @PreAuthorize("@authz.hasPermission('workflows:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<WorkflowService.InstanceDto>>> listInstances(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(workflowService.listInstances(pageable))));
    }

    @PostMapping("/instances")
    @Operation(summary = "Start workflow instance")
    @PreAuthorize("@authz.hasPermission('workflows:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<WorkflowService.InstanceDto>> startInstance(
            @RequestBody WorkflowService.InstanceRequest request) {
        return ResponseEntity.ok(ApiResponse.success(workflowService.startInstance(request)));
    }

    @PostMapping("/instances/{instanceId}/transition")
    @Operation(summary = "Transition workflow instance")
    @PreAuthorize("@authz.hasPermission('workflows:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<WorkflowService.InstanceDto>> transition(
            @PathVariable UUID instanceId,
            @RequestBody TransitionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
            workflowService.transition(instanceId, request.getStatus())));
    }

    @GetMapping("/summary")
    @Operation(summary = "Workflow summary")
    @PreAuthorize("@authz.hasPermission('workflows:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> summary() {
        return ResponseEntity.ok(ApiResponse.success(workflowService.summary()));
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class TransitionRequest {
        @jakarta.validation.constraints.NotNull
        private WorkflowInstance.InstanceStatus status;
    }
}
