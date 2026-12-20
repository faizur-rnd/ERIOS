package com.retail.platform.inventory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InventoryStockItemRepository extends JpaRepository<InventoryStockItem, UUID> {

    Optional<InventoryStockItem> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<InventoryStockItem> findByTenantIdAndStoreIdAndProductId(UUID tenantId, UUID storeId, UUID productId);

    List<InventoryStockItem> findByTenantIdAndStatus(UUID tenantId, InventoryStockItem.StockStatus status);

    long countByTenantIdAndStatus(UUID tenantId, InventoryStockItem.StockStatus status);

    @Query("""
        SELECT i FROM InventoryStockItem i
        JOIN i.product p
        JOIN i.store s
        WHERE i.tenant.id = :tenantId
        AND (:storeId IS NULL OR s.id = :storeId)
        AND (:status IS NULL OR i.status = :status)
        AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
             OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY p.name
        """)
    Page<InventoryStockItem> search(
        @Param("tenantId") UUID tenantId,
        @Param("storeId") UUID storeId,
        @Param("status") InventoryStockItem.StockStatus status,
        @Param("search") String search,
        Pageable pageable
    );

    @Query("""
        SELECT COUNT(i), COALESCE(SUM(i.quantityOnHand), 0),
               COALESCE(SUM(i.quantityOnHand * i.unitCost), 0)
        FROM InventoryStockItem i
        WHERE i.tenant.id = :tenantId
        """)
    Object[] summarise(@Param("tenantId") UUID tenantId);

    @Query("""
        SELECT COALESCE(SUM(i.quantityAvailable), 0)
        FROM InventoryStockItem i
        WHERE i.tenant.id = :tenantId
        AND i.product.id = :productId
        """)
    Integer sumAvailableByTenantIdAndProductId(
        @Param("tenantId") UUID tenantId,
        @Param("productId") UUID productId
    );
}
