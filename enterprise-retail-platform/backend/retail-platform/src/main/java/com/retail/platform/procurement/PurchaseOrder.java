package com.retail.platform.procurement;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.stores.Store;
import com.retail.platform.suppliers.Supplier;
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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "purchase_orders", indexes = {
    @Index(name = "idx_purchase_orders_tenant", columnList = "tenant_id"),
    @Index(name = "idx_purchase_orders_store", columnList = "store_id"),
    @Index(name = "idx_purchase_orders_supplier", columnList = "supplier_id"),
    @Index(name = "idx_purchase_orders_status", columnList = "tenant_id, status")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_purchase_orders_tenant_number", columnNames = {"tenant_id", "po_number"})
})
@Getter
@Setter
public class PurchaseOrder extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @ManyToOne
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @NotBlank
    @Size(max = 50)
    @Column(name = "po_number", nullable = false, length = 50)
    private String poNumber;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PurchaseOrderStatus status = PurchaseOrderStatus.PENDING;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private Priority priority = Priority.NORMAL;

    @Size(max = 3)
    @Column(name = "currency_code", length = 3)
    private String currencyCode = "USD";

    @Column(name = "subtotal", nullable = false, precision = 15, scale = 4)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "tax_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal taxTotal = BigDecimal.ZERO;

    @Column(name = "total", nullable = false, precision = 15, scale = 4)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "expected_date")
    private LocalDate expectedDate;

    @Column(name = "ordered_at")
    private Instant orderedAt;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_by")
    private UUID createdBy;

    public enum PurchaseOrderStatus {
        DRAFT, PENDING, APPROVED, SHIPPED, DELIVERED, CANCELLED
    }

    public enum Priority {
        HIGH, NORMAL, LOW
    }
}
