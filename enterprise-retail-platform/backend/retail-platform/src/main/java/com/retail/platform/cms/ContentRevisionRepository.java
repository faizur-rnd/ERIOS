package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContentRevisionRepository extends JpaRepository<ContentRevision, UUID> {
    List<ContentRevision> findByEntityTypeAndEntityIdOrderByVersionNumberDesc(String entityType, UUID entityId);
    Optional<ContentRevision> findTopByEntityTypeAndEntityIdOrderByVersionNumberDesc(String entityType, UUID entityId);
}
