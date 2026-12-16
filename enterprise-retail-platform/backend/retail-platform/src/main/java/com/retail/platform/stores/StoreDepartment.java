package com.retail.platform.stores;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.organization.Department;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.Map;

@Entity
@Table(name = "store_departments", indexes = {
    @Index(name = "idx_store_departments_store", columnList = "store_id"),
    @Index(name = "idx_store_departments_department", columnList = "department_id"),
    @Index(name = "idx_store_departments_active", columnList = "store_id, is_active")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_store_departments_store_dept", columnNames = {"store_id", "department_id"})
})
@Getter
@Setter
public class StoreDepartment extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "is_primary", nullable = false)
    private Boolean isPrimary = false;

    @Column(name = "floor_area_sqm", precision = 10, scale = 2)
    private BigDecimal floorAreaSqm;

    @Column(name = "capacity")
    private Integer capacity;

    @Column(name = "manager_id")
    private java.util.UUID managerId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> settings = Map.of();
}