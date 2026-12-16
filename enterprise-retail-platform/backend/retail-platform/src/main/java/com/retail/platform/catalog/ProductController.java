package com.retail.platform.catalog;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import com.retail.platform.tenancy.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Products", description = "Product catalog management endpoints")
public class ProductController {

    private final ProductRepository productRepository;

    @GetMapping
    @Operation(summary = "List products", description = "Get paginated list of products for the current tenant")
    @PreAuthorize("@authz.hasPermission('products:read', 'TENANT', null)")
    public ResponseEntity<ApiResponse<PageResponse<Product>>> listProducts(
            @RequestParam(required = false) Product.ProductStatus status,
            @PageableDefault(size = 20) Pageable pageable) {

        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        Product.ProductStatus effectiveStatus = status != null ? status : Product.ProductStatus.ACTIVE;

        Page<Product> products = productRepository.findByTenantIdAndStatus(tenantId, effectiveStatus, pageable);
        return ResponseEntity.ok(ApiResponse.success(PageResponse.from(products)));
    }
}
