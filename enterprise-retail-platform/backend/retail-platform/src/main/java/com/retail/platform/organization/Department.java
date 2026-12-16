package com.retail.platform.organization;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.stores.Store;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "departments", indexes = {
    @Index(name = "idx_departments_tenant", columnList = "tenant_id"),
    @Index(name = "idx_departments_store", columnList = "store_id"),
    @Index(name = "idx_departments_active", columnList = "tenant_id, is_active")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_departments_tenant_code", columnNames = {"tenant_id", "code"})
})
@Getter
@Setter
public class Department extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne
    @JoinColumn(name = "store_id")
    private Store store;

    @NotBlank
    @Size(max = 50)
    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 500)
    @Column(name = "description", length = 500)
    private String description;

    @Size(max = 50)
    @Column(name = "department_type", length = 50)
    private String departmentType; // 'SALES', 'WAREHOUSE', 'OFFICE', 'CUSTOMER_SERVICE', 'MANAGEMENT', etc.

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> settings = Map.of();

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "display_order")
    private Integer displayOrder = 0;
}