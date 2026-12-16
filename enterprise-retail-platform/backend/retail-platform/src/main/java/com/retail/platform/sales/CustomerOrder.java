package com.retail.platform.sales;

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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer_orders", indexes = {
    @Index(name = "idx_customer_orders_tenant", columnList = "tenant_id"),
    @Index(name = "idx_customer_orders_store", columnList = "store_id"),
    @Index(name = "idx_customer_orders_status", columnList = "tenant_id, status"),
    @Index(name = "idx_customer_orders_placed", columnList = "placed_at")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_customer_orders_tenant_number", columnNames = {"tenant_id", "order_number"})
})
@Getter
@Setter
public class CustomerOrder extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne
    @JoinColumn(name = "store_id")
    private Store store;

    @NotBlank
    @Size(max = 50)
    @Column(name = "order_number", nullable = false, length = 50)
    private String orderNumber;

    @Column(name = "customer_user_id")
    private UUID customerUserId;

    @Size(max = 255)
    @Column(name = "customer_email", length = 255)
    private String customerEmail;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 30)
    private Channel channel = Channel.WEB;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Size(max = 3)
    @Column(name = "currency_code", length = 3)
    private String currencyCode = "USD";

    @Column(name = "subtotal", nullable = false, precision = 15, scale = 4)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "tax_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal taxTotal = BigDecimal.ZERO;

    @Column(name = "shipping_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal shippingTotal = BigDecimal.ZERO;

    @Column(name = "discount_total", nullable = false, precision = 15, scale = 4)
    private BigDecimal discountTotal = BigDecimal.ZERO;

    @Column(name = "total", nullable = false, precision = 15, scale = 4)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "placed_at", nullable = false)
    private Instant placedAt = Instant.now();

    public enum Channel {
        WEB, STORE, MOBILE, MARKETPLACE, PHONE
    }

    public enum OrderStatus {
        PENDING, PAID, FULFILLED, CANCELLED, REFUNDED
    }
}
