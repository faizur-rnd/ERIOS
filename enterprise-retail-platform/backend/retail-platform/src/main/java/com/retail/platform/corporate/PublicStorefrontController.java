package com.retail.platform.corporate;

import com.retail.platform.common.ApiResponse;
import com.retail.platform.common.PageResponse;
import com.retail.platform.sales.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/public/storefront")
@RequiredArgsConstructor
@Tag(name = "Public Storefront API", description = "Public catalog browsing and order checkout endpoints for Shopmart")
public class PublicStorefrontController {

    private final PublicStorefrontService storefrontService;

    @GetMapping("/products")
    @Operation(summary = "List active storefront products")
    public ResponseEntity<ApiResponse<PageResponse<PublicStorefrontService.PublicProductDto>>> listProducts(
            @RequestParam(required = false) String tenantCode,
            @RequestParam(required = false) UUID storeId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "24") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                storefrontService.listProducts(tenantCode, storeId, category, search, page, size)));
    }

    @GetMapping("/products/{productId}")
    @Operation(summary = "Get active storefront product details")
    public ResponseEntity<ApiResponse<PublicStorefrontService.PublicProductDto>> getProduct(
            @PathVariable UUID productId,
            @RequestParam(required = false) String tenantCode,
            @RequestParam(required = false) UUID storeId) {
        return ResponseEntity.ok(ApiResponse.success(
                storefrontService.getProduct(productId, tenantCode, storeId)));
    }

    @PostMapping("/orders")
    @Operation(summary = "Place storefront customer order with server-authoritative catalog pricing")
    public ResponseEntity<ApiResponse<OrderService.OrderDto>> placeOrder(
            @Valid @RequestBody PublicStorefrontService.PublicOrderRequest request) {
        return ResponseEntity.ok(ApiResponse.success(storefrontService.placePublicOrder(request)));
    }
}
