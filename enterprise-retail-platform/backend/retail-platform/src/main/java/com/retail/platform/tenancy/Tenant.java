package com.retail.platform.tenancy;

import com.retail.platform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "tenants", indexes = {
    @Index(name = "idx_tenants_code", columnList = "code"),
    @Index(name = "idx_tenants_status", columnList = "status"),
    @Index(name = "idx_tenants_ai_assistant_enabled", columnList = "ai_assistant_enabled"),
    @Index(name = "idx_tenants_forecasting_enabled", columnList = "forecasting_enabled"),
    @Index(name = "idx_tenants_inventory_intelligence_enabled", columnList = "inventory_intelligence_enabled"),
    @Index(name = "idx_tenants_procurement_intelligence_enabled", columnList = "procurement_intelligence_enabled")
})
@Getter
@Setter
public class Tenant extends BaseEntity {

    @NotBlank
    @Size(max = 50)
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 255)
    @Column(name = "display_name", length = 255)
    private String displayName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    // AI Assistant Configuration
    @Column(name = "ai_assistant_enabled", nullable = false)
    private Boolean aiAssistantEnabled = false;

    @Size(max = 100)
    @Column(name = "ai_assistant_model", length = 100)
    private String aiAssistantModel = "gpt-4";

    @Column(name = "ai_assistant_temperature", precision = 3, scale = 2)
    private java.math.BigDecimal aiAssistantTemperature = java.math.BigDecimal.valueOf(0.7);

    @Column(name = "ai_assistant_max_tokens")
    private Integer aiAssistantMaxTokens = 2000;

    @Column(name = "ai_assistant_system_prompt", columnDefinition = "TEXT")
    private String aiAssistantSystemPrompt;

    // Knowledge Hub Configuration
    @Column(name = "knowledge_hub_enabled", nullable = false)
    private Boolean knowledgeHubEnabled = false;

    @Size(max = 100)
    @Column(name = "knowledge_embedding_model", length = 100)
    private String knowledgeEmbeddingModel = "text-embedding-3-large";

    @Column(name = "knowledge_chunk_size")
    private Integer knowledgeChunkSize = 1000;

    @Column(name = "knowledge_chunk_overlap")
    private Integer knowledgeChunkOverlap = 200;

    @Column(name = "knowledge_similarity_threshold", precision = 3, scale = 2)
    private java.math.BigDecimal knowledgeSimilarityThreshold = java.math.BigDecimal.valueOf(0.75);

    @Column(name = "knowledge_max_results")
    private Integer knowledgeMaxResults = 10;

    // Demand Forecasting Configuration
    @Column(name = "forecasting_enabled", nullable = false)
    private Boolean forecastingEnabled = false;

    @Size(max = 50)
    @Column(name = "forecasting_model", length = 50)
    private String forecastingModel = "prophet";

    @Column(name = "forecasting_horizon_days")
    private Integer forecastingHorizonDays = 30;

    @Size(max = 20)
    @Column(name = "forecasting_frequency", length = 20)
    private String forecastingFrequency = "daily";

    @Size(max = 20)
    @Column(name = "forecasting_seasonality_mode", length = 20)
    private String forecastingSeasonalityMode = "multiplicative";

    @Column(name = "forecasting_confidence_interval", precision = 3, scale = 2)
    private java.math.BigDecimal forecastingConfidenceInterval = java.math.BigDecimal.valueOf(0.95);

    @Column(name = "forecasting_auto_retrain", nullable = false)
    private Boolean forecastingAutoRetrain = true;

    @Column(name = "forecasting_retrain_frequency_days")
    private Integer forecastingRetrainFrequencyDays = 7;

    // Inventory Intelligence Configuration
    @Column(name = "inventory_intelligence_enabled", nullable = false)
    private Boolean inventoryIntelligenceEnabled = false;

    @Size(max = 30)
    @Column(name = "inventory_reorder_point_method", length = 30)
    private String inventoryReorderPointMethod = "ml";

    @Size(max = 30)
    @Column(name = "inventory_safety_stock_method", length = 30)
    private String inventorySafetyStockMethod = "ml";

    @Column(name = "inventory_transfer_optimization", nullable = false)
    private Boolean inventoryTransferOptimization = true;

    @Column(name = "inventory_cross_store_balancing", nullable = false)
    private Boolean inventoryCrossStoreBalancing = false;

    // Procurement Intelligence Configuration
    @Column(name = "procurement_intelligence_enabled", nullable = false)
    private Boolean procurementIntelligenceEnabled = false;

    @Column(name = "procurement_auto_po_generation", nullable = false)
    private Boolean procurementAutoPoGeneration = false;

    @Column(name = "procurement_supplier_risk_scoring", nullable = false)
    private Boolean procurementSupplierRiskScoring = true;

    @Column(name = "procurement_price_optimization", nullable = false)
    private Boolean procurementPriceOptimization = true;

    @Column(name = "procurement_lead_time_prediction", nullable = false)
    private Boolean procurementLeadTimePrediction = true;

    // Executive Intelligence Configuration
    @Column(name = "executive_intelligence_enabled", nullable = false)
    private Boolean executiveIntelligenceEnabled = false;

    @Column(name = "executive_kpi_refresh_interval_minutes")
    private Integer executiveKpiRefreshIntervalMinutes = 60;

    @Column(name = "executive_anomaly_detection", nullable = false)
    private Boolean executiveAnomalyDetection = true;

    @Column(name = "executive_alert_threshold", precision = 5, scale = 2)
    private java.math.BigDecimal executiveAlertThreshold = java.math.BigDecimal.valueOf(2.0);

    // Store Operations Configuration
    @Column(name = "store_ops_enabled", nullable = false)
    private Boolean storeOpsEnabled = false;

    @Column(name = "store_ops_task_auto_assignment", nullable = false)
    private Boolean storeOpsTaskAutoAssignment = true;

    @Column(name = "store_ops_shift_optimization", nullable = false)
    private Boolean storeOpsShiftOptimization = false;

    @Column(name = "store_ops_ai_scheduling", nullable = false)
    private Boolean storeOpsAiScheduling = false;

    // AI Agents Configuration
    @Column(name = "ai_agents_enabled", nullable = false)
    private Boolean aiAgentsEnabled = false;

    @Size(max = 20)
    @Column(name = "ai_agents_autonomy_level", length = 20)
    private String aiAgentsAutonomyLevel = "supervised";

    @Column(name = "ai_agents_max_concurrent")
    private Integer aiAgentsMaxConcurrent = 5;

    @Column(name = "ai_agents_approval_required", nullable = false)
    private Boolean aiAgentsApprovalRequired = true;

    // Integrations Configuration
    @Column(name = "integrations_enabled", nullable = false)
    private Boolean integrationsEnabled = false;

    @Column(name = "integrations_erp_enabled", nullable = false)
    private Boolean integrationsErpEnabled = false;

    @Column(name = "integrations_pos_enabled", nullable = false)
    private Boolean integrationsPosEnabled = false;

    @Column(name = "integrations_ecommerce_enabled", nullable = false)
    private Boolean integrationsEcommerceEnabled = false;

    @Column(name = "integrations_wms_enabled", nullable = false)
    private Boolean integrationsWmsEnabled = false;

    @Column(name = "integrations_sync_frequency_minutes")
    private Integer integrationsSyncFrequencyMinutes = 30;

    // Audit & Compliance Configuration
    @Column(name = "audit_retention_years")
    private Integer auditRetentionYears = 7;

    @Column(name = "audit_real_time_alerts", nullable = false)
    private Boolean auditRealTimeAlerts = true;

    @Column(name = "audit_sensitive_data_detection", nullable = false)
    private Boolean auditSensitiveDataDetection = true;

    @Column(name = "audit_gdpr_compliance", nullable = false)
    private Boolean auditGdprCompliance = true;

    @Column(name = "audit_sox_compliance", nullable = false)
    private Boolean auditSoxCompliance = false;

    @Column(name = "audit_pci_compliance", nullable = false)
    private Boolean auditPciCompliance = false;

    // General AI Configuration
    @Size(max = 50)
    @Column(name = "ai_provider", length = 50)
    private String aiProvider = "openai";

    @Column(name = "ai_api_key_encrypted", columnDefinition = "TEXT")
    private String aiApiKeyEncrypted;

    @Size(max = 100)
    @Column(name = "ai_organization_id", length = 100)
    private String aiOrganizationId;

    @Size(max = 100)
    @Column(name = "ai_project_id", length = 100)
    private String aiProjectId;

    @Size(max = 50)
    @Column(name = "ai_region", length = 50)
    private String aiRegion = "us-east-1";

    @Size(max = 500)
    @Column(name = "ai_custom_endpoint", length = 500)
    private String aiCustomEndpoint;

    @Column(name = "ai_rate_limit_rpm")
    private Integer aiRateLimitRpm = 60;

    @Column(name = "ai_rate_limit_tpm")
    private Integer aiRateLimitTpm = 100000;

    @Size(max = 50)
    @Column(name = "ai_data_residency", length = 50)
    private String aiDataResidency = "global";

    @Column(name = "ai_privacy_mode", nullable = false)
    private Boolean aiPrivacyMode = true;

    @Column(name = "ai_audit_logging", nullable = false)
    private Boolean aiAuditLogging = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> settings = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "branding", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> branding = Map.of();

    public enum Status {
        ACTIVE, INACTIVE, SUSPENDED, ARCHIVED
    }
}