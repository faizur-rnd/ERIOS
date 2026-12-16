package com.retail.platform.agents;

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
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "ai_agents", indexes = {
    @Index(name = "idx_ai_agents_tenant", columnList = "tenant_id")
})
@Getter
@Setter
public class Agent extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(name = "store_id")
    private UUID storeId;

    @NotBlank
    @Size(max = 100)
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @NotBlank
    @Size(max = 50)
    @Column(name = "agent_type", nullable = false, length = 50)
    private String agentType;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "autonomy_level", length = 20)
    private String autonomyLevel = "supervised";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "config", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> config = new LinkedHashMap<>();

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AgentStatus status = AgentStatus.INACTIVE;

    @Column(name = "last_run_at")
    private Instant lastRunAt;

    @Column(name = "last_run_status", length = 20)
    private String lastRunStatus;

    @Column(name = "run_count")
    private Long runCount = 0L;

    public enum AgentStatus {
        INACTIVE, ACTIVE, PAUSED, ERROR, DEPRECATED
    }
}
