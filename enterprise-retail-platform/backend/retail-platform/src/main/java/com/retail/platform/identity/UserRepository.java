package com.retail.platform.identity;

import com.retail.platform.organization.Country;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.Region;
import com.retail.platform.stores.Store;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByExternalId(String externalId);

    List<User> findAllByExternalId(String externalId);

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    List<User> findByExternalIdIn(List<String> externalIds);

    @Query("SELECT u FROM User u WHERE u.email = :email AND u.status = 'ACTIVE'")
    Optional<User> findActiveByEmail(@Param("email") String email);

    @Query("SELECT u FROM User u WHERE u.tenant.id = :tenantId")
    Page<User> findByTenantId(@Param("tenantId") UUID tenantId, Pageable pageable);

    boolean existsByExternalId(String externalId);

    // Methods needed by AuthorizationService
    @Query("SELECT a FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.store.id = :storeId AND a.active = true")
    Optional<UserStoreAssignment> findActiveStoreAssignment(@Param("userId") UUID userId, @Param("storeId") UUID storeId);

    @Query("SELECT COUNT(a) > 0 FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.store.id = :storeId AND a.active = true AND (a.validTo IS NULL OR a.validTo > CURRENT_TIMESTAMP)")
    boolean isUserAssignedToStore(@Param("userId") UUID userId, @Param("storeId") UUID storeId);

    @Query("SELECT COUNT(a) > 0 FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.store.region.id = :regionId AND a.active = true AND (a.validTo IS NULL OR a.validTo > CURRENT_TIMESTAMP)")
    boolean isUserAssignedToRegion(@Param("userId") UUID userId, @Param("regionId") UUID regionId);

    @Query("SELECT COUNT(a) > 0 FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.store.region.country.id = :countryId AND a.active = true AND (a.validTo IS NULL OR a.validTo > CURRENT_TIMESTAMP)")
    boolean isUserAssignedToCountry(@Param("userId") UUID userId, @Param("countryId") UUID countryId);

    @Query("SELECT COUNT(a) > 0 FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.store.legalEntity.id = :legalEntityId AND a.active = true AND (a.validTo IS NULL OR a.validTo > CURRENT_TIMESTAMP)")
    boolean isUserAssignedToLegalEntity(@Param("userId") UUID userId, @Param("legalEntityId") UUID legalEntityId);

    @Query("SELECT DISTINCT a.store.id FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.active = true AND (a.validTo IS NULL OR a.validTo > CURRENT_TIMESTAMP)")
    List<UUID> getUserStoreAssignments(@Param("userId") UUID userId);

    @Query("SELECT DISTINCT a.store.region.id FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.store.region IS NOT NULL AND a.active = true AND (a.validTo IS NULL OR a.validTo > CURRENT_TIMESTAMP)")
    List<UUID> getUserRegionAssignments(@Param("userId") UUID userId);

    @Query("SELECT DISTINCT a.store.region.country.id FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.store.region IS NOT NULL AND a.store.region.country IS NOT NULL AND a.active = true AND (a.validTo IS NULL OR a.validTo > CURRENT_TIMESTAMP)")
    List<UUID> getUserCountryAssignments(@Param("userId") UUID userId);

    @Query("SELECT DISTINCT a.store.legalEntity.id FROM UserStoreAssignment a WHERE a.user.id = :userId AND a.store.legalEntity IS NOT NULL AND a.active = true AND (a.validTo IS NULL OR a.validTo > CURRENT_TIMESTAMP)")
    List<UUID> getUserLegalEntityAssignments(@Param("userId") UUID userId);

    @Query("SELECT s.id FROM Store s WHERE s.region.id = :regionId AND s.status = 'ACTIVE'")
    List<UUID> getStoresInRegion(@Param("regionId") UUID regionId);

    @Query("SELECT s.id FROM Store s WHERE s.region.country.id = :countryId AND s.status = 'ACTIVE'")
    List<UUID> getStoresInCountry(@Param("countryId") UUID countryId);

    @Query("SELECT s.id FROM Store s WHERE s.legalEntity.id = :legalEntityId AND s.status = 'ACTIVE'")
    List<UUID> getStoresInLegalEntity(@Param("legalEntityId") UUID legalEntityId);

    @Query("SELECT s.id FROM Store s WHERE s.tenant.id = :tenantId AND s.status = 'ACTIVE'")
    List<UUID> getAllStoresInTenant(@Param("tenantId") UUID tenantId);

    @Query("SELECT s FROM Store s WHERE s.id = :storeId")
    Optional<Store> getStoreById(@Param("storeId") UUID storeId);
}