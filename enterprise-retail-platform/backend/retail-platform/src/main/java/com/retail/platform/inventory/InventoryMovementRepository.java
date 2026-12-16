package com.retail.platform.inventory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, UUID> {

    Page<InventoryMovement> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);

    Page<InventoryMovement> findByTenantIdAndStoreIdOrderByCreatedAtDesc(UUID tenantId, UUID storeId, Pageable pageable);
}
