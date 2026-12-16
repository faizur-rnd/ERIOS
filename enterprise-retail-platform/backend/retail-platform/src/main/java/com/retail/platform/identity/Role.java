package com.retail.platform.identity;

import com.retail.platform.common.BaseEntity;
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

@Entity
@Table(name = "roles", indexes = {
    @Index(name = "idx_roles_tenant", columnList = "tenant_id"),
    @Index(name = "idx_roles_code", columnList = "code"),
    @Index(name = "idx_roles_system", columnList = "is_system")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_roles_tenant_code", columnNames = {"tenant_id", "code"})
})
@Getter
@Setter
public class Role extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotBlank
    @Size(max = 50)
    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 1000)
    @Column(name = "description", length = 1000)
    private String description;

    @NotNull
    @Column(name = "is_system", nullable = false)
    private Boolean isSystem = false;
}