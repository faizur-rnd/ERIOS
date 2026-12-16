package com.retail.platform.analytics;

import com.retail.platform.inventory.InventoryService;
import com.retail.platform.procurement.PurchaseOrder;
import com.retail.platform.procurement.PurchaseOrderRepository;
import com.retail.platform.sales.CustomerOrder;
import com.retail.platform.sales.CustomerOrderLineRepository;
import com.retail.platform.sales.CustomerOrderRepository;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.suppliers.Supplier;
import com.retail.platform.suppliers.SupplierRepository;
import com.retail.platform.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final CustomerOrderRepository orderRepository;
    private final CustomerOrderLineRepository orderLineRepository;
    private final InventoryService inventoryService;
    private final StoreRepository storeRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    public Map<String, Object> dashboard() {
        UUID tenantId = requireTenantId();
        Period period = Period.lastDays(30);
        InventoryService.InventorySummary inventory = inventoryService.summary();
        BigDecimal revenue = orderRepository.sumRevenue(tenantId, period.start, period.end);
        long orders = orderRepository.countInPeriod(tenantId, period.start, period.end);
        BigDecimal aov = orders > 0 ? revenue.divide(BigDecimal.valueOf(orders), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenantId", tenantId);
        result.put("periodStart", period.startDate);
        result.put("periodEnd", period.endDate);
        result.put("totalRevenue", revenue);
        result.put("totalOrders", orders);
        result.put("averageOrderValue", aov);
        result.put("totalStores", storeRepository.countByTenantId(tenantId));
        result.put("activeStores", storeRepository.countByTenantIdAndStatus(tenantId, Store.StoreStatus.ACTIVE));
        result.put("inventoryValue", inventory.getTotalValue());
        result.put("totalSkus", inventory.getTotalSkus());
        result.put("lowStockItems", inventory.getLow() + inventory.getCritical());
        result.put("pendingPurchaseOrders",
            purchaseOrderRepository.countByTenantIdAndStatus(tenantId, PurchaseOrder.PurchaseOrderStatus.PENDING));
        result.put("activeSuppliers",
            supplierRepository.countByTenantIdAndStatus(tenantId, Supplier.SupplierStatus.ACTIVE));
        return result;
    }

    public Map<String, Object> executiveSummary() {
        UUID tenantId = requireTenantId();
        Period period = Period.lastDays(30);
        InventoryService.InventorySummary inventory = inventoryService.summary();
        BigDecimal revenue = orderRepository.sumRevenue(tenantId, period.start, period.end);
        long orders = orderRepository.countInPeriod(tenantId, period.start, period.end);
        BigDecimal aov = orders > 0 ? revenue.divide(BigDecimal.valueOf(orders), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal pendingPoValue = purchaseOrderRepository.sumTotalByStatus(tenantId, PurchaseOrder.PurchaseOrderStatus.PENDING);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenantId", tenantId);
        result.put("totalStores", storeRepository.countByTenantId(tenantId));
        result.put("activeStores", storeRepository.countByTenantIdAndStatus(tenantId, Store.StoreStatus.ACTIVE));
        result.put("revenue30d", revenue);
        result.put("orders30d", orders);
        result.put("averageOrderValue", aov);
        result.put("inventoryValue", inventory.getTotalValue());
        result.put("inventoryHealth", inventoryHealth(inventory));
        result.put("pendingPurchaseOrderValue", pendingPoValue);
        result.put("forecastAccuracy", 0.0);
        result.put("healthScore", computeHealthScore(revenue, aov, inventory));
        return result;
    }

    public Map<String, Object> salesOverview(String startDate, String endDate) {
        UUID tenantId = requireTenantId();
        Period period = Period.parse(startDate, endDate);
        BigDecimal revenue = orderRepository.sumRevenue(tenantId, period.start, period.end);
        long orders = orderRepository.countInPeriod(tenantId, period.start, period.end);
        BigDecimal aov = orders > 0 ? revenue.divide(BigDecimal.valueOf(orders), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("periodStart", period.startDate);
        result.put("periodEnd", period.endDate);
        result.put("totalSales", revenue);
        result.put("orderCount", orders);
        result.put("averageOrderValue", aov);
        result.put("salesTrend", salesTrend(tenantId, period));
        result.put("topProducts", topProducts(tenantId));
        return result;
    }

    public Map<String, Object> inventoryIntelligence() {
        InventoryService.InventorySummary inventory = inventoryService.summary();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalItems", inventory.getTotalSkus());
        result.put("totalUnits", inventory.getTotalUnits());
        result.put("totalValue", inventory.getTotalValue());
        result.put("healthyItems", inventory.getHealthy());
        result.put("lowStockItems", inventory.getLow());
        result.put("criticalItems", inventory.getCritical());
        result.put("outOfStockItems", inventory.getOutOfStock());
        return result;
    }

    public Map<String, Object> procurementOverview() {
        UUID tenantId = requireTenantId();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pendingPurchaseOrders",
            purchaseOrderRepository.countByTenantIdAndStatus(tenantId, PurchaseOrder.PurchaseOrderStatus.PENDING));
        result.put("pendingValue",
            purchaseOrderRepository.sumTotalByStatus(tenantId, PurchaseOrder.PurchaseOrderStatus.PENDING));
        result.put("activeSuppliers",
            supplierRepository.countByTenantIdAndStatus(tenantId, Supplier.SupplierStatus.ACTIVE));
        Double avg = supplierRepository.averageLeadTime(tenantId);
        result.put("averageLeadTimeDays", avg != null ? Math.round(avg) : 0);
        return result;
    }

    public List<Map<String, Object>> salesTrend(UUID tenantId, Period period) {
        List<CustomerOrder> orders = orderRepository.findInPeriod(tenantId, period.start, period.end);
        Map<LocalDate, BigDecimal> byDay = new TreeMap<>();
        DateTimeFormatter fmt = DateTimeFormatter.ISO_DATE;
        for (CustomerOrder order : orders) {
            LocalDate day = order.getPlacedAt().atZone(ZoneOffset.UTC).toLocalDate();
            byDay.merge(day, order.getTotal() == null ? BigDecimal.ZERO : order.getTotal(), BigDecimal::add);
        }
        List<Map<String, Object>> trend = new ArrayList<>();
        byDay.forEach((day, value) -> {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", day.format(fmt));
            point.put("value", value);
            trend.add(point);
        });
        return trend;
    }

    public List<Map<String, Object>> topProducts(UUID tenantId) {
        List<Object[]> rows = orderLineRepository.topProducts(tenantId, PageRequest.of(0, 5));
        List<Map<String, Object>> products = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> product = new LinkedHashMap<>();
            product.put("name", row[0]);
            product.put("value", row[1]);
            product.put("quantity", row[2]);
            products.add(product);
        }
        return products;
    }

    private String inventoryHealth(InventoryService.InventorySummary inventory) {
        long total = inventory.getHealthy() + inventory.getLow() + inventory.getCritical() + inventory.getOutOfStock();
        if (total == 0) {
            return "UNKNOWN";
        }
        double ratio = (double) inventory.getHealthy() / total;
        if (ratio >= 0.85) return "HEALTHY";
        if (ratio >= 0.6) return "WATCH";
        return "AT_RISK";
    }

    private double computeHealthScore(BigDecimal revenue, BigDecimal aov, InventoryService.InventorySummary inventory) {
        double revenueScore = revenue.signum() > 0 ? Math.min(100.0, revenue.doubleValue() / 10000.0 * 10.0) : 0.0;
        double inventoryScore = inventory.getTotalSkus() > 0
            ? 100.0 * inventory.getHealthy() / inventory.getTotalSkus()
            : 0.0;
        double aovScore = aov.signum() > 0 ? Math.min(100.0, aov.doubleValue() / 100.0 * 10.0) : 0.0;
        return Math.round((revenueScore * 0.4 + inventoryScore * 0.4 + aovScore * 0.2) * 100.0) / 100.0;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    public static class Period {
        final Instant start;
        final Instant end;
        final String startDate;
        final String endDate;

        private Period(Instant start, Instant end, String startDate, String endDate) {
            this.start = start;
            this.end = end;
            this.startDate = startDate;
            this.endDate = endDate;
        }

        static Period lastDays(int days) {
            LocalDate end = LocalDate.now();
            LocalDate start = end.minusDays(days);
            return new Period(
                start.atStartOfDay(ZoneOffset.UTC).toInstant(),
                end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                start.toString(), end.toString());
        }

        static Period parse(String startDate, String endDate) {
            LocalDate end = endDate != null && !endDate.isBlank() ? LocalDate.parse(endDate) : LocalDate.now();
            LocalDate start = startDate != null && !startDate.isBlank() ? LocalDate.parse(startDate) : end.minusDays(30);
            return new Period(
                start.atStartOfDay(ZoneOffset.UTC).toInstant(),
                end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(),
                start.toString(), end.toString());
        }
    }
}
