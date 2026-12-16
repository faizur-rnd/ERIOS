package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BusinessBrandRepository extends JpaRepository<BusinessBrand, BusinessBrand.BusinessBrandId> {
    List<BusinessBrand> findByBusinessIdOrderByDisplayOrderAsc(UUID businessId);
    List<BusinessBrand> findByBrandId(UUID brandId);
    void deleteByBusinessId(UUID businessId);
    void deleteByBrandId(UUID brandId);
}
