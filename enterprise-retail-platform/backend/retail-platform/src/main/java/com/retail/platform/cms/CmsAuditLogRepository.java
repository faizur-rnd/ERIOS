package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface CmsAuditLogRepository extends JpaRepository<CmsAuditLog, UUID> {
    List<CmsAuditLog> findTop100ByOrderByCreatedAtDesc();
}
