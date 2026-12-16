package com.retail.platform.agents;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/agents")
@RequiredArgsConstructor
@Tag(name = "AI Agents", description = "AI agent registry, execution triggers and run history")
public class AgentController {

    private final AgentService agentService;

    @GetMapping
    @Operation(summary = "List AI agents")
    @PreAuthorize("@authz.hasPermission('agents:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<AgentService.AgentDto>>> listAgents(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(agentService.list(pageable))));
    }

    @PostMapping
    @Operation(summary = "Register an AI agent")
    @PreAuthorize("@authz.hasPermission('agents:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<AgentService.AgentDto>> createAgent(@RequestBody CreateAgentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(agentService.create(
            request.getName(), request.getAgentType(), request.getDescription(), request.getStoreId())));
    }

    @PostMapping("/trigger")
    @Operation(summary = "Trigger AI agent")
    @PreAuthorize("@authz.hasPermission('agents:trigger', 'TENANT', null)")
    public ResponseEntity<ApiResponse<AgentService.TriggerResult>> triggerAgent(
            @RequestBody TriggerAgentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(agentService.trigger(
            request.getAgentId(), request.getAgentType(), request.getStoreId(), request.getPayload())));
    }

    @GetMapping("/{agentId}/status")
    @Operation(summary = "Get agent status and recent runs")
    @PreAuthorize("@authz.hasPermission('agents:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAgentStatus(@PathVariable UUID agentId) {
        return ResponseEntity.ok(ApiResponse.success(agentService.status(agentId)));
    }

    @GetMapping("/runs")
    @Operation(summary = "List agent runs")
    @PreAuthorize("@authz.hasPermission('agents:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<AgentService.RunDto>>> listRuns(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(agentService.listRuns(pageable))));
    }

    @GetMapping("/health")
    @Operation(summary = "Agents health check")
    @PreAuthorize("@authz.hasPermission('agents:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> healthCheck() {
        return ResponseEntity.ok(ApiResponse.success(agentService.health()));
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class CreateAgentRequest {
        @jakarta.validation.constraints.NotBlank
        private String name;
        @jakarta.validation.constraints.NotBlank
        private String agentType;
        private String description;
        private UUID storeId;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class TriggerAgentRequest {
        private UUID agentId;
        private String agentType;
        private UUID storeId;
        private Map<String, Object> payload;
    }
}
