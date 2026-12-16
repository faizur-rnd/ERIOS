package com.retail.platform.stores;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.identity.User;
import com.retail.platform.organization.LegalEntity;
import com.retail.platform.organization.Region;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "stores", indexes = {
    @Index(name = "idx_stores_tenant", columnList = "tenant_id"),
    @Index(name = "idx_stores_legal_entity", columnList = "legal_entity_id"),
    @Index(name = "idx_stores_region", columnList = "region_id"),
    @Index(name = "idx_stores_manager", columnList = "manager_user_id"),
    @Index(name = "idx_stores_status", columnList = "tenant_id, status"),
    @Index(name = "idx_stores_type", columnList = "store_type"),
    @Index(name = "idx_stores_ai_assistant_enabled", columnList = "ai_assistant_enabled"),
    @Index(name = "idx_stores_forecasting_enabled", columnList = "forecasting_enabled"),
    @Index(name = "idx_stores_inventory_intelligence_enabled", columnList = "inventory_intelligence_enabled"),
    @Index(name = "idx_stores_procurement_intelligence_enabled", columnList = "procurement_intelligence_enabled")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_stores_tenant_code", columnNames = {"tenant_id", "code"})
})
@Getter
@Setter
public class Store extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "legal_entity_id", nullable = false)
    private LegalEntity legalEntity;

    @ManyToOne
    @JoinColumn(name = "region_id")
    private Region region;

    @NotBlank
    @Size(max = 50)
    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Size(max = 255)
    @Column(name = "display_name", length = 255)
    private String displayName;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "store_type", nullable = false, length = 30)
    private StoreType storeType = StoreType.PHYSICAL;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StoreStatus status = StoreStatus.ACTIVE;

    @Size(max = 255)
    @Column(name = "address_line1", length = 255)
    private String addressLine1;

    @Size(max = 255)
    @Column(name = "address_line2", length = 255)
    private String addressLine2;

    @Size(max = 100)
    @Column(name = "city", length = 100)
    private String city;

    @Size(max = 100)
    @Column(name = "state_province", length = 100)
    private String stateProvince;

    @Size(max = 20)
    @Column(name = "postal_code", length = 20)
    private String postalCode;

    @Size(max = 2)
    @Column(name = "country_code", length = 2)
    private String countryCode;

    @Column(name = "latitude", precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 11, scale = 8)
    private BigDecimal longitude;

    @Size(max = 50)
    @Column(name = "phone", length = 50)
    private String phone;

    @Size(max = 255)
    @Column(name = "email", length = 255)
    private String email;

    @ManyToOne
    @JoinColumn(name = "manager_user_id")
    private User managerUser;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "opening_hours", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> openingHours = Map.of();

    @Size(max = 50)
    @Column(name = "timezone", length = 50)
    private String timezone;

    @Size(max = 3)
    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tax_config", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> taxConfig = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "pos_config", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> posConfig = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "erp_config", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> erpConfig = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> settings = Map.of();

    @Column(name = "opened_at")
    private LocalDate openedAt;

    @Column(name = "closed_at")
    private LocalDate closedAt;

    // AI Assistant at Store Level
    @Column(name = "ai_assistant_enabled", nullable = false)
    private Boolean aiAssistantEnabled = false;

    @Size(max = 100)
    @Column(name = "ai_assistant_model", length = 100)
    private String aiAssistantModel;

    @Column(name = "ai_assistant_custom_instructions", columnDefinition = "TEXT")
    private String aiAssistantCustomInstructions;

    // Knowledge Hub at Store Level
    @Column(name = "knowledge_hub_enabled", nullable = false)
    private Boolean knowledgeHubEnabled = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "knowledge_hub_categories", columnDefinition = "JSONB", nullable = false)
    private List<Object> knowledgeHubCategories = List.of();

    // Demand Forecasting at Store Level
    @Column(name = "forecasting_enabled", nullable = false)
    private Boolean forecastingEnabled = false;

    @Size(max = 50)
    @Column(name = "forecasting_model", length = 50)
    private String forecastingModel;

    @Column(name = "forecasting_horizon_days")
    private Integer forecastingHorizonDays;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "forecasting_custom_seasonality", columnDefinition = "JSONB")
    private Map<String, Object> forecastingCustomSeasonality;

    // Inventory Intelligence at Store Level
    @Column(name = "inventory_intelligence_enabled", nullable = false)
    private Boolean inventoryIntelligenceEnabled = false;

    @Size(max = 30)
    @Column(name = "inventory_reorder_point_method", length = 30)
    private String inventoryReorderPointMethod;

    @Column(name = "inventory_auto_reorder", nullable = false)
    private Boolean inventoryAutoReorder = false;

    @Column(name = "inventory_transfer_priority")
    private Integer inventoryTransferPriority = 0;

    // Procurement Intelligence at Store Level
    @Column(name = "procurement_intelligence_enabled", nullable = false)
    private Boolean procurementIntelligenceEnabled = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "procurement_preferred_suppliers", columnDefinition = "JSONB", nullable = false)
    private List<Object> procurementPreferredSuppliers = List.of();

    @Column(name = "procurement_auto_po_threshold", precision = 10, scale = 2)
    private BigDecimal procurementAutoPoThreshold;

    // Executive Intelligence at Store Level
    @Column(name = "executive_intelligence_enabled", nullable = false)
    private Boolean executiveIntelligenceEnabled = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "executive_custom_kpis", columnDefinition = "JSONB", nullable = false)
    private List<Object> executiveCustomKpis = List.of();

    // Store Operations at Store Level
    @Column(name = "store_ops_enabled", nullable = false)
    private Boolean storeOpsEnabled = false;

    @Column(name = "store_ops_shift_template_id")
    private java.util.UUID storeOpsShiftTemplateId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "store_ops_task_templates", columnDefinition = "JSONB", nullable = false)
    private List<Object> storeOpsTaskTemplates = List.of();

    // AI Agents at Store Level
    @Column(name = "ai_agents_enabled", nullable = false)
    private Boolean aiAgentsEnabled = false;

    @Size(max = 20)
    @Column(name = "ai_agents_autonomy_level", length = 20)
    private String aiAgentsAutonomyLevel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ai_agents_allowed_types", columnDefinition = "JSONB", nullable = false)
    private List<Object> aiAgentsAllowedTypes = List.of();

    // Integrations at Store Level
    @Column(name = "integrations_enabled", nullable = false)
    private Boolean integrationsEnabled = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "integrations_pos_config", columnDefinition = "JSONB")
    private Map<String, Object> integrationsPosConfig;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "integrations_erp_config", columnDefinition = "JSONB")
    private Map<String, Object> integrationsErpConfig;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "integrations_wms_config", columnDefinition = "JSONB")
    private Map<String, Object> integrationsWmsConfig;

    // Audit & Compliance at Store Level
    @Column(name = "audit_enhanced_logging", nullable = false)
    private Boolean auditEnhancedLogging = false;

    @Column(name = "audit_data_retention_override_days")
    private Integer auditDataRetentionOverrideDays;

    // General Store AI Override
    @Size(max = 50)
    @Column(name = "ai_provider_override", length = 50)
    private String aiProviderOverride;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ai_model_overrides", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> aiModelOverrides = Map.of();

    @Column(name = "ai_rate_limit_rpm_override")
    private Integer aiRateLimitRpmOverride;

    @Column(name = "ai_privacy_mode_override")
    private Boolean aiPrivacyModeOverride;

    public String getDisplayNameOrName() {
        return displayName != null ? displayName : name;
    }

    public enum StoreType {
        PHYSICAL, DIGITAL, WAREHOUSE, POPUP, FRANCHISE
    }

    public enum StoreStatus {
        ACTIVE, INACTIVE, OPENING, CLOSING, CLOSED, RENOVATING
    }
}