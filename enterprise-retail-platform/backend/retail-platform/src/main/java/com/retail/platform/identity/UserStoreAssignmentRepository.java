package com.retail.platform.identity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserStoreAssignmentRepository extends JpaRepository<UserStoreAssignment, UUID> {

    List<UserStoreAssignment> findByStoreId(UUID storeId);

    List<UserStoreAssignment> findByUserId(UUID userId);

    Optional<UserStoreAssignment> findByStoreIdAndUserIdAndActiveTrue(UUID storeId, UUID userId);

    @Query("SELECT a FROM UserStoreAssignment a WHERE a.store.id = :storeId AND a.active = true")
    List<UserStoreAssignment> findActiveByStoreId(@Param("storeId") UUID storeId);

    @Query("SELECT a FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.active = true")
    List<UserStoreAssignment> findActiveByUserId(@Param("userId") UUID userId);

    List<UserStoreAssignment> findByUserIdAndStoreId(UUID userId, UUID storeId);

    @Query("SELECT a FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.tenant.id = :tenantId")
    List<UserStoreAssignment> findByUserIdAndTenantId(@Param("userId") UUID userId, @Param("tenantId") UUID tenantId);
}