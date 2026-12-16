package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BusinessCapabilityRepository extends JpaRepository<BusinessCapability, UUID> {
    List<BusinessCapability> findByBusinessIdOrderByDisplayOrderAsc(UUID businessId);
    void deleteByBusinessId(UUID businessId);
}
