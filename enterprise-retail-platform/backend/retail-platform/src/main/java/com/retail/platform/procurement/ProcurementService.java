package com.retail.platform.procurement;

import com.retail.platform.catalog.Product;
import com.retail.platform.catalog.ProductRepository;
import com.retail.platform.inventory.InventoryMovement;
import com.retail.platform.inventory.InventoryService;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.suppliers.Supplier;
import com.retail.platform.suppliers.SupplierRepository;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProcurementService {

    private final PurchaseOrderRepository orderRepository;
    private final PurchaseOrderLineRepository lineRepository;
    private final SupplierRepository supplierRepository;
    private final StoreRepository storeRepository;
    private final ProductRepository productRepository;
    private final TenantRepository tenantRepository;
    private final InventoryService inventoryService;

    public Page<OrderDto> list(String status, String priority, String search, Pageable pageable) {
        UUID tenantId = requireTenantId();
        return orderRepository.search(tenantId, parseStatus(status), parsePriority(priority),
                blankToNull(search), pageable)
            .map(this::toDto);
    }

    public OrderDto get(UUID id) {
        return toDto(load(id));
    }

    @Transactional
    public OrderDto create(OrderRequest request) {
        UUID tenantId = requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        Store store = storeRepository.findById(request.getStoreId())
            .filter(s -> s.getTenant().getId().equals(tenantId))
            .orElseThrow(() -> new EntityNotFoundException("Store not found: " + request.getStoreId()));

        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = supplierRepository.findByIdAndTenantId(request.getSupplierId(), tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Supplier not found: " + request.getSupplierId()));
        }

        PurchaseOrder order = new PurchaseOrder();
        order.setTenant(tenant);
        order.setStore(store);
        order.setSupplier(supplier);
        order.setPoNumber(request.getPoNumber() != null && !request.getPoNumber().isBlank()
            ? request.getPoNumber() : generatePoNumber(tenantId));
        order.setStatus(request.getStatus() != null ? request.getStatus() : PurchaseOrder.PurchaseOrderStatus.PENDING);
        order.setPriority(request.getPriority() != null ? request.getPriority() : PurchaseOrder.Priority.NORMAL);
        order.setCurrencyCode(request.getCurrencyCode());
        order.setExpectedDate(request.getExpectedDate());
        order.setNotes(request.getNotes());
        order.setCreatedBy(TenantContext.getCurrentUserIdAsUuid());
        order.setOrderedAt(Instant.now());

        List<PurchaseOrderLine> lines = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        if (request.getLines() != null) {
            for (LineRequest lineRequest : request.getLines()) {
                PurchaseOrderLine line = new PurchaseOrderLine();
                line.setPurchaseOrder(order);
                if (lineRequest.getProductId() != null) {
                    Product product = productRepository.findById(lineRequest.getProductId())
                        .filter(p -> p.getTenant().getId().equals(tenantId))
                        .orElseThrow(() -> new EntityNotFoundException("Product not found: " + lineRequest.getProductId()));
                    line.setProduct(product);
                    line.setSku(product.getSku());
                    line.setProductName(product.getName());
                    line.setUnitCost(lineRequest.getUnitCost() != null ? lineRequest.getUnitCost() : product.getCostPrice());
                } else {
                    line.setSku(lineRequest.getSku());
                    line.setProductName(lineRequest.getProductName());
                    line.setUnitCost(lineRequest.getUnitCost() != null ? lineRequest.getUnitCost() : BigDecimal.ZERO);
                }
                int quantity = lineRequest.getQuantityOrdered() != null ? lineRequest.getQuantityOrdered() : 0;
                line.setQuantityOrdered(quantity);
                line.setLineTotal(line.getUnitCost().multiply(BigDecimal.valueOf(quantity)));
                subtotal = subtotal.add(line.getLineTotal());
                lines.add(line);
            }
        }
        order.setSubtotal(subtotal);
        order.setTaxTotal(BigDecimal.ZERO);
        order.setTotal(subtotal);

        order = orderRepository.save(order);
        for (PurchaseOrderLine line : lines) {
            line.setPurchaseOrder(order);
        }
        lineRepository.saveAll(lines);
        log.info("Created purchase order {} for tenant {}", order.getPoNumber(), tenantId);
        return toDto(order);
    }

    @Transactional
    public OrderDto updateStatus(UUID id, PurchaseOrder.PurchaseOrderStatus status) {
        PurchaseOrder order = load(id);
        PurchaseOrder.PurchaseOrderStatus previous = order.getStatus();
        order.setStatus(status);
        if (status == PurchaseOrder.PurchaseOrderStatus.APPROVED && order.getOrderedAt() == null) {
            order.setOrderedAt(Instant.now());
        }
        orderRepository.save(order);

        if (status == PurchaseOrder.PurchaseOrderStatus.DELIVERED && previous != PurchaseOrder.PurchaseOrderStatus.DELIVERED) {
            receiveIntoInventory(order);
            if (order.getSupplier() != null) {
                Supplier supplier = order.getSupplier();
                supplier.setTotalOrders((supplier.getTotalOrders() == null ? 0 : supplier.getTotalOrders()) + 1);
                supplierRepository.save(supplier);
            }
        }
        log.info("Purchase order {} status {} -> {}", order.getPoNumber(), previous, status);
        return toDto(order);
    }

    @Transactional
    public void delete(UUID id) {
        PurchaseOrder order = load(id);
        order.setStatus(PurchaseOrder.PurchaseOrderStatus.CANCELLED);
        orderRepository.save(order);
    }

    public ProcurementSummary summary() {
        UUID tenantId = requireTenantId();
        ProcurementSummary summary = new ProcurementSummary();
        summary.setPendingOrders(orderRepository.countByTenantIdAndStatus(tenantId, PurchaseOrder.PurchaseOrderStatus.PENDING));
        summary.setPendingValue(orderRepository.sumTotalByStatus(tenantId, PurchaseOrder.PurchaseOrderStatus.PENDING));
        summary.setActiveSuppliers(supplierRepository.countByTenantIdAndStatus(tenantId, Supplier.SupplierStatus.ACTIVE));
        Double avg = supplierRepository.averageLeadTime(tenantId);
        summary.setAverageLeadTimeDays(avg != null ? Math.round(avg) : 0);
        return summary;
    }

    private void receiveIntoInventory(PurchaseOrder order) {
        UUID tenantId = order.getTenant().getId();
        for (PurchaseOrderLine line : lineRepository.findByPurchaseOrderId(order.getId())) {
            if (line.getProduct() == null) {
                continue;
            }
            int quantity = line.getQuantityReceived() != null && line.getQuantityReceived() > 0
                ? line.getQuantityReceived()
                : (line.getQuantityOrdered() == null ? 0 : line.getQuantityOrdered());
            if (quantity <= 0) {
                continue;
            }
            inventoryService.applyMovement(
                tenantId, order.getStore().getId(), line.getProduct().getId(),
                InventoryMovement.MovementType.RECEIPT, quantity, line.getUnitCost(),
                "PURCHASE_ORDER", order.getId(), "Received via " + order.getPoNumber(),
                TenantContext.getCurrentUserIdAsUuid());
            line.setQuantityReceived(quantity);
        }
        lineRepository.saveAll(lineRepository.findByPurchaseOrderId(order.getId()));
    }

    private PurchaseOrder load(UUID id) {
        UUID tenantId = requireTenantId();
        return orderRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Purchase order not found: " + id));
    }

    private OrderDto toDto(PurchaseOrder order) {
        OrderDto dto = new OrderDto();
        dto.setId(order.getId());
        dto.setPoNumber(order.getPoNumber());
        dto.setStoreId(order.getStore() != null ? order.getStore().getId() : null);
        dto.setStoreName(order.getStore() != null ? order.getStore().getDisplayNameOrName() : null);
        dto.setSupplierId(order.getSupplier() != null ? order.getSupplier().getId() : null);
        dto.setSupplierName(order.getSupplier() != null ? order.getSupplier().getName() : null);
        dto.setStatus(order.getStatus() != null ? order.getStatus().name() : null);
        dto.setPriority(order.getPriority() != null ? order.getPriority().name() : null);
        dto.setCurrencyCode(order.getCurrencyCode());
        dto.setSubtotal(order.getSubtotal());
        dto.setTaxTotal(order.getTaxTotal());
        dto.setTotal(order.getTotal());
        dto.setExpectedDate(order.getExpectedDate());
        dto.setOrderedAt(order.getOrderedAt());
        dto.setNotes(order.getNotes());
        List<PurchaseOrderLine> lines = lineRepository.findByPurchaseOrderId(order.getId());
        dto.setItems(lines.size());
        dto.setLines(lines.stream().map(this::toLineDto).toList());
        return dto;
    }

    private LineDto toLineDto(PurchaseOrderLine line) {
        LineDto dto = new LineDto();
        dto.setId(line.getId());
        dto.setProductId(line.getProduct() != null ? line.getProduct().getId() : null);
        dto.setSku(line.getSku());
        dto.setProductName(line.getProductName());
        dto.setQuantityOrdered(line.getQuantityOrdered());
        dto.setQuantityReceived(line.getQuantityReceived());
        dto.setUnitCost(line.getUnitCost());
        dto.setLineTotal(line.getLineTotal());
        return dto;
    }

    private String generatePoNumber(UUID tenantId) {
        String candidate;
        do {
            candidate = "PO-" + java.time.LocalDate.now().getYear() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (orderRepository.existsByTenantIdAndPoNumber(tenantId, candidate));
        return candidate;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    private PurchaseOrder.PurchaseOrderStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return PurchaseOrder.PurchaseOrderStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid purchase order status: " + status);
        }
    }

    private PurchaseOrder.Priority parsePriority(String priority) {
        if (priority == null || priority.isBlank()) return null;
        try {
            return PurchaseOrder.Priority.valueOf(priority.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid purchase order priority: " + priority);
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class OrderDto {
        private UUID id;
        private String poNumber;
        private UUID storeId;
        private String storeName;
        private UUID supplierId;
        private String supplierName;
        private String status;
        private String priority;
        private String currencyCode;
        private BigDecimal subtotal;
        private BigDecimal taxTotal;
        private BigDecimal total;
        private java.time.LocalDate expectedDate;
        private Instant orderedAt;
        private String notes;
        private int items;
        private List<LineDto> lines;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class LineDto {
        private UUID id;
        private UUID productId;
        private String sku;
        private String productName;
        private Integer quantityOrdered;
        private Integer quantityReceived;
        private BigDecimal unitCost;
        private BigDecimal lineTotal;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class ProcurementSummary {
        private long pendingOrders;
        private BigDecimal pendingValue;
        private long activeSuppliers;
        private long averageLeadTimeDays;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class OrderRequest {
        @jakarta.validation.constraints.NotNull
        private UUID storeId;
        private UUID supplierId;
        private String poNumber;
        private PurchaseOrder.PurchaseOrderStatus status;
        private PurchaseOrder.Priority priority;
        private String currencyCode;
        private java.time.LocalDate expectedDate;
        private String notes;
        private List<LineRequest> lines;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class LineRequest {
        private UUID productId;
        private String sku;
        private String productName;
        private Integer quantityOrdered;
        private BigDecimal unitCost;
    }
}
