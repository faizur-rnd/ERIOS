package com.retail.platform.inventory;

import com.retail.platform.catalog.Product;
import com.retail.platform.common.BaseEntity;
import com.retail.platform.stores.Store;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "inventory_stock_items", indexes = {
    @Index(name = "idx_inventory_stock_tenant", columnList = "tenant_id"),
    @Index(name = "idx_inventory_stock_store", columnList = "store_id"),
    @Index(name = "idx_inventory_stock_product", columnList = "product_id"),
    @Index(name = "idx_inventory_stock_status", columnList = "tenant_id, status")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_inventory_stock_tenant_store_product", columnNames = {"tenant_id", "store_id", "product_id"})
})
@Getter
@Setter
public class InventoryStockItem extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @NotNull
    @Column(name = "quantity_on_hand", nullable = false)
    private Integer quantityOnHand = 0;

    @NotNull
    @Column(name = "quantity_reserved", nullable = false)
    private Integer quantityReserved = 0;

    @NotNull
    @Column(name = "reorder_point", nullable = false)
    private Integer reorderPoint = 0;

    @NotNull
    @Column(name = "unit_cost", nullable = false, precision = 15, scale = 4)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @Column(name = "currency_code", length = 3)
    private String currencyCode = "USD";

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StockStatus status = StockStatus.HEALTHY;

    @Column(name = "updated_by")
    private UUID updatedBy;

    public int getAvailable() {
        return (quantityOnHand == null ? 0 : quantityOnHand) - (quantityReserved == null ? 0 : quantityReserved);
    }

    public StockStatus computeStatus() {
        int available = getAvailable();
        int reorder = reorderPoint == null ? 0 : reorderPoint;
        if (available <= 0) {
            return StockStatus.OUT_OF_STOCK;
        }
        if (reorder > 0 && available <= Math.max(1, reorder / 2)) {
            return StockStatus.CRITICAL;
        }
        if (reorder > 0 && available <= reorder) {
            return StockStatus.LOW;
        }
        return StockStatus.HEALTHY;
    }

    public enum StockStatus {
        HEALTHY, LOW, CRITICAL, OUT_OF_STOCK
    }
}
