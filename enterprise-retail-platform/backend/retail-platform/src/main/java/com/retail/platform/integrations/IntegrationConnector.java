package com.retail.platform.integrations;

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

@Entity
@Table(name = "integration_connectors", indexes = {
    @Index(name = "idx_integration_connectors_tenant", columnList = "tenant_id")
})
@Getter
@Setter
public class IntegrationConnector extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @NotBlank
    @Size(max = 50)
    @Column(name = "connector_type", nullable = false, length = 50)
    private String connectorType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ConnectorStatus status = ConnectorStatus.DISCONNECTED;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "config", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> config = new LinkedHashMap<>();

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    public enum ConnectorStatus {
        CONNECTED, DISCONNECTED, ERROR, PAUSED
    }
}
