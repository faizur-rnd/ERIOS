package com.retail.platform.ai;

import com.retail.platform.analytics.AnalyticsService;
import com.retail.platform.knowledge.KnowledgeService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiService {

    private static final int SNIPPET_LENGTH = 320;

    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;
    private final TenantRepository tenantRepository;
    private final KnowledgeService knowledgeService;
    private final AnalyticsService analyticsService;

    public Map<String, Object> status() {
        UUID tenantId = requireTenantId();
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("enabled", true);
        status.put("model", "grounded-retrieval");
        status.put("groundingSource", "knowledge_documents");
        status.put("knowledge", knowledgeService.summary());
        status.put("capabilities", List.of(
            "operational_analytics", "knowledge_retrieval", "citations", "conversation_history"));
        status.put("tenantId", tenantId);
        return status;
    }

    public Page<ConversationDto> listConversations(Pageable pageable) {
        UUID tenantId = requireTenantId();
        UUID userId = TenantContext.getCurrentUserIdAsUuid();
        Page<AiConversation> page = userId == null
            ? conversationRepository.findByTenantIdOrderByUpdatedAtDesc(tenantId, pageable)
            : conversationRepository.findByTenantIdAndUserIdOrderByUpdatedAtDesc(tenantId, userId, pageable);
        return page.map(this::toConversationDto);
    }

    public List<MessageDto> messages(UUID conversationId) {
        UUID tenantId = requireTenantId();
        conversationRepository.findByIdAndTenantId(conversationId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Conversation not found: " + conversationId));
        return messageRepository.findByConversationIdAndTenantIdOrderByCreatedAtAsc(conversationId, tenantId)
            .stream().map(this::toMessageDto).toList();
    }

    @Transactional
    public QueryResult query(QueryRequest request) {
        UUID tenantId = requireTenantId();
        String question = request.getQuery() == null ? "" : request.getQuery().trim();
        if (question.isEmpty()) {
            throw new IllegalArgumentException("Query is required");
        }

        AiConversation conversation = resolveConversation(request.getConversationId(), tenantId,
            request.getStoreId(), question);

        AiMessage userMessage = new AiMessage();
        userMessage.setConversation(conversation);
        userMessage.setTenant(conversation.getTenant());
        userMessage.setRole(AiMessage.Role.USER);
        userMessage.setContent(question);
        messageRepository.save(userMessage);

        List<KnowledgeService.DocumentDto> documents = knowledgeService.search(question);
        Map<String, Object> operationalSnapshot = analyticsService.dashboard();

        List<Map<String, Object>> citations = new ArrayList<>();
        StringBuilder answer = new StringBuilder();
        if (documents.isEmpty()) {
            answer.append("I could not find published knowledge documents matching this question. ");
            answer.append("Here is the current operational snapshot to help: ");
        } else {
            answer.append("Based on ").append(documents.size())
                .append(" published knowledge document(s):\n");
            for (KnowledgeService.DocumentDto document : documents) {
                Map<String, Object> citation = new LinkedHashMap<>();
                citation.put("id", document.getId());
                citation.put("title", document.getTitle());
                citation.put("category", document.getCategory());
                citations.add(citation);
                answer.append("- ").append(document.getTitle()).append(": ")
                    .append(snippet(document.getContent())).append("\n");
            }
            answer.append("\nOperational snapshot: ");
        }
        answer.append(describeSnapshot(operationalSnapshot));

        BigDecimal confidence = confidenceFor(documents.size());

        AiMessage assistantMessage = new AiMessage();
        assistantMessage.setConversation(conversation);
        assistantMessage.setTenant(conversation.getTenant());
        assistantMessage.setRole(AiMessage.Role.ASSISTANT);
        assistantMessage.setContent(answer.toString());
        assistantMessage.setCitations(citations);
        assistantMessage.setConfidence(confidence);
        messageRepository.save(assistantMessage);

        conversation.setTitle(question.length() > 100 ? question.substring(0, 100) : question);
        conversationRepository.save(conversation);

        log.info("Answered AI query for tenant {} grounded on {} document(s)", tenantId, documents.size());

        QueryResult result = new QueryResult();
        result.setConversationId(conversation.getId());
        result.setMessageId(assistantMessage.getId());
        result.setAnswer(assistantMessage.getContent());
        result.setCitations(citations);
        result.setConfidence(confidence);
        result.setGrounded(!documents.isEmpty());
        result.setOperationalSnapshot(operationalSnapshot);
        return result;
    }

    private AiConversation resolveConversation(UUID conversationId, UUID tenantId, UUID storeId, String question) {
        if (conversationId != null) {
            return conversationRepository.findByIdAndTenantId(conversationId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found: " + conversationId));
        }
        Tenant tenant = tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
        AiConversation conversation = new AiConversation();
        conversation.setTenant(tenant);
        conversation.setUserId(TenantContext.getCurrentUserIdAsUuid());
        conversation.setStoreId(storeId);
        conversation.setTitle(question.length() > 100 ? question.substring(0, 100) : question);
        return conversationRepository.save(conversation);
    }

    private String snippet(String content) {
        if (content == null || content.isBlank()) {
            return "(no content)";
        }
        String normalized = content.replaceAll("\\s+", " ").trim();
        return normalized.length() > SNIPPET_LENGTH
            ? normalized.substring(0, SNIPPET_LENGTH) + "..."
            : normalized;
    }

    private String describeSnapshot(Map<String, Object> snapshot) {
        return "Revenue (30d) " + snapshot.get("totalRevenue")
            + ", orders " + snapshot.get("totalOrders")
            + ", average order value " + snapshot.get("averageOrderValue")
            + ", active stores " + snapshot.get("activeStores")
            + ", low-stock items " + snapshot.get("lowStockItems")
            + ", pending purchase orders " + snapshot.get("pendingPurchaseOrders") + ".";
    }

    private BigDecimal confidenceFor(int documentCount) {
        double value = documentCount >= 3 ? 0.90 : documentCount == 2 ? 0.80 : documentCount == 1 ? 0.70 : 0.40;
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP);
    }

    private ConversationDto toConversationDto(AiConversation c) {
        ConversationDto dto = new ConversationDto();
        dto.setId(c.getId());
        dto.setTitle(c.getTitle());
        dto.setUserId(c.getUserId());
        dto.setStoreId(c.getStoreId());
        dto.setCreatedAt(c.getCreatedAt());
        dto.setUpdatedAt(c.getUpdatedAt());
        return dto;
    }

    private MessageDto toMessageDto(AiMessage m) {
        MessageDto dto = new MessageDto();
        dto.setId(m.getId());
        dto.setRole(m.getRole() != null ? m.getRole().name() : null);
        dto.setContent(m.getContent());
        dto.setCitations(m.getCitations());
        dto.setConfidence(m.getConfidence());
        dto.setCreatedAt(m.getCreatedAt());
        return dto;
    }

    private UUID requireTenantId() {
        UUID tenantId = TenantContext.getCurrentTenantIdAsUuid();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context available");
        }
        return tenantId;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class QueryRequest {
        private String query;
        private UUID conversationId;
        private UUID storeId;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class QueryResult {
        private UUID conversationId;
        private UUID messageId;
        private String answer;
        private List<Map<String, Object>> citations;
        private BigDecimal confidence;
        private boolean grounded;
        private Map<String, Object> operationalSnapshot;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class ConversationDto {
        private UUID id;
        private String title;
        private UUID userId;
        private UUID storeId;
        private java.time.Instant createdAt;
        private java.time.Instant updatedAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class MessageDto {
        private UUID id;
        private String role;
        private String content;
        private List<Map<String, Object>> citations;
        private BigDecimal confidence;
        private java.time.Instant createdAt;
    }
}
