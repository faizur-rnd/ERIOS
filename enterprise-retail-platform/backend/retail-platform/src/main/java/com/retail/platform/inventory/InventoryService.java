package com.retail.platform.inventory;

import com.retail.platform.catalog.Product;
import com.retail.platform.catalog.ProductRepository;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryStockItemRepository stockRepository;
    private final InventoryMovementRepository movementRepository;
    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final TenantRepository tenantRepository;

    public Page<StockDto> listStock(UUID storeId, String status, String search, Pageable pageable) {
        UUID tenantId = requireTenantId();
        return stockRepository.search(tenantId, storeId, parseStatus(status), blankToNull(search), pageable)
            .map(this::toDto);
    }

    public Page<MovementDto> listMovements(UUID storeId, Pageable pageable) {
        UUID tenantId = requireTenantId();
        Page<InventoryMovement> movements = storeId == null
            ? movementRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable)
            : movementRepository.findByTenantIdAndStoreIdOrderByCreatedAtDesc(tenantId, storeId, pageable);
        return movements.map(this::toDto);
    }

    public InventorySummary summary() {
        UUID tenantId = requireTenantId();
        Object[] row = stockRepository.summarise(tenantId);
        long totalSkus = 0;
        long totalUnits = 0;
        BigDecimal totalValue = BigDecimal.ZERO;
        if (row != null && row.length >= 3) {
            totalSkus = toLong(row[0]);
            totalUnits = toLong(row[1]);
            totalValue = toBigDecimal(row[2]);
        }
        InventorySummary summary = new InventorySummary();
        summary.setTotalSkus(totalSkus);
        summary.setTotalUnits(totalUnits);
        summary.setTotalValue(totalValue);
        summary.setHealthy(stockRepository.countByTenantIdAndStatus(tenantId, InventoryStockItem.StockStatus.HEALTHY));
        summary.setLow(stockRepository.countByTenantIdAndStatus(tenantId, InventoryStockItem.StockStatus.LOW));
        summary.setCritical(stockRepository.countByTenantIdAndStatus(tenantId, InventoryStockItem.StockStatus.CRITICAL));
        summary.setOutOfStock(stockRepository.countByTenantIdAndStatus(tenantId, InventoryStockItem.StockStatus.OUT_OF_STOCK));
        return summary;
    }

    public StockDto getStock(UUID storeId, UUID productId) {
        UUID tenantId = requireTenantId();
        return stockRepository.findByTenantIdAndStoreIdAndProductId(tenantId, storeId, productId)
            .map(this::toDto)
            .orElse(null);
    }

    public List<StockDto> lowStock() {
        UUID tenantId = requireTenantId();
        return stockRepository.findByTenantIdAndStatus(tenantId, InventoryStockItem.StockStatus.LOW).stream()
            .map(this::toDto).toList();
    }

    @Transactional
    public StockDto adjust(AdjustRequest request) {
        UUID tenantId = requireTenantId();
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        InventoryStockItem item = applyMovement(
            tenantId, request.getStoreId(), request.getProductId(),
            request.getMovementType() != null ? request.getMovementType() : InventoryMovement.MovementType.ADJUSTMENT,
            request.getQuantity() != null ? request.getQuantity() : 0,
            request.getUnitCost(), request.getReferenceType(), request.getReferenceId(), request.getNotes(), userId);
        return toDto(item);
    }

    /**
     * Central stock movement entry point. Positive quantities add stock, negative quantities remove it.
     * Used by inventory adjustments, procurement receipts and customer orders.
     */
    @Transactional
    public InventoryStockItem applyMovement(UUID tenantId, UUID storeId, UUID productId,
                                            InventoryMovement.MovementType type, int quantity,
                                            BigDecimal unitCost, String referenceType, UUID referenceId,
                                            String notes, UUID userId) {
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        Store store = storeRepository.findById(storeId)
            .filter(s -> s.getTenant().getId().equals(tenantId))
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + storeId));
        Product product = productRepository.findById(productId)
            .filter(p -> p.getTenant().getId().equals(tenantId))
            .orElseThrow(() -> new EntityNotFoundException("Product not found: " + productId));

        InventoryStockItem item = stockRepository
            .findByTenantIdAndStoreIdAndProductId(tenantId, storeId, productId)
            .orElseGet(() -> {
                InventoryStockItem created = new InventoryStockItem();
                created.setTenant(tenant);
                created.setStore(store);
                created.setProduct(product);
                created.setReorderPoint(product.getReorderPoint() != null ? product.getReorderPoint() : 0);
                created.setUnitCost(unitCost != null ? unitCost
                    : (product.getCostPrice() != null ? product.getCostPrice() : BigDecimal.ZERO));
                created.setCurrencyCode(product.getCurrencyCode());
                return created;
            });

        int current = item.getQuantityOnHand() == null ? 0 : item.getQuantityOnHand();
        item.setQuantityOnHand(Math.max(0, current + quantity));
        if (unitCost != null) {
            item.setUnitCost(unitCost);
        }
        item.setStatus(item.computeStatus());
        item.setUpdatedBy(userId);
        item = stockRepository.save(item);

        InventoryMovement movement = new InventoryMovement();
        movement.setTenant(tenant);
        movement.setStore(store);
        movement.setProduct(product);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setUnitCost(unitCost != null ? unitCost : item.getUnitCost());
        movement.setReferenceType(referenceType);
        movement.setReferenceId(referenceId);
        movement.setNotes(notes);
        movement.setCreatedBy(userId);
        movementRepository.save(movement);

        log.info("Stock movement {} {} x{} for product {} store {} (tenant {})",
            type, quantity, product.getSku(), storeId, tenantId);
        return item;
    }

    private StockDto toDto(InventoryStockItem i) {
        StockDto dto = new StockDto();
        dto.setId(i.getId());
        dto.setStoreId(i.getStore().getId());
        dto.setStoreName(i.getStore().getDisplayNameOrName());
        dto.setProductId(i.getProduct().getId());
        dto.setSku(i.getProduct().getSku());
        dto.setProductName(i.getProduct().getName());
        dto.setQuantityOnHand(i.getQuantityOnHand());
        dto.setQuantityReserved(i.getQuantityReserved());
        dto.setAvailable(i.getAvailable());
        dto.setReorderPoint(i.getReorderPoint());
        dto.setUnitCost(i.getUnitCost());
        dto.setTotalValue(i.getUnitCost() != null && i.getQuantityOnHand() != null
            ? i.getUnitCost().multiply(BigDecimal.valueOf(i.getQuantityOnHand())) : BigDecimal.ZERO);
        dto.setCurrencyCode(i.getCurrencyCode());
        dto.setStatus(i.getStatus() != null ? i.getStatus().name() : null);
        return dto;
    }

    private MovementDto toDto(InventoryMovement m) {
        MovementDto dto = new MovementDto();
        dto.setId(m.getId());
        dto.setStoreId(m.getStore().getId());
        dto.setProductId(m.getProduct().getId());
        dto.setSku(m.getProduct().getSku());
        dto.setProductName(m.getProduct().getName());
        dto.setMovementType(m.getMovementType() != null ? m.getMovementType().name() : null);
        dto.setQuantity(m.getQuantity());
        dto.setReferenceType(m.getReferenceType());
        dto.setReferenceId(m.getReferenceId());
        dto.setNotes(m.getNotes());
        dto.setCreatedAt(m.getCreatedAt());
        return dto;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    private InventoryStockItem.StockStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return InventoryStockItem.StockStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid stock status: " + status);
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private long toLong(Object value) {
        return value instanceof Number n ? n.longValue() : 0L;
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof BigDecimal b) return b;
        if (value instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class StockDto {
        private UUID id;
        private UUID storeId;
        private String storeName;
        private UUID productId;
        private String sku;
        private String productName;
        private Integer quantityOnHand;
        private Integer quantityReserved;
        private Integer available;
        private Integer reorderPoint;
        private BigDecimal unitCost;
        private BigDecimal totalValue;
        private String currencyCode;
        private String status;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class MovementDto {
        private UUID id;
        private UUID storeId;
        private UUID productId;
        private String sku;
        private String productName;
        private String movementType;
        private Integer quantity;
        private String referenceType;
        private UUID referenceId;
        private String notes;
        private java.time.Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class InventorySummary {
        private long totalSkus;
        private long totalUnits;
        private BigDecimal totalValue;
        private long healthy;
        private long low;
        private long critical;
        private long outOfStock;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class AdjustRequest {
        @jakarta.validation.constraints.NotNull
        private UUID storeId;
        @jakarta.validation.constraints.NotNull
        private UUID productId;
        @jakarta.validation.constraints.NotNull
        private Integer quantity;
        private InventoryMovement.MovementType movementType;
        private BigDecimal unitCost;
        private String referenceType;
        private UUID referenceId;
        private String notes;
    }
}
