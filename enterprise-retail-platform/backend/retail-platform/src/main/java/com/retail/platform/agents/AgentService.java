package com.retail.platform.agents;

import com.retail.platform.analytics.AnalyticsService;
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

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AgentService {

    private static final List<String> DEFAULT_AGENT_TYPES = List.of(
        "FORECASTING", "INVENTORY", "PROCUREMENT", "KNOWLEDGE", "ASSISTANT");

    private final AgentRepository agentRepository;
    private final AgentRunRepository agentRunRepository;
    private final TenantRepository tenantRepository;
    private final AnalyticsService analyticsService;

    @Transactional
    public Page<AgentDto> list(Pageable pageable) {
        UUID tenantId = requireTenantId();
        if (agentRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, Pageable.ofSize(1)).isEmpty()) {
            seedDefaults(tenantId);
        }
        return agentRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toDto);
    }

    @Transactional
    public AgentDto create(String name, String agentType, String description, UUID storeId) {
        UUID tenantId = requireTenantId();
        Agent agent = new Agent();
        agent.setTenant(requireTenant(tenantId));
        agent.setName(name);
        agent.setAgentType(agentType.toUpperCase());
        agent.setDescription(description);
        agent.setStoreId(storeId);
        agent.setStatus(Agent.AgentStatus.ACTIVE);
        agent.setConfig(new LinkedHashMap<>(Map.of("grounded", true, "autonomy", "supervised")));
        agent = agentRepository.save(agent);
        log.info("Created agent {} ({}) for tenant {}", agent.getName(), agent.getAgentType(), tenantId);
        return toDto(agent);
    }

    @Transactional
    public TriggerResult trigger(UUID agentId, String agentType, UUID storeId, Map<String, Object> payload) {
        UUID tenantId = requireTenantId();
        Agent agent = resolveAgent(tenantId, agentId, agentType);

        Instant startedAt = Instant.now();
        Map<String, Object> output = computeOutput(agent.getAgentType());
        Instant completedAt = Instant.now();

        AgentRun run = new AgentRun();
        run.setAgent(agent);
        run.setTenant(agent.getTenant());
        run.setStoreId(storeId != null ? storeId : agent.getStoreId());
        run.setTriggerType("MANUAL");
        run.setTriggerReference(agentType);
        run.setStatus(AgentRun.RunStatus.COMPLETED);
        run.setInputPayload(payload);
        run.setOutputPayload(output);
        run.setStartedAt(startedAt);
        run.setCompletedAt(completedAt);
        run.setDurationMs((int) Duration.between(startedAt, completedAt).toMillis());
        run = agentRunRepository.save(run);

        agent.setLastRunAt(completedAt);
        agent.setLastRunStatus(AgentRun.RunStatus.COMPLETED.name());
        agent.setRunCount((agent.getRunCount() == null ? 0 : agent.getRunCount()) + 1);
        if (agent.getStatus() == Agent.AgentStatus.INACTIVE) {
            agent.setStatus(Agent.AgentStatus.ACTIVE);
        }
        agentRepository.save(agent);

        log.info("Ran agent {} ({}) for tenant {}", agent.getId(), agent.getAgentType(), tenantId);

        TriggerResult result = new TriggerResult();
        result.setAgentId(agent.getId());
        result.setAgentType(agent.getAgentType());
        result.setRunId(run.getId());
        result.setStatus(run.getStatus().name());
        result.setOutput(output);
        return result;
    }

    public Map<String, Object> status(UUID agentId) {
        UUID tenantId = requireTenantId();
        Agent agent = agentRepository.findByIdAndTenantId(agentId, tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Agent not found: " + agentId));
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("agent", toDto(agent));
        status.put("recentRuns", agentRunRepository
            .findByTenantIdAndAgentIdOrderByCreatedAtDesc(tenantId, agentId, Pageable.ofSize(10))
            .stream().map(this::toRunDto).toList());
        return status;
    }

    public Page<RunDto> listRuns(Pageable pageable) {
        UUID tenantId = requireTenantId();
        return agentRunRepository.findByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(this::toRunDto);
    }

    public Map<String, Object> health() {
        UUID tenantId = requireTenantId();
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "operational");
        health.put("activeAgents", agentRepository.countByTenantIdAndStatus(tenantId, Agent.AgentStatus.ACTIVE));
        return health;
    }

    private void seedDefaults(UUID tenantId) {
        Tenant tenant = requireTenant(tenantId);
        for (String type : DEFAULT_AGENT_TYPES) {
            Agent agent = new Agent();
            agent.setTenant(tenant);
            agent.setName("Default " + type.toLowerCase() + " agent");
            agent.setAgentType(type);
            agent.setDescription("Seeded " + type + " agent for the tenant");
            agent.setAutonomyLevel("supervised");
            agent.setStatus(Agent.AgentStatus.ACTIVE);
            agent.setConfig(new LinkedHashMap<>(Map.of("grounded", true, "seeded", true)));
            agentRepository.save(agent);
        }
        log.info("Seeded {} default agents for tenant {}", DEFAULT_AGENT_TYPES.size(), tenantId);
    }

    private Agent resolveAgent(UUID tenantId, UUID agentId, String agentType) {
        if (agentId != null) {
            return agentRepository.findByIdAndTenantId(agentId, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("Agent not found: " + agentId));
        }
        if (agentType != null && !agentType.isBlank()) {
            return agentRepository.findFirstByTenantIdAndAgentTypeIgnoreCase(tenantId, agentType)
                .orElseGet(() -> {
                    Agent agent = new Agent();
                    agent.setTenant(requireTenant(tenantId));
                    agent.setName("Default " + agentType.toLowerCase() + " agent");
                    agent.setAgentType(agentType.toUpperCase());
                    agent.setStatus(Agent.AgentStatus.ACTIVE);
                    agent.setConfig(new LinkedHashMap<>(Map.of("grounded", true)));
                    return agentRepository.save(agent);
                });
        }
        throw new IllegalArgumentException("agentId or agentType is required");
    }

    private Map<String, Object> computeOutput(String agentType) {
        Map<String, Object> output = new LinkedHashMap<>();
        output.put("agentType", agentType);
        String type = agentType == null ? "" : agentType.toUpperCase();
        switch (type) {
            case "FORECASTING" -> output.put("data", analyticsService.salesOverview(null, null));
            case "INVENTORY" -> output.put("data", analyticsService.inventoryIntelligence());
            case "PROCUREMENT" -> output.put("data", analyticsService.procurementOverview());
            case "KNOWLEDGE", "ASSISTANT" -> output.put("data", analyticsService.executiveSummary());
            default -> output.put("data", analyticsService.dashboard());
        }
        output.put("generatedAt", Instant.now());
        return output;
    }

    private AgentDto toDto(Agent a) {
        AgentDto dto = new AgentDto();
        dto.setId(a.getId());
        dto.setName(a.getName());
        dto.setAgentType(a.getAgentType());
        dto.setDescription(a.getDescription());
        dto.setAutonomyLevel(a.getAutonomyLevel());
        dto.setStatus(a.getStatus() != null ? a.getStatus().name() : null);
        dto.setLastRunAt(a.getLastRunAt());
        dto.setLastRunStatus(a.getLastRunStatus());
        dto.setRunCount(a.getRunCount());
        dto.setCreatedAt(a.getCreatedAt());
        return dto;
    }

    private RunDto toRunDto(AgentRun r) {
        RunDto dto = new RunDto();
        dto.setId(r.getId());
        dto.setAgentId(r.getAgent() != null ? r.getAgent().getId() : null);
        dto.setAgentType(r.getAgent() != null ? r.getAgent().getAgentType() : null);
        dto.setStatus(r.getStatus() != null ? r.getStatus().name() : null);
        dto.setTriggerType(r.getTriggerType());
        dto.setOutput(r.getOutputPayload());
        dto.setDurationMs(r.getDurationMs());
        dto.setCreatedAt(r.getCreatedAt());
        return dto;
    }

    private Tenant requireTenant(UUID tenantId) {
        return tenantRepository.findById(tenantId)
            .orElseThrow(() -> new EntityNotFoundException("Tenant not found: " + tenantId));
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
    public static class AgentDto {
        private UUID id;
        private String name;
        private String agentType;
        private String description;
        private String autonomyLevel;
        private String status;
        private Instant lastRunAt;
        private String lastRunStatus;
        private Long runCount;
        private Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class RunDto {
        private UUID id;
        private UUID agentId;
        private String agentType;
        private String status;
        private String triggerType;
        private Map<String, Object> output;
        private Integer durationMs;
        private Instant createdAt;
    }

    @lombok.Data
    @lombok.NoArgsConstructor
    public static class TriggerResult {
        private UUID agentId;
        private String agentType;
        private UUID runId;
        private String status;
        private Map<String, Object> output;
    }
}
