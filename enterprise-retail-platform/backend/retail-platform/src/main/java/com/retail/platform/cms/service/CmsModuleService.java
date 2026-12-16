package com.retail.platform.cms.service;

import com.retail.platform.cms.CmsModule;
import com.retail.platform.cms.CmsModuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CmsModuleService {

    private final CmsModuleRepository moduleRepository;
    private final AuditService auditService;
    private final CmsEventService cmsEventService;

    public List<CmsModule> listAll() {
        return moduleRepository.findAllByOrderByDisplayOrderAsc();
    }

    public List<String> listEnabledKeys() {
        return moduleRepository.findByIsEnabledTrueOrderByDisplayOrderAsc()
            .stream()
            .map(CmsModule::getModuleKey)
            .toList();
    }

    public CmsModule getById(UUID id) {
        return moduleRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("CMS module not found: " + id));
    }

    @Transactional
    public CmsModule toggleModule(UUID id, boolean enabled, Authentication auth) {
        CmsModule module = getById(id);
        if (Boolean.TRUE.equals(module.getIsCore()) && !enabled) {
            throw new IllegalStateException("Core module '" + module.getModuleKey() + "' cannot be disabled");
        }
        module.setIsEnabled(enabled);
        CmsModule saved = moduleRepository.save(module);
        auditService.log(auth, enabled ? "ENABLE_MODULE" : "DISABLE_MODULE", "CMS_MODULE", saved.getId(),
            Map.of("moduleKey", saved.getModuleKey(), "isEnabled", enabled));
        cmsEventService.publishContentUpdate("CMS_MODULE", saved.getId(), enabled ? "MODULE_ENABLED" : "MODULE_DISABLED");
        return saved;
    }

    @Transactional
    public CmsModule updateModule(UUID id, CmsModule payload, Authentication auth) {
        CmsModule existing = getById(id);
        existing.setModuleNameEn(payload.getModuleNameEn());
        existing.setModuleNameAr(payload.getModuleNameAr());
        existing.setDescriptionEn(payload.getDescriptionEn());
        existing.setDescriptionAr(payload.getDescriptionAr());
        existing.setRoutePath(payload.getRoutePath());
        existing.setRequiredRole(payload.getRequiredRole());
        if (payload.getDisplayOrder() != null) {
            existing.setDisplayOrder(payload.getDisplayOrder());
        }
        if (payload.getIsEnabled() != null) {
            if (Boolean.TRUE.equals(existing.getIsCore()) && !payload.getIsEnabled()) {
                throw new IllegalStateException("Core module '" + existing.getModuleKey() + "' cannot be disabled");
            }
            existing.setIsEnabled(payload.getIsEnabled());
        }
        CmsModule saved = moduleRepository.save(existing);
        auditService.log(auth, "UPDATE_MODULE", "CMS_MODULE", saved.getId(),
            Map.of("moduleKey", saved.getModuleKey()));
        return saved;
    }

    @Transactional
    public CmsModule createModule(CmsModule payload, Authentication auth) {
        if (moduleRepository.existsByModuleKey(payload.getModuleKey())) {
            throw new IllegalArgumentException("Module key already exists: " + payload.getModuleKey());
        }
        payload.setIsCore(false);
        if (payload.getIsEnabled() == null) payload.setIsEnabled(true);
        if (payload.getDisplayOrder() == null) {
            payload.setDisplayOrder(moduleRepository.findAll().size() + 1);
        }
        CmsModule saved = moduleRepository.save(payload);
        auditService.log(auth, "CREATE_MODULE", "CMS_MODULE", saved.getId(),
            Map.of("moduleKey", saved.getModuleKey()));
        return saved;
    }

    @Transactional
    public void deleteModule(UUID id, Authentication auth) {
        CmsModule existing = getById(id);
        if (Boolean.TRUE.equals(existing.getIsCore())) {
            throw new IllegalStateException("Core module '" + existing.getModuleKey() + "' cannot be deleted");
        }
        moduleRepository.delete(existing);
        auditService.log(auth, "DELETE_MODULE", "CMS_MODULE", id,
            Map.of("moduleKey", existing.getModuleKey()));
    }
}
