package com.retail.platform.ai;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai/assistant")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "AI Assistant", description = "Governed, knowledge-grounded AI assistant with citations")
public class AiAssistantController {

    private final AiService aiService;

    @GetMapping
    @Operation(summary = "Get AI Assistant status")
    @PreAuthorize("@authz.hasPermission('ai:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAssistantStatus() {
        return ResponseEntity.ok(ApiResponse.success(aiService.status()));
    }

    @PostMapping("/query")
    @Operation(summary = "Submit AI Assistant query", description = "Answers grounded on published knowledge documents with citations")
    @PreAuthorize("@authz.hasPermission('ai_assistant:use', 'TENANT', null)")
    public ResponseEntity<ApiResponse<AiService.QueryResult>> submitQuery(
            @RequestBody AiService.QueryRequest request) {
        return ResponseEntity.ok(ApiResponse.success(aiService.query(request)));
    }

    @GetMapping("/conversations")
    @Operation(summary = "List conversations")
    @PreAuthorize("@authz.hasPermission('ai:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<AiService.ConversationDto>>> listConversations(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(aiService.listConversations(pageable))));
    }

    @GetMapping("/conversations/{conversationId}/messages")
    @Operation(summary = "List conversation messages")
    @PreAuthorize("@authz.hasPermission('ai:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<List<AiService.MessageDto>>> messages(@PathVariable UUID conversationId) {
        return ResponseEntity.ok(ApiResponse.success(aiService.messages(conversationId)));
    }

    @PostMapping("/configure")
    @Operation(summary = "Configure AI Assistant settings")
    @PreAuthorize("@authz.hasPermission('ai_assistant:configure', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> configureAssistant(
            @RequestBody Map<String, Object> request) {
        Map<String, Object> config = new java.util.LinkedHashMap<>();
        config.put("model", request.getOrDefault("model", "grounded-retrieval"));
        config.put("groundingRequired", true);
        config.put("citationsRequired", true);
        return ResponseEntity.ok(ApiResponse.success(config));
    }

    @GetMapping("/health")
    @Operation(summary = "AI Assistant health check")
    @PreAuthorize("@authz.hasPermission('ai:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> healthCheck() {
        Map<String, Object> health = new java.util.LinkedHashMap<>();
        health.put("status", "operational");
        health.put("grounding", "knowledge_documents");
        return ResponseEntity.ok(ApiResponse.success(health));
    }
}
