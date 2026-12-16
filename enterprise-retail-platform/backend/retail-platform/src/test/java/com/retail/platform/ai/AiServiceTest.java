package com.retail.platform.ai;

import com.retail.platform.analytics.AnalyticsService;
import com.retail.platform.knowledge.KnowledgeService;
import com.retail.platform.tenancy.Tenant;
import com.retail.platform.tenancy.TenantContext;
import com.retail.platform.tenancy.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock
    private AiConversationRepository conversationRepository;
    @Mock
    private AiMessageRepository messageRepository;
    @Mock
    private TenantRepository tenantRepository;
    @Mock
    private KnowledgeService knowledgeService;
    @Mock
    private AnalyticsService analyticsService;

    private AiService aiService;
    private UUID tenantId;

    @BeforeEach
    void setUp() {
        aiService = new AiService(conversationRepository, messageRepository, tenantRepository,
            knowledgeService, analyticsService);
        tenantId = UUID.randomUUID();
        TenantContext.setCurrentTenantId(tenantId.toString());
        TenantContext.setCurrentUserId(UUID.randomUUID().toString());

        Tenant tenant = new Tenant();
        tenant.setId(tenantId);
        when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(tenant));
        when(conversationRepository.save(any(AiConversation.class))).thenAnswer(invocation -> {
            AiConversation conversation = invocation.getArgument(0);
            if (conversation.getId() == null) {
                conversation.setId(UUID.randomUUID());
            }
            return conversation;
        });
        when(messageRepository.save(any(AiMessage.class))).thenAnswer(invocation -> {
            AiMessage message = invocation.getArgument(0);
            if (message.getId() == null) {
                message.setId(UUID.randomUUID());
            }
            return message;
        });
        when(analyticsService.dashboard()).thenReturn(Map.of(
            "totalRevenue", new BigDecimal("1000.00"),
            "totalOrders", 10,
            "averageOrderValue", new BigDecimal("100.00"),
            "activeStores", 2,
            "lowStockItems", 1,
            "pendingPurchaseOrders", 3));
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("query without knowledge matches stays ungrounded with low confidence")
    void queryWithoutKnowledgeFallback() {
        when(knowledgeService.search("unknown topic")).thenReturn(List.of());

        AiService.QueryRequest request = new AiService.QueryRequest();
        request.setQuery("unknown topic");
        AiService.QueryResult result = aiService.query(request);

        assertThat(result.isGrounded()).isFalse();
        assertThat(result.getCitations()).isEmpty();
        assertThat(result.getConfidence()).isEqualByComparingTo(new BigDecimal("0.4000"));
        assertThat(result.getConversationId()).isNotNull();
        assertThat(result.getAnswer()).contains("could not find published knowledge");
    }

    @Test
    @DisplayName("query with two knowledge matches produces citations and grounded answer")
    void queryWithKnowledgeMatches() {
        KnowledgeService.DocumentDto first = new KnowledgeService.DocumentDto();
        first.setId(UUID.randomUUID());
        first.setTitle("Inventory Reorder Policy");
        first.setCategory("OPERATIONS");
        first.setContent("Reorder when available stock falls below the reorder point.");
        KnowledgeService.DocumentDto second = new KnowledgeService.DocumentDto();
        second.setId(UUID.randomUUID());
        second.setTitle("Supplier Escalation Runbook");
        second.setCategory("PROCUREMENT");
        second.setContent("Escalate blocked suppliers to the category manager.");
        when(knowledgeService.search("reorder policy")).thenReturn(List.of(first, second));

        AiService.QueryRequest request = new AiService.QueryRequest();
        request.setQuery("reorder policy");
        AiService.QueryResult result = aiService.query(request);

        assertThat(result.isGrounded()).isTrue();
        assertThat(result.getCitations()).hasSize(2);
        assertThat(result.getConfidence()).isEqualByComparingTo(new BigDecimal("0.8000"));
        assertThat(result.getAnswer()).contains("Inventory Reorder Policy");
        assertThat(result.getAnswer()).contains("Supplier Escalation Runbook");

        ArgumentCaptor<AiMessage> captor = ArgumentCaptor.forClass(AiMessage.class);
        org.mockito.Mockito.verify(messageRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        AiMessage assistantMessage = captor.getAllValues().get(1);
        assertThat(assistantMessage.getRole()).isEqualTo(AiMessage.Role.ASSISTANT);
        assertThat(assistantMessage.getCitations()).hasSize(2);
    }
}
