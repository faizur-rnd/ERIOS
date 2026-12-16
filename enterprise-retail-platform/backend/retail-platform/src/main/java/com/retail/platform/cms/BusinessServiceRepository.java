package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BusinessServiceRepository extends JpaRepository<BusinessServiceEntity, UUID> {
    List<BusinessServiceEntity> findByBusinessIdOrderByDisplayOrderAsc(UUID businessId);
    void deleteByBusinessId(UUID businessId);
}
