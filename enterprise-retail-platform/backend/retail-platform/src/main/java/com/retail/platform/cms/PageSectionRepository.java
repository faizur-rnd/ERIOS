package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PageSectionRepository extends JpaRepository<PageSection, UUID> {
    List<PageSection> findByPageIdAndIsVisibleTrueOrderByDisplayOrderAsc(UUID pageId);
    List<PageSection> findByPageIdOrderByDisplayOrderAsc(UUID pageId);
}
