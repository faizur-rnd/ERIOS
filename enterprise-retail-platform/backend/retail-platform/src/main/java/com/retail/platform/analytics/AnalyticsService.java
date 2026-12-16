package com.retail.platform.analytics;

import com.retail.platform.inventory.InventoryService;
import com.retail.platform.organization.Country;
import com.retail.platform.organization.CountryRepository;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.LegalEntityRepository;
import com.retail.platform.organization.Region;
import com.retail.platform.organization.RegionRepository;
import com.retail.platform.procurement.PurchaseOrder;
import com.retail.platform.procurement.PurchaseOrderRepository;
import com.retail.platform.sales.CustomerOrder;
import com.retail.platform.sales.CustomerOrderLineRepository;
import com.retail.platform.sales.CustomerOrderRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.suppliers.Supplier;
import com.retail.platform.suppliers.SupplierRepository;
import com.retail.platform.tenancy.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
    private final AuthorizationService authorizationService;
    private final CountryRepository countryRepository;
    private final RegionRepository regionRepository;
    private final LegalEntityRepository legalEntityRepository;

    public enum OrgScopeType {
        TENANT, COUNTRY, REGION, LEGAL_ENTITY, STORE
    }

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
        result.put("generatedAt", Instant.now().toString());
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
        result.put("generatedAt", Instant.now().toString());
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> orgHierarchyOptions() {
        UUID tenantId = requireTenantId();
        Set<UUID> accessibleStoreIds = new LinkedHashSet<>(authorizationService.getAccessibleStoreIds());

        List<Store> accessibleStores = accessibleStoreIds.isEmpty()
            ? List.of()
            : storeRepository.findAllById(accessibleStoreIds).stream()
                .filter(s -> s.getTenant() != null && Objects.equals(s.getTenant().getId(), tenantId))
                .toList();

        List<Map<String, Object>> countries = countryRepository.findActiveByTenantId(tenantId).stream()
            .map(c -> Map.<String, Object>of("id", c.getId(), "code", c.getCode(), "name", c.getName()))
            .toList();

        List<Map<String, Object>> regions = regionRepository.findByTenantIdAndIsActiveTrue(tenantId).stream()
            .map(r -> Map.<String, Object>of(
                "id", r.getId(),
                "code", r.getCode(),
                "name", r.getName(),
                "countryId", r.getCountry() != null ? r.getCountry().getId() : ""
            ))
            .toList();

        List<Map<String, Object>> legalEntities = legalEntityRepository.findActiveByTenantId(tenantId).stream()
            .map(le -> Map.<String, Object>of("id", le.getId(), "code", le.getCode(), "name", le.getLegalName()))
            .toList();

        List<Map<String, Object>> stores = accessibleStores.stream()
            .map(s -> Map.<String, Object>of(
                "id", s.getId(),
                "code", s.getCode(),
                "name", s.getName(),
                "storeType", s.getStoreType().name(),
                "regionId", s.getRegion() != null ? s.getRegion().getId() : "",
                "legalEntityId", s.getLegalEntity() != null ? s.getLegalEntity().getId() : ""
            ))
            .toList();

        Map<String, Object> options = new LinkedHashMap<>();
        options.put("tenantId", tenantId);
        options.put("countries", countries);
        options.put("regions", regions);
        options.put("legalEntities", legalEntities);
        options.put("stores", stores);
        return options;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> scopedSummary(
        OrgScopeType scopeType,
        UUID scopeId,
        String startDate,
        String endDate
    ) {
        UUID tenantId = requireTenantId();
        OrgScopeType effectiveScope = scopeType != null ? scopeType : OrgScopeType.TENANT;
        Period period = Period.parse(startDate, endDate);

        List<UUID> scopedStoreIds = resolveValidatedScopeStoreIds(tenantId, effectiveScope, scopeId);

        BigDecimal revenue = BigDecimal.ZERO;
        long orders = 0L;
        List<Map<String, Object>> trend = List.of();
        List<Map<String, Object>> products = List.of();
        List<Map<String, Object>> storeComparisons = List.of();

        if (!scopedStoreIds.isEmpty()) {
            revenue = orderRepository.sumRevenueByStoreIds(tenantId, scopedStoreIds, period.start, period.end);
            orders = orderRepository.countInPeriodByStoreIds(tenantId, scopedStoreIds, period.start, period.end);
            trend = salesTrend(tenantId, scopedStoreIds, period);
            products = topProducts(tenantId, scopedStoreIds);
            storeComparisons = buildStoreComparisons(tenantId, scopedStoreIds, period);
        }

        BigDecimal aov = orders > 0
            ? revenue.divide(BigDecimal.valueOf(orders), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenantId", tenantId);
        result.put("scopeType", effectiveScope.name());
        result.put("scopeId", scopeId);
        result.put("accessibleStoreCount", scopedStoreIds.size());
        result.put("periodStart", period.startDate);
        result.put("periodEnd", period.endDate);
        result.put("totalRevenue", revenue);
        result.put("totalOrders", orders);
        result.put("averageOrderValue", aov);
        result.put("salesTrend", trend);
        result.put("topProducts", products);
        result.put("storeComparisons", storeComparisons);
        result.put("source", "operational-database");
        result.put("generatedAt", Instant.now().toString());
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
        return aggregateTrend(orderRepository.findInPeriod(tenantId, period.start, period.end));
    }

    public List<Map<String, Object>> salesTrend(UUID tenantId, List<UUID> storeIds, Period period) {
        if (storeIds == null || storeIds.isEmpty()) {
            return List.of();
        }
        return aggregateTrend(orderRepository.findInPeriodByStoreIds(tenantId, storeIds, period.start, period.end));
    }

    private List<Map<String, Object>> aggregateTrend(List<CustomerOrder> orders) {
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
        return mapTopProducts(orderLineRepository.topProducts(tenantId, PageRequest.of(0, 5)));
    }

    public List<Map<String, Object>> topProducts(UUID tenantId, List<UUID> storeIds) {
        if (storeIds == null || storeIds.isEmpty()) {
            return List.of();
        }
        return mapTopProducts(orderLineRepository.topProductsByStoreIds(tenantId, storeIds, PageRequest.of(0, 5)));
    }

    private List<Map<String, Object>> mapTopProducts(List<Object[]> rows) {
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

    private List<Map<String, Object>> buildStoreComparisons(UUID tenantId, List<UUID> storeIds, Period period) {
        List<Object[]> rows = orderRepository.summarizeByStore(tenantId, storeIds, period.start, period.end);
        List<Map<String, Object>> comparisons = new ArrayList<>();
        for (Object[] row : rows) {
            long orderCount = row[3] instanceof Number n ? n.longValue() : 0L;
            BigDecimal storeRevenue = row[4] instanceof BigDecimal b ? b : BigDecimal.ZERO;
            BigDecimal storeAov = orderCount > 0
                ? storeRevenue.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("storeId", row[0]);
            item.put("storeCode", row[1]);
            item.put("storeName", row[2]);
            item.put("orderCount", orderCount);
            item.put("revenue", storeRevenue);
            item.put("averageOrderValue", storeAov);
            comparisons.add(item);
        }
        return comparisons;
    }

    private List<UUID> resolveValidatedScopeStoreIds(UUID tenantId, OrgScopeType scopeType, UUID scopeId) {
        Set<UUID> accessible = new LinkedHashSet<>(authorizationService.getAccessibleStoreIds());

        if (scopeType == OrgScopeType.TENANT) {
            return new ArrayList<>(accessible);
        }

        if (scopeId == null) {
            throw new IllegalArgumentException("scopeId is required for scopeType " + scopeType);
        }

        if (scopeType == OrgScopeType.STORE) {
            if (!authorizationService.canAccessStore(scopeId)) {
                throw new AccessDeniedException("User is not authorized to view analytics for store " + scopeId);
            }
            return List.of(scopeId);
        }

        List<Store> candidateStores = switch (scopeType) {
            case LEGAL_ENTITY -> {
                LegalEntity le = legalEntityRepository.findById(scopeId)
                    .filter(entity -> entity.getTenant() != null && Objects.equals(entity.getTenant().getId(), tenantId))
                    .orElseThrow(() -> new AccessDeniedException("Legal entity is outside active tenant scope"));
                yield storeRepository.findByLegalEntityId(le.getId());
            }
            case REGION -> {
                Region region = regionRepository.findById(scopeId)
                    .filter(entity -> entity.getTenant() != null && Objects.equals(entity.getTenant().getId(), tenantId))
                    .orElseThrow(() -> new AccessDeniedException("Region is outside active tenant scope"));
                yield storeRepository.findByRegionId(region.getId());
            }
            case COUNTRY -> {
                Country country = countryRepository.findById(scopeId)
                    .filter(entity -> entity.getTenant() != null && Objects.equals(entity.getTenant().getId(), tenantId))
                    .orElseThrow(() -> new AccessDeniedException("Country is outside active tenant scope"));
                List<LegalEntity> legalEntities = legalEntityRepository.findActiveByCountryId(country.getId()).stream()
                    .filter(le -> le.getTenant() != null && Objects.equals(le.getTenant().getId(), tenantId))
                    .toList();
                List<Store> collected = new ArrayList<>();
                for (LegalEntity le : legalEntities) {
                    collected.addAll(storeRepository.findByLegalEntityId(le.getId()));
                }
                yield collected;
            }
            case TENANT, STORE -> List.of();
        };

        List<UUID> filtered = candidateStores.stream()
            .filter(s -> s.getTenant() != null && Objects.equals(s.getTenant().getId(), tenantId))
            .map(Store::getId)
            .filter(accessible::contains)
            .distinct()
            .toList();

        if (!candidateStores.isEmpty() && filtered.isEmpty()) {
            throw new AccessDeniedException("User does not have access to any stores within requested " + scopeType);
        }
        return filtered;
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

