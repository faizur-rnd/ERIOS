package com.retail.platform.ai;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AiConversationRepository extends JpaRepository<AiConversation, UUID> {

    Page<AiConversation> findByTenantIdOrderByUpdatedAtDesc(UUID tenantId, Pageable pageable);

    Page<AiConversation> findByTenantIdAndUserIdOrderByUpdatedAtDesc(UUID tenantId, UUID userId, Pageable pageable);

    Optional<AiConversation> findByIdAndTenantId(UUID id, UUID tenantId);
}
