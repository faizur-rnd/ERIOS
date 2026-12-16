package com.retail.platform.identity;

import com.retail.platform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "permissions", indexes = {
    @Index(name = "idx_permissions_code", columnList = "code"),
    @Index(name = "idx_permissions_category", columnList = "category"),
    @Index(name = "idx_permissions_resource", columnList = "resource"),
    @Index(name = "idx_permissions_system", columnList = "is_system")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_permissions_code", columnNames = {"code"})
})
@Getter
@Setter
public class Permission extends BaseEntity {

    @NotBlank
    @Size(max = 100)
    @Column(name = "code", nullable = false, unique = true, length = 100)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 1000)
    @Column(name = "description", length = 1000)
    private String description;

    @NotNull
    @Size(max = 50)
    @Column(name = "category", nullable = false, length = 50)
    private String category;

    @NotNull
    @Size(max = 50)
    @Column(name = "resource", nullable = false, length = 50)
    private String resource;

    @NotNull
    @Size(max = 50)
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    @NotNull
    @Column(name = "is_system", nullable = false)
    private Boolean isSystem = false;
}