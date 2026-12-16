package com.retail.platform.identity;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.stores.Store;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "user_store_assignments", indexes = {
    @Index(name = "idx_user_store_assignments_user", columnList = "user_id"),
    @Index(name = "idx_user_store_assignments_store", columnList = "store_id"),
    @Index(name = "idx_user_store_assignments_active", columnList = "user_id, store_id, active")
})
@Getter
@Setter
public class UserStoreAssignment extends BaseEntity {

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
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotNull
    @Column(name = "role_code", nullable = false, length = 50)
    private String roleCode;

    @NotNull
    @Column(name = "valid_from", nullable = false)
    private Instant validFrom = Instant.now();

    @Column(name = "valid_to")
    private Instant validTo;

    @NotNull
    @Column(name = "active", nullable = false)
    private Boolean active = true;

    @NotNull
    @Column(name = "is_default", nullable = false)
    private Boolean isDefault = false;

    @NotNull
    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt = Instant.now();
}