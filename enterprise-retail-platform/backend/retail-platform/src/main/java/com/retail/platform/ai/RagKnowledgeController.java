package com.retail.platform.ai;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.knowledge.KnowledgeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai/knowledge")
@RequiredArgsConstructor
@Tag(name = "RAG Knowledge", description = "Knowledge base search and intake backed by published knowledge documents")
public class RagKnowledgeController {

    private final KnowledgeService knowledgeService;

    @GetMapping
    @Operation(summary = "Search the knowledge base")
    @PreAuthorize("@authz.hasPermission('knowledge:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false, defaultValue = "10") int limit) {
        if (query == null || query.isBlank()) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error("Query parameter is required", "Query is required"));
        }
        List<KnowledgeService.DocumentDto> findings = knowledgeService.search(query).stream()
            .limit(Math.max(1, limit)).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("query", query);
        result.put("limit", limit);
        result.put("totalResults", findings.size());
        result.put("findings", findings);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/list")
    @Operation(summary = "List knowledge base documents")
    @PreAuthorize("@authz.hasPermission('knowledge:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listDocuments(
            @RequestParam(required = false) String category,
            @RequestParam(required = false, defaultValue = "10") int limit) {
        var page = knowledgeService.list(Pageable.ofSize(Math.max(1, limit)));
        List<KnowledgeService.DocumentDto> documents = page.getContent().stream()
            .filter(d -> category == null || category.isBlank() || category.equalsIgnoreCase(d.getCategory()))
            .toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("category", category);
        result.put("limit", limit);
        result.put("totalDocuments", documents.size());
        result.put("documents", documents);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @PostMapping("/upload")
    @Operation(summary = "Intake a document into the knowledge base")
    @PreAuthorize("@authz.hasPermission('knowledge:create', 'TENANT', null)")
    public ResponseEntity<ApiResponse<KnowledgeService.DocumentDto>> uploadDocument(
            @RequestBody Map<String, Object> request) {
        String title = firstNonBlank(request.get("title"), request.get("filename"));
        if (title == null) {
            return ResponseEntity.badRequest()
                .body(ApiResponse.error("Title or filename is required", "Title is required"));
        }
        KnowledgeService.DocumentRequest document = new KnowledgeService.DocumentRequest();
        document.setTitle(title);
        document.setContent(request.get("content") != null ? request.get("content").toString() : null);
        document.setSourceType(request.get("contentType") != null ? "UPLOAD" : "MANUAL");
        document.setSourceUri(request.get("sourceUri") != null ? request.get("sourceUri").toString() : null);
        if (request.get("category") != null) {
            document.setCategory(request.get("category").toString());
        }
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.create(document)));
    }

    @GetMapping("/health")
    @Operation(summary = "Knowledge base health check")
    @PreAuthorize("@authz.hasPermission('knowledge:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> healthCheck() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "operational");
        health.put("source", "knowledge_documents");
        return ResponseEntity.ok(ApiResponse.success(health));
    }

    private String firstNonBlank(Object... values) {
        for (Object value : values) {
            if (value != null && !value.toString().isBlank()) {
                return value.toString();
            }
        }
        return null;
    }
}
