package com.retail.platform.integrations;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "webhook_subscriptions", indexes = {
    @Index(name = "idx_webhook_subscriptions_tenant", columnList = "tenant_id")
})
@Getter
@Setter
public class WebhookSubscription extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotBlank
    @Size(max = 1000)
    @Column(name = "url", nullable = false, length = 1000)
    private String url;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "event_types", columnDefinition = "JSONB", nullable = false)
    private List<String> eventTypes = new ArrayList<>();

    @Size(max = 255)
    @Column(name = "secret", length = 255)
    private String secret;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
}
