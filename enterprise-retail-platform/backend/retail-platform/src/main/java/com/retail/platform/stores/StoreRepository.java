package com.retail.platform.stores;

import com.retail.platform.tenancy.Tenant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StoreRepository extends JpaRepository<Store, UUID>, JpaSpecificationExecutor<Store> {

    Optional<Store> findByTenantAndCode(Tenant tenant, String code);

    boolean existsByTenantAndCode(Tenant tenant, String code);

    List<Store> findByTenantId(UUID tenantId);

    List<Store> findByTenantIdAndStatus(UUID tenantId, Store.StoreStatus status);

    List<Store> findByRegionId(UUID regionId);

    List<Store> findByLegalEntityId(UUID legalEntityId);

    @Query("SELECT s FROM Store s WHERE s.managerUser.id = :managerId AND s.id IN :ids")
    Optional<Store> findFirstByIdInAndManagerUser_Id(@Param("managerId") UUID managerId, @Param("ids") List<UUID> ids);

    // For auto-selection
    @Query("SELECT s FROM Store s WHERE s.id IN :ids AND s.managerUser.id = :userId")
    Optional<Store> findFirstByManagerUser(@Param("userId") UUID userId, @Param("ids") List<UUID> ids);

    Page<Store> findByTenantId(UUID tenantId, Pageable pageable);

    Page<Store> findByTenantIdAndStatus(UUID tenantId, Store.StoreStatus status, Pageable pageable);

    // Existing methods - keep for compatibility
    Optional<Store> findByTenantIdAndCode(UUID tenantId, String code);

    @Query("SELECT s FROM Store s WHERE s.tenant.id = :tenantId AND s.status = 'ACTIVE' ORDER BY s.name")
    List<Store> findActiveByTenantId(@Param("tenantId") UUID tenantId);

    @Query("SELECT s FROM Store s WHERE s.legalEntity.id = :legalEntityId AND s.status = 'ACTIVE' ORDER BY s.name")
    List<Store> findActiveByLegalEntityId(@Param("legalEntityId") UUID legalEntityId);

    @Query("SELECT s FROM Store s WHERE s.region.id = :regionId AND s.status = 'ACTIVE' ORDER BY s.name")
    List<Store> findActiveByRegionId(@Param("regionId") UUID regionId);

    @Query("SELECT s FROM Store s WHERE s.managerUser.id = :managerUserId AND s.status = 'ACTIVE' ORDER BY s.name")
    List<Store> findActiveByManagerUserId(@Param("managerUserId") UUID managerUserId);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);

    long countByTenantId(UUID tenantId);

    long countByTenantIdAndStatus(UUID tenantId, Store.StoreStatus status);

    // Public store locator query
    @Query("""
        SELECT s FROM Store s
        WHERE s.status = 'ACTIVE'
        AND (:tenantId IS NULL OR s.tenant.id = :tenantId)
        AND (:countryCode IS NULL OR s.countryCode = :countryCode)
        AND (:city IS NULL OR LOWER(s.city) = LOWER(:city))
        AND (:storeType IS NULL OR s.storeType = :storeType)
        AND (:search IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.code) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (
            :latitude IS NULL OR :longitude IS NULL OR :radiusKm IS NULL
            OR (
                6371 * acos(
                    cos(radians(:latitude)) * cos(radians(s.latitude)) *
                    cos(radians(s.longitude) - radians(:longitude)) +
                    sin(radians(:latitude)) * sin(radians(s.latitude))
                )
            ) <= :radiusKm
        )
        ORDER BY
            CASE WHEN :latitude IS NOT NULL AND :longitude IS NOT NULL AND s.latitude IS NOT NULL AND s.longitude IS NOT NULL THEN
                6371 * acos(
                    cos(radians(:latitude)) * cos(radians(s.latitude)) *
                    cos(radians(s.longitude) - radians(:longitude)) +
                    sin(radians(:latitude)) * sin(radians(s.latitude))
                )
            ELSE 0 END ASC,
            s.name ASC
        """)
    Page<Store> findPublicStores(
        @Param("tenantId") UUID tenantId,
        @Param("countryCode") String countryCode,
        @Param("city") String city,
        @Param("storeType") String storeType,
        @Param("latitude") Double latitude,
        @Param("longitude") Double longitude,
        @Param("radiusKm") Double radiusKm,
        @Param("search") String search,
        Pageable pageable
    );
}