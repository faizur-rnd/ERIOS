package com.retail.platform.suppliers;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "suppliers", indexes = {
    @Index(name = "idx_suppliers_tenant", columnList = "tenant_id"),
    @Index(name = "idx_suppliers_status", columnList = "tenant_id, status"),
    @Index(name = "idx_suppliers_category", columnList = "category")
})
@Getter
@Setter
public class Supplier extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne
    @JoinColumn(name = "legal_entity_id")
    private LegalEntity legalEntity;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 100)
    @Column(name = "code", length = 100)
    private String code;

    @Size(max = 100)
    @Column(name = "category", length = 100)
    private String category;

    @Size(max = 255)
    @Column(name = "contact_name", length = 255)
    private String contactName;

    @Size(max = 255)
    @Column(name = "contact_email", length = 255)
    private String contactEmail;

    @Size(max = 50)
    @Column(name = "contact_phone", length = 50)
    private String contactPhone;

    @Column(name = "lead_time_days")
    private Integer leadTimeDays = 7;

    @Column(name = "rating", precision = 3, scale = 2)
    private BigDecimal rating = BigDecimal.ZERO;

    @Column(name = "min_order_value", precision = 15, scale = 4)
    private BigDecimal minOrderValue = BigDecimal.ZERO;

    @Size(max = 3)
    @Column(name = "currency_code", length = 3)
    private String currencyCode = "USD";

    @Column(name = "on_time_rate", precision = 5, scale = 2)
    private BigDecimal onTimeRate = BigDecimal.ZERO;

    @Column(name = "total_orders")
    private Integer totalOrders = 0;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SupplierStatus status = SupplierStatus.ACTIVE;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    public enum SupplierStatus {
        ACTIVE, INACTIVE, REVIEW, BLOCKED
    }
}
