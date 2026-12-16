package com.retail.platform.sales;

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
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Customer order management and commerce operations")
public class OrderController {

    private final OrderService orderService;

    @GetMapping
    @Operation(summary = "List customer orders")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<OrderService.OrderDto>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(orderService.list(status, search, pageable))));
    }

    @GetMapping("/{orderId}")
    @Operation(summary = "Get customer order")
    @PreAuthorize("@authz.hasPermission('analytics:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<OrderService.OrderDto>> get(@PathVariable UUID orderId) {
        return ResponseEntity.ok(ApiResponse.success(orderService.get(orderId)));
    }

    @PostMapping
    @Operation(summary = "Create customer order")
    @PreAuthorize("@authz.hasPermission('inventory:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<OrderService.OrderDto>> create(
            @Valid @RequestBody OrderService.OrderRequest request) {
        return ResponseEntity.ok(ApiResponse.success(orderService.create(request)));
    }

    @PatchMapping("/{orderId}/status")
    @Operation(summary = "Update order status", description = "Fulfilling an order deducts stock through the inventory service")
    @PreAuthorize("@authz.hasPermission('inventory:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<OrderService.OrderDto>> updateStatus(
            @PathVariable UUID orderId,
            @RequestBody StatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(orderService.updateStatus(orderId, request.getStatus())));
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class StatusRequest {
        @jakarta.validation.constraints.NotNull
        private CustomerOrder.OrderStatus status;
    }
}
