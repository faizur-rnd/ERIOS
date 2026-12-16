package com.retail.platform.cms.service;

import com.retail.platform.cms.CmsAuditLog;
import com.retail.platform.cms.CmsAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service("cmsAuditService")
@RequiredArgsConstructor
public class AuditService {

    private final CmsAuditLogRepository auditLogRepository;

    public void log(Authentication auth, String action, String entityType, UUID entityId, Map<String, Object> details) {
        CmsAuditLog entry = new CmsAuditLog();
        entry.setActorName(auth != null ? auth.getName() : "system");
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details != null ? details : Map.of());
        auditLogRepository.save(entry);
    }
}
