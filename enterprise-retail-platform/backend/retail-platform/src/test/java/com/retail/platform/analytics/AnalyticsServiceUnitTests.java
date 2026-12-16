package com.retail.platform.analytics;

import com.retail.platform.inventory.InventoryService;
import com.retail.platform.organization.Country;
import com.retail.platform.organization.CountryRepository;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.LegalEntityRepository;
import com.retail.platform.organization.Region;
import com.retail.platform.organization.RegionRepository;
import com.retail.platform.procurement.PurchaseOrderRepository;
import com.retail.platform.sales.CustomerOrderLineRepository;
import com.retail.platform.sales.CustomerOrderRepository;
import com.retail.platform.security.AuthorizationService;
import com.retail.platform.stores.Store;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.suppliers.SupplierRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceUnitTests {

    @Mock private CustomerOrderRepository orderRepository;
    @Mock private CustomerOrderLineRepository orderLineRepository;
    @Mock private InventoryService inventoryService;
    @Mock private StoreRepository storeRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private AuthorizationService authorizationService;
    @Mock private CountryRepository countryRepository;
    @Mock private RegionRepository regionRepository;
    @Mock private LegalEntityRepository legalEntityRepository;

    @InjectMocks
    private AnalyticsService analyticsService;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void rejectsStoreScopedAnalyticsWhenUserNotAuthorizedForStore() {
        UUID tenantId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId.toString());

        when(authorizationService.getAccessibleStoreIds()).thenReturn(List.of());
        when(authorizationService.canAccessStore(storeId)).thenReturn(false);

        assertThatThrownBy(() -> analyticsService.scopedSummary(
            AnalyticsService.OrgScopeType.STORE, storeId, "2026-01-01", "2026-01-31"))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void rejectsCrossTenantRegionScope() {
        UUID activeTenant = UUID.randomUUID();
        UUID foreignTenant = UUID.randomUUID();
        UUID regionId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(activeTenant.toString());

        Tenant other = new Tenant();
        other.setId(foreignTenant);
        Region foreignRegion = new Region();
        foreignRegion.setId(regionId);
        foreignRegion.setTenant(other);

        when(authorizationService.getAccessibleStoreIds()).thenReturn(List.of());
        when(regionRepository.findById(regionId)).thenReturn(Optional.of(foreignRegion));

        assertThatThrownBy(() -> analyticsService.scopedSummary(
            AnalyticsService.OrgScopeType.REGION, regionId, "2026-01-01", "2026-01-31"))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void computesScopedSummaryAndStoreComparisonsForAccessibleRegionStores() {
        UUID tenantId = UUID.randomUUID();
        UUID regionId = UUID.randomUUID();
        UUID store1Id = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId.toString());

        Tenant tenant = new Tenant();
        tenant.setId(tenantId);
        Region region = new Region();
        region.setId(regionId);
        region.setTenant(tenant);

        Store store1 = new Store();
        store1.setId(store1Id);
        store1.setTenant(tenant);

        when(authorizationService.getAccessibleStoreIds()).thenReturn(List.of(store1Id));
        when(regionRepository.findById(regionId)).thenReturn(Optional.of(region));
        when(storeRepository.findByRegionId(regionId)).thenReturn(List.of(store1));
        when(orderRepository.sumRevenueByStoreIds(eq(tenantId), eq(List.of(store1Id)), any(), any()))
            .thenReturn(new BigDecimal("1500.00"));
        when(orderRepository.countInPeriodByStoreIds(eq(tenantId), eq(List.of(store1Id)), any(), any()))
            .thenReturn(10L);
        when(orderRepository.findInPeriodByStoreIds(eq(tenantId), eq(List.of(store1Id)), any(), any()))
            .thenReturn(List.of());
        when(orderLineRepository.topProductsByStoreIds(eq(tenantId), eq(List.of(store1Id)), any()))
            .thenReturn(List.of());
        when(orderRepository.summarizeByStore(eq(tenantId), eq(List.of(store1Id)), any(), any()))
            .thenReturn(List.<Object[]>of(new Object[]{store1Id, "STR-01", "Flagship", 10L, new BigDecimal("1500.00")}));

        Map<String, Object> summary = analyticsService.scopedSummary(
            AnalyticsService.OrgScopeType.REGION, regionId, "2026-01-01", "2026-01-31");

        assertThat(summary.get("totalRevenue")).isEqualTo(new BigDecimal("1500.00"));
        assertThat(summary.get("totalOrders")).isEqualTo(10L);
        assertThat(summary.get("averageOrderValue")).isEqualTo(new BigDecimal("150.00"));
        assertThat(summary.get("accessibleStoreCount")).isEqualTo(1);
        assertThat((List<?>) summary.get("storeComparisons")).hasSize(1);
    }
}
