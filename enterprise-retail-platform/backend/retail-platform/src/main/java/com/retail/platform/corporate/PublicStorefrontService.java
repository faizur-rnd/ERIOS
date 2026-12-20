package com.retail.platform.corporate;

import com.retail.platform.catalog.Product;
import com.retail.platform.catalog.ProductRepository;
import com.retail.platform.common.PageResponse;
import com.retail.platform.inventory.InventoryStockItem;
import com.retail.platform.inventory.InventoryStockItemRepository;
import com.retail.platform.sales.CustomerOrder;
import com.retail.platform.sales.OrderService;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PublicStorefrontService {

    private final TenantRepository tenantRepository;
    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final InventoryStockItemRepository inventoryStockRepository;
    private final OrderService orderService;
    private final PlatformTransactionManager transactionManager;

    public PageResponse<PublicProductDto> listProducts(
            String tenantCode,
            UUID storeId,
            String category,
            String search,
            int page,
            int size) {
        UUID tenantId = resolvePublicTenantId(tenantCode, storeId);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        return executeInTenantTransaction(tenantId, () -> {
            List<Product> products = (search != null && !search.isBlank())
                    ? productRepository.searchActiveByTenantId(tenantId, search.trim())
                    : productRepository.findActiveByTenantId(tenantId);

            List<PublicProductDto> filtered = products.stream()
                    .filter(p -> category == null || category.isBlank() || "all".equalsIgnoreCase(category)
                            || (p.getCategory() != null && category.equalsIgnoreCase(p.getCategory().getName())))
                    .map(p -> toPublicProductDto(p, tenantId, storeId))
                    .toList();

            int from = Math.min(safePage * safeSize, filtered.size());
            int to = Math.min(from + safeSize, filtered.size());
            int totalPages = (int) Math.ceil((double) filtered.size() / safeSize);

            return PageResponse.<PublicProductDto>builder()
                    .content(filtered.subList(from, to))
                    .page(safePage)
                    .size(safeSize)
                    .totalElements(filtered.size())
                    .totalPages(totalPages)
                    .first(safePage == 0)
                    .last(to >= filtered.size())
                    .build();
        });
    }

    public PublicProductDto getProduct(UUID productId, String tenantCode, UUID storeId) {
        UUID tenantId = resolvePublicTenantId(tenantCode, storeId);
        return executeInTenantTransaction(tenantId, () -> {
            Product product = productRepository.findById(productId)
                    .filter(p -> p.getTenant().getId().equals(tenantId)
                            && p.getStatus() == Product.ProductStatus.ACTIVE)
                    .orElseThrow(() -> new EntityNotFoundException("Product not found: " + productId));
            return toPublicProductDto(product, tenantId, storeId);
        });
    }

    public OrderService.OrderDto placePublicOrder(PublicOrderRequest request) {
        UUID tenantId = resolvePublicTenantId(request.getTenantCode(), request.getStoreId());

        return executeInTenantTransaction(tenantId, () -> {
            if (request.getStoreId() != null) {
                Store store = storeRepository.findById(request.getStoreId())
                        .filter(s -> s.getTenant().getId().equals(tenantId)
                                && s.getStatus() == Store.StoreStatus.ACTIVE)
                        .orElseThrow(() -> new EntityNotFoundException("Active store not found: " + request.getStoreId()));
            }

            List<OrderService.LineRequest> authoritativeLines = new ArrayList<>();
            String currencyCode = "USD";
            for (PublicOrderLineRequest reqLine : request.getLines()) {
                Product product = productRepository.findById(reqLine.getProductId())
                        .filter(p -> p.getTenant().getId().equals(tenantId)
                                && p.getStatus() == Product.ProductStatus.ACTIVE)
                        .orElseThrow(() -> new EntityNotFoundException("Active product not found: " + reqLine.getProductId()));
                if (product.getCurrencyCode() != null && !product.getCurrencyCode().isBlank()) {
                    currencyCode = product.getCurrencyCode();
                }

                OrderService.LineRequest line = new OrderService.LineRequest();
                line.setProductId(product.getId());
                line.setSku(product.getSku());
                line.setProductName(product.getName());
                line.setQuantity(reqLine.getQuantity());
                // Always enforce authoritative catalog list price server-side
                line.setUnitPrice(product.getListPrice() != null ? product.getListPrice() : BigDecimal.ZERO);
                authoritativeLines.add(line);
            }

            OrderService.OrderRequest orderRequest = new OrderService.OrderRequest();
            orderRequest.setStoreId(request.getStoreId());
            orderRequest.setCustomerEmail(request.getCustomerEmail());
            orderRequest.setChannel(CustomerOrder.Channel.WEB);
            orderRequest.setCurrencyCode(currencyCode);
            orderRequest.setLines(authoritativeLines);

            return orderService.create(orderRequest);
        });
    }

    private UUID resolvePublicTenantId(String tenantCode, UUID storeId) {
        String prevTenant = TenantContext.getCurrentTenantId();
        boolean prevBootstrap = TenantContext.isBootstrapMode();
        TenantContext.setBootstrapMode(true);
        try {
            if (storeId != null) {
                Optional<Store> store = storeRepository.findById(storeId)
                        .filter(s -> s.getStatus() == Store.StoreStatus.ACTIVE);
                if (store.isPresent()) {
                    return store.get().getTenant().getId();
                }
            }
            if (tenantCode != null && !tenantCode.isBlank()) {
                return tenantRepository.findByCode(tenantCode.trim())
                        .filter(t -> "ACTIVE".equalsIgnoreCase(t.getStatus()))
                        .map(Tenant::getId)
                        .orElseThrow(() -> new EntityNotFoundException("Active tenant not found: " + tenantCode));
            }
            return tenantRepository.findByCode("default")
                    .filter(t -> "ACTIVE".equalsIgnoreCase(t.getStatus()))
                    .map(Tenant::getId)
                    .or(() -> {
                        Page<Tenant> firstActive = tenantRepository.findByStatus("ACTIVE", PageRequest.of(0, 1));
                        return firstActive.stream().findFirst().map(Tenant::getId);
                    })
                    .orElseThrow(() -> new EntityNotFoundException("No active storefront tenant available"));
        } finally {
            TenantContext.clear();
            if (prevTenant != null) {
                TenantContext.setCurrentTenantId(prevTenant);
            }
            if (prevBootstrap) {
                TenantContext.setBootstrapMode(true);
            }
        }
    }

    private <T> T executeInTenantTransaction(UUID tenantId, java.util.function.Supplier<T> action) {
        String prevTenant = TenantContext.getCurrentTenantId();
        boolean prevBootstrap = TenantContext.isBootstrapMode();
        TenantContext.clear();
        TenantContext.setCurrentTenantId(tenantId.toString());
        try {
            return new TransactionTemplate(transactionManager).execute(status -> action.get());
        } finally {
            TenantContext.clear();
            if (prevTenant != null) {
                TenantContext.setCurrentTenantId(prevTenant);
            }
            if (prevBootstrap) {
                TenantContext.setBootstrapMode(true);
            }
        }
    }

    private PublicProductDto toPublicProductDto(Product product, UUID tenantId, UUID storeId) {
        int availableStock;
        if (storeId != null) {
            availableStock = inventoryStockRepository
                    .findByTenantIdAndStoreIdAndProductId(tenantId, storeId, product.getId())
                    .map(InventoryStockItem::getQuantityAvailable)
                    .orElse(0);
        } else {
            Integer total = inventoryStockRepository.sumAvailableByTenantIdAndProductId(tenantId, product.getId());
            availableStock = total != null ? Math.max(0, total) : 0;
        }

        return PublicProductDto.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .description(product.getDescription())
                .shortDescription(product.getShortDescription())
                .category(product.getCategory() != null ? product.getCategory().getName() : "General")
                .brand(product.getBrand() != null ? product.getBrand().getName() : "ERIOS")
                .price(product.getListPrice() != null ? product.getListPrice() : BigDecimal.ZERO)
                .currencyCode(product.getCurrencyCode() != null ? product.getCurrencyCode() : "USD")
                .stock(availableStock)
                .tags(product.getTags() != null ? product.getTags() : List.of())
                .images(product.getImages() != null ? product.getImages() : List.of())
                .build();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PublicProductDto {
        private UUID id;
        private String sku;
        private String name;
        private String description;
        private String shortDescription;
        private String category;
        private String brand;
        private BigDecimal price;
        private String currencyCode;
        private int stock;
        private List<String> tags;
        private List<Map<String, Object>> images;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PublicOrderRequest {
        private String tenantCode;
        private UUID storeId;

        @NotBlank
        @Size(max = 120)
        private String customerName;

        @NotBlank
        @Email
        @Size(max = 255)
        private String customerEmail;

        @NotBlank
        @Size(max = 300)
        private String address;

        @NotBlank
        @Size(max = 120)
        private String city;

        @Size(max = 40)
        private String paymentMethod = "card";

        @NotEmpty
        @Size(max = 50)
        @Valid
        private List<PublicOrderLineRequest> lines;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PublicOrderLineRequest {
        @NotNull
        private UUID productId;

        @NotNull
        @Min(1)
        @Max(100)
        private Integer quantity;
    }
}
