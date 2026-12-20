package com.retail.platform.corporate;

import com.retail.platform.catalog.Product;
import com.retail.platform.catalog.ProductRepository;
import com.retail.platform.inventory.InventoryStockItemRepository;
import com.retail.platform.sales.CustomerOrder;
import com.retail.platform.sales.OrderService;
import com.retail.platform.stores.StoreRepository;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicStorefrontServiceUnitTests {

    @Mock
    private TenantRepository tenantRepository;
    @Mock
    private StoreRepository storeRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private InventoryStockItemRepository inventoryStockRepository;
    @Mock
    private OrderService orderService;
    @Mock
    private PlatformTransactionManager transactionManager;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void placePublicOrderEnforcesCatalogPricesAndWebChannel() {
        UUID tenantId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        Tenant tenant = new Tenant();
        tenant.setId(tenantId);
        tenant.setCode("default");
        tenant.setStatus("ACTIVE");

        Product product = new Product();
        product.setId(productId);
        product.setTenant(tenant);
        product.setSku("SKU-100");
        product.setName("Ceramic Vase");
        product.setListPrice(new BigDecimal("149.50"));
        product.setCurrencyCode("AED");
        product.setStatus(Product.ProductStatus.ACTIVE);

        when(tenantRepository.findByCode("default")).thenReturn(Optional.of(tenant));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(orderService.create(any())).thenAnswer(inv -> {
            OrderService.OrderDto dto = new OrderService.OrderDto();
            dto.setOrderNumber("ORD-2026-TEST");
            dto.setTotal(new BigDecimal("299.00"));
            dto.setStatus("PENDING");
            return dto;
        });

        PublicStorefrontService service = new PublicStorefrontService(
                tenantRepository, storeRepository, productRepository,
                inventoryStockRepository, orderService, transactionManager);

        PublicStorefrontService.PublicOrderRequest req = new PublicStorefrontService.PublicOrderRequest();
        req.setCustomerName("Dana Ali");
        req.setCustomerEmail("dana@example.com");
        req.setAddress("Downtown Blvd 12");
        req.setCity("Dubai");
        req.setLines(List.of(new PublicStorefrontService.PublicOrderLineRequest(productId, 2)));

        OrderService.OrderDto result = service.placePublicOrder(req);

        assertEquals("ORD-2026-TEST", result.getOrderNumber());
        ArgumentCaptor<OrderService.OrderRequest> captor = ArgumentCaptor.forClass(OrderService.OrderRequest.class);
        verify(orderService).create(captor.capture());
        assertEquals(CustomerOrder.Channel.WEB, captor.getValue().getChannel());
        assertEquals("AED", captor.getValue().getCurrencyCode());
        assertEquals(new BigDecimal("149.50"), captor.getValue().getLines().get(0).getUnitPrice());
        assertNull(TenantContext.getCurrentTenantId());
    }
}
