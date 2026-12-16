package com.retail.platform.ai;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "ai_messages", indexes = {
    @Index(name = "idx_ai_messages_conversation", columnList = "conversation_id, created_at")
})
@Getter
@Setter
public class AiMessage extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "conversation_id", nullable = false)
    private AiConversation conversation;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @NotBlank
    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "citations", columnDefinition = "JSONB", nullable = false)
    private List<Map<String, Object>> citations = new ArrayList<>();

    @Column(name = "confidence", precision = 5, scale = 4)
    private BigDecimal confidence;

    public enum Role {
        USER, ASSISTANT, SYSTEM
    }
}
