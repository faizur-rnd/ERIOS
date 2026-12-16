package com.retail.platform.knowledge;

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

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
@Tag(name = "Knowledge Hub", description = "Knowledge documents, publishing and search")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @GetMapping("/documents")
    @Operation(summary = "List knowledge documents")
    @PreAuthorize("@authz.hasPermission('knowledge:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<KnowledgeService.DocumentDto>>> list(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(knowledgeService.list(pageable))));
    }

    @GetMapping("/documents/{documentId}")
    @Operation(summary = "Get knowledge document")
    @PreAuthorize("@authz.hasPermission('knowledge:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<KnowledgeService.DocumentDto>> get(@PathVariable UUID documentId) {
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.get(documentId)));
    }

    @PostMapping("/documents")
    @Operation(summary = "Create knowledge document")
    @PreAuthorize("@authz.hasPermission('knowledge:create', 'TENANT', null)")
    public ResponseEntity<ApiResponse<KnowledgeService.DocumentDto>> create(
            @Valid @RequestBody KnowledgeService.DocumentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.create(request)));
    }

    @PutMapping("/documents/{documentId}")
    @Operation(summary = "Update knowledge document")
    @PreAuthorize("@authz.hasPermission('knowledge:edit', 'TENANT', null)")
    public ResponseEntity<ApiResponse<KnowledgeService.DocumentDto>> update(
            @PathVariable UUID documentId,
            @Valid @RequestBody KnowledgeService.DocumentRequest request) {
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.update(documentId, request)));
    }

    @PostMapping("/documents/{documentId}/publish")
    @Operation(summary = "Publish knowledge document")
    @PreAuthorize("@authz.hasPermission('knowledge:publish', 'TENANT', null)")
    public ResponseEntity<ApiResponse<KnowledgeService.DocumentDto>> publish(@PathVariable UUID documentId) {
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.publish(documentId)));
    }

    @DeleteMapping("/documents/{documentId}")
    @Operation(summary = "Delete knowledge document")
    @PreAuthorize("@authz.hasPermission('knowledge:admin', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID documentId) {
        knowledgeService.delete(documentId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/search")
    @Operation(summary = "Search published knowledge documents")
    @PreAuthorize("@authz.hasPermission('knowledge:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<List<KnowledgeService.DocumentDto>>> search(
            @RequestParam(name = "q", required = false) String query) {
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.search(query)));
    }

    @GetMapping("/summary")
    @Operation(summary = "Knowledge summary")
    @PreAuthorize("@authz.hasPermission('knowledge:view', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> summary() {
        return ResponseEntity.ok(ApiResponse.success(knowledgeService.summary()));
    }
}
