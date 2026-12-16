package com.retail.platform.procurement;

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

import java.util.UUID;

@RestController
@RequestMapping("/api/procurement")
@RequiredArgsConstructor
@Tag(name = "Procurement", description = "Purchase orders and procurement intelligence")
public class ProcurementController {

    private final ProcurementService procurementService;

    @GetMapping("/orders")
    @Operation(summary = "List purchase orders")
    @PreAuthorize("@authz.hasPermission('procurement:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<ProcurementService.OrderDto>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(procurementService.list(status, priority, search, pageable))));
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary = "Get purchase order")
    @PreAuthorize("@authz.hasPermission('procurement:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ProcurementService.OrderDto>> get(@PathVariable UUID orderId) {
        return ResponseEntity.ok(ApiResponse.success(procurementService.get(orderId)));
    }

    @PostMapping("/orders")
    @Operation(summary = "Create purchase order")
    @PreAuthorize("@authz.hasPermission('procurement:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ProcurementService.OrderDto>> create(
            @Valid @RequestBody ProcurementService.OrderRequest request) {
        return ResponseEntity.ok(ApiResponse.success(procurementService.create(request)));
    }

    @PatchMapping("/orders/{orderId}/status")
    @Operation(summary = "Update purchase order status", description = "Delivering an order receives its lines into inventory")
    @PreAuthorize("@authz.hasPermission('procurement:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ProcurementService.OrderDto>> updateStatus(
            @PathVariable UUID orderId,
            @RequestBody StatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
            procurementService.updateStatus(orderId, request.getStatus())));
    }

    @DeleteMapping("/orders/{orderId}")
    @Operation(summary = "Cancel purchase order")
    @PreAuthorize("@authz.hasPermission('procurement:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> cancel(@PathVariable UUID orderId) {
        procurementService.delete(orderId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/summary")
    @Operation(summary = "Procurement summary KPIs")
    @PreAuthorize("@authz.hasPermission('procurement:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<ProcurementService.ProcurementSummary>> summary() {
        return ResponseEntity.ok(ApiResponse.success(procurementService.summary()));
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class StatusRequest {
        @jakarta.validation.constraints.NotNull
        private PurchaseOrder.PurchaseOrderStatus status;
    }
}
