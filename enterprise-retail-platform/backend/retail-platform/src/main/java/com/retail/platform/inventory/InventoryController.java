package com.retail.platform.inventory;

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
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory", description = "Inventory stock levels, movements and reorder intelligence")
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    @Operation(summary = "List stock items")
    @PreAuthorize("@authz.hasPermission('inventory:read', 'TENANT', null) and (#storeId == null or @authz.canAccessStore(#storeId))")
    public ResponseEntity<ApiResponse<PageResponse<InventoryService.StockDto>>> list(
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(inventoryService.listStock(storeId, status, search, pageable))));
    }

    @GetMapping("/summary")
    @Operation(summary = "Inventory summary KPIs")
    @PreAuthorize("@authz.hasPermission('inventory:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<InventoryService.InventorySummary>> summary() {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.summary()));
    }

    @GetMapping("/low-stock")
    @Operation(summary = "List low-stock items")
    @PreAuthorize("@authz.hasPermission('inventory:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<List<InventoryService.StockDto>>> lowStock() {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.lowStock()));
    }

    @GetMapping("/stock-level")
    @Operation(summary = "Get stock level for a product in a store")
    @PreAuthorize("@authz.canAccessStore(#storeId) and @authz.hasPermission('inventory:read', 'STORE', #storeId)")
    public ResponseEntity<ApiResponse<InventoryService.StockDto>> stockLevel(
            @RequestParam UUID storeId,
            @RequestParam UUID productId) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.getStock(storeId, productId)));
    }

    @PostMapping("/adjust")
    @Operation(summary = "Adjust stock", description = "Record a stock movement; positive quantity adds stock, negative removes")
    @PreAuthorize("@authz.canAccessStore(#request.storeId) and @authz.hasPermission('inventory:write', 'STORE', #request.storeId)")
    public ResponseEntity<ApiResponse<InventoryService.StockDto>> adjust(
            @Valid @RequestBody InventoryService.AdjustRequest request) {
        return ResponseEntity.ok(ApiResponse.success(inventoryService.adjust(request)));
    }

    @GetMapping("/movements")
    @Operation(summary = "List inventory movements")
    @PreAuthorize("@authz.hasPermission('inventory:read', 'TENANT', null) and (#storeId == null or @authz.canAccessStore(#storeId))")
    public ResponseEntity<ApiResponse<PageResponse<InventoryService.MovementDto>>> movements(
            @RequestParam(required = false) UUID storeId,
            @PageableDefault(size = 50) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(inventoryService.listMovements(storeId, pageable))));
    }
}
