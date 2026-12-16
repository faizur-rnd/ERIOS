package com.retail.platform.procurement;

import com.retail.platform.catalog.Product;
import com.retail.platform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "purchase_order_lines", indexes = {
    @Index(name = "idx_purchase_order_lines_order", columnList = "purchase_order_id")
})
@Getter
@Setter
public class PurchaseOrderLine extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    @Size(max = 100)
    @Column(name = "sku", length = 100)
    private String sku;

    @Size(max = 255)
    @Column(name = "product_name", length = 255)
    private String productName;

    @Column(name = "quantity_ordered", nullable = false)
    private Integer quantityOrdered = 0;

    @Column(name = "quantity_received", nullable = false)
    private Integer quantityReceived = 0;

    @Column(name = "unit_cost", nullable = false, precision = 15, scale = 4)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal lineTotal = BigDecimal.ZERO;
}
