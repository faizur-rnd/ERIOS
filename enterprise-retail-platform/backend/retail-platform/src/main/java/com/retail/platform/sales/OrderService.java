package com.retail.platform.sales;

import com.retail.platform.catalog.Product;
import com.retail.platform.catalog.ProductRepository;
import com.retail.platform.inventory.InventoryMovement;
import com.retail.platform.inventory.InventoryService;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final CustomerOrderRepository orderRepository;
    private final CustomerOrderLineRepository lineRepository;
    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;
    private final TenantRepository tenantRepository;
    private final InventoryService inventoryService;

    public Page<OrderDto> list(String status, String search, Pageable pageable) {
        UUID tenantId = requireTenantId();
        return orderRepository.search(tenantId, parseStatus(status), blankToNull(search), pageable)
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

        Store store = null;
        if (request.getStoreId() != null) {
            store = storeRepository.findById(request.getStoreId())
                .filter(s -> s.getTenant().getId().equals(tenantId))
                .orElseThrow(() -> new EntityNotFoundException("Store not found: " + request.getStoreId()));
        }

        CustomerOrder order = new CustomerOrder();
        order.setTenant(tenant);
        order.setStore(store);
        order.setOrderNumber(request.getOrderNumber() != null && !request.getOrderNumber().isBlank()
            ? request.getOrderNumber() : generateOrderNumber(tenantId));
        order.setCustomerEmail(request.getCustomerEmail());
        order.setCustomerUserId(request.getCustomerUserId() != null
            ? request.getCustomerUserId() : TenantContext.getCurrentUserIdAsUuid());
        order.setChannel(request.getChannel() != null ? request.getChannel() : CustomerOrder.Channel.WEB);
        order.setStatus(CustomerOrder.OrderStatus.PENDING);
        order.setCurrencyCode(request.getCurrencyCode());
        order.setPlacedAt(Instant.now());

        BigDecimal subtotal = BigDecimal.ZERO;
        List<CustomerOrderLine> lines = new ArrayList<>();
        if (request.getLines() != null) {
            for (LineRequest lineRequest : request.getLines()) {
                CustomerOrderLine line = new CustomerOrderLine();
                line.setOrder(order);
                line.setTenant(tenant);
                BigDecimal unitPrice = lineRequest.getUnitPrice() != null ? lineRequest.getUnitPrice() : BigDecimal.ZERO;
                if (lineRequest.getProductId() != null) {
                    Product product = productRepository.findById(lineRequest.getProductId())
                        .filter(p -> p.getTenant().getId().equals(tenantId))
                        .orElseThrow(() -> new EntityNotFoundException("Product not found: " + lineRequest.getProductId()));
                    line.setProduct(product);
                    line.setSku(product.getSku());
                    line.setProductName(product.getName());
                    if (lineRequest.getUnitPrice() == null) {
                        unitPrice = product.getListPrice() != null ? product.getListPrice() : BigDecimal.ZERO;
                    }
                } else {
                    line.setSku(lineRequest.getSku());
                    line.setProductName(lineRequest.getProductName());
                }
                int quantity = lineRequest.getQuantity() != null ? lineRequest.getQuantity() : 1;
                if (quantity <= 0) {
                    throw new IllegalArgumentException("Order line quantity must be positive");
                }
                if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalArgumentException("Order line unit price cannot be negative");
                }
                line.setQuantity(quantity);
                line.setUnitPrice(unitPrice);
                line.setLineTotal(unitPrice.multiply(BigDecimal.valueOf(quantity)));
                subtotal = subtotal.add(line.getLineTotal());
                lines.add(line);
            }
        }
        order.setSubtotal(subtotal);
        order.setTaxTotal(BigDecimal.ZERO);
        BigDecimal shipping = request.getShippingTotal() != null ? request.getShippingTotal().max(BigDecimal.ZERO) : BigDecimal.ZERO;
        BigDecimal discount = request.getDiscountTotal() != null ? request.getDiscountTotal().max(BigDecimal.ZERO) : BigDecimal.ZERO;
        order.setShippingTotal(shipping);
        order.setDiscountTotal(discount);
        order.setTotal(subtotal.add(shipping).subtract(discount).max(BigDecimal.ZERO));

        order = orderRepository.save(order);
        for (CustomerOrderLine line : lines) {
            line.setOrder(order);
        }
        lineRepository.saveAll(lines);
        log.info("Created order {} for tenant {}", order.getOrderNumber(), tenantId);
        return toDto(order);
    }

    @Transactional
    public OrderDto updateStatus(UUID id, CustomerOrder.OrderStatus status) {
        CustomerOrder order = load(id);
        CustomerOrder.OrderStatus previous = order.getStatus();
        order.setStatus(status);
        orderRepository.save(order);

        if (status == CustomerOrder.OrderStatus.FULFILLED
            && previous != CustomerOrder.OrderStatus.FULFILLED
            && order.getStore() != null) {
            for (CustomerOrderLine line : lineRepository.findByOrderId(order.getId())) {
                if (line.getProduct() == null || line.getQuantity() == null) {
                    continue;
                }
                inventoryService.applyMovement(
                    order.getTenant().getId(), order.getStore().getId(), line.getProduct().getId(),
                    InventoryMovement.MovementType.SALE, -line.getQuantity(), line.getUnitPrice(),
                    "CUSTOMER_ORDER", order.getId(), "Fulfilled order " + order.getOrderNumber(),
                    TenantContext.getCurrentUserIdAsUuid());
            }
        }
        log.info("Order {} status {} -> {}", order.getOrderNumber(), previous, status);
        return toDto(order);
    }

    private CustomerOrder load(UUID id) {
        UUID tenantId = requireTenantId();
        return orderRepository.findByIdAndTenantId(id, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Order not found: " + id));
    }

    private OrderDto toDto(CustomerOrder order) {
        OrderDto dto = new OrderDto();
        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setStoreId(order.getStore() != null ? order.getStore().getId() : null);
        dto.setCustomerEmail(order.getCustomerEmail());
        dto.setChannel(order.getChannel() != null ? order.getChannel().name() : null);
        dto.setStatus(order.getStatus() != null ? order.getStatus().name() : null);
        dto.setCurrencyCode(order.getCurrencyCode());
        dto.setSubtotal(order.getSubtotal());
        dto.setTaxTotal(order.getTaxTotal());
        dto.setShippingTotal(order.getShippingTotal());
        dto.setDiscountTotal(order.getDiscountTotal());
        dto.setTotal(order.getTotal());
        dto.setPlacedAt(order.getPlacedAt());
        List<CustomerOrderLine> lines = lineRepository.findByOrderId(order.getId());
        dto.setItems(lines.size());
        dto.setLines(lines.stream().map(this::toLineDto).toList());
        return dto;
    }

    private LineDto toLineDto(CustomerOrderLine line) {
        LineDto dto = new LineDto();
        dto.setId(line.getId());
        dto.setProductId(line.getProduct() != null ? line.getProduct().getId() : null);
        dto.setSku(line.getSku());
        dto.setProductName(line.getProductName());
        dto.setQuantity(line.getQuantity());
        dto.setUnitPrice(line.getUnitPrice());
        dto.setLineTotal(line.getLineTotal());
        return dto;
    }

    private String generateOrderNumber(UUID tenantId) {
        String candidate;
        do {
            candidate = "ORD-" + java.time.LocalDate.now().getYear() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (orderRepository.existsByTenantIdAndOrderNumber(tenantId, candidate));
        return candidate;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    private CustomerOrder.OrderStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return CustomerOrder.OrderStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid order status: " + status);
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class OrderDto {
        private UUID id;
        private String orderNumber;
        private UUID storeId;
        private String customerEmail;
        private String channel;
        private String status;
        private String currencyCode;
        private BigDecimal subtotal;
        private BigDecimal taxTotal;
        private BigDecimal shippingTotal;
        private BigDecimal discountTotal;
        private BigDecimal total;
        private Instant placedAt;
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
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal lineTotal;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class OrderRequest {
        private UUID storeId;
        private String orderNumber;
        private String customerEmail;
        private UUID customerUserId;
        private CustomerOrder.Channel channel;
        private String currencyCode;
        private BigDecimal shippingTotal;
        private BigDecimal discountTotal;
        private List<LineRequest> lines;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class LineRequest {
        private UUID productId;
        private String sku;
        private String productName;
        private Integer quantity;
        private BigDecimal unitPrice;
    }
}
