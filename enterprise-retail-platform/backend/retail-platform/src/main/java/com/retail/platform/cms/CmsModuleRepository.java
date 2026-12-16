package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CmsModuleRepository extends JpaRepository<CmsModule, UUID>, JpaSpecificationExecutor<CmsModule> {
    Optional<CmsModule> findByModuleKey(String moduleKey);
    List<CmsModule> findByIsEnabledTrueOrderByDisplayOrderAsc();
    List<CmsModule> findAllByOrderByDisplayOrderAsc();
    boolean existsByModuleKey(String moduleKey);
}
