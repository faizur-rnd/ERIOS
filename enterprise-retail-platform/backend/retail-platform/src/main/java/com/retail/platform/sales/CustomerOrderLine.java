package com.retail.platform.sales;

import com.retail.platform.catalog.Product;
import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "customer_order_lines", indexes = {
    @Index(name = "idx_customer_order_lines_order", columnList = "order_id"),
    @Index(name = "idx_customer_order_lines_tenant", columnList = "tenant_id")
})
@Getter
@Setter
public class CustomerOrderLine extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    @Size(max = 100)
    @Column(name = "sku", length = 100)
    private String sku;

    @Size(max = 255)
    @Column(name = "product_name", length = 255)
    private String productName;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 4)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal lineTotal = BigDecimal.ZERO;
}
