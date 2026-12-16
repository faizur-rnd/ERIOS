package com.retail.platform.suppliers;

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
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
@Tag(name = "Suppliers", description = "Supplier directory and performance management")
public class SupplierController {

    private final SupplierService supplierService;

    @GetMapping
    @Operation(summary = "List suppliers")
    @PreAuthorize("@authz.hasPermission('suppliers:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<SupplierService.SupplierDto>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
            PageResponse.from(supplierService.list(status, category, search, pageable))));
    }

    @GetMapping("/summary")
    @Operation(summary = "Supplier summary KPIs")
    @PreAuthorize("@authz.hasPermission('suppliers:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> summary() {
        return ResponseEntity.ok(ApiResponse.success(supplierService.summary()));
    }

    @GetMapping("/{supplierId}")
    @Operation(summary = "Get supplier")
    @PreAuthorize("@authz.hasPermission('suppliers:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<SupplierService.SupplierDto>> get(@PathVariable UUID supplierId) {
        return ResponseEntity.ok(ApiResponse.success(supplierService.get(supplierId)));
    }

    @PostMapping
    @Operation(summary = "Create supplier")
    @PreAuthorize("@authz.hasPermission('suppliers:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<SupplierService.SupplierDto>> create(
            @Valid @RequestBody SupplierService.SupplierRequest request) {
        return ResponseEntity.ok(ApiResponse.success(supplierService.create(request)));
    }

    @PutMapping("/{supplierId}")
    @Operation(summary = "Update supplier")
    @PreAuthorize("@authz.hasPermission('suppliers:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<SupplierService.SupplierDto>> update(
            @PathVariable UUID supplierId,
            @Valid @RequestBody SupplierService.SupplierRequest request) {
        return ResponseEntity.ok(ApiResponse.success(supplierService.update(supplierId, request)));
    }

    @DeleteMapping("/{supplierId}")
    @Operation(summary = "Deactivate supplier")
    @PreAuthorize("@authz.hasPermission('suppliers:write', 'TENANT', null)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID supplierId) {
        supplierService.delete(supplierId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
