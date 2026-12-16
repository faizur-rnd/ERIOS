package com.retail.platform.compliance;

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
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "grc_risks", indexes = {
    @Index(name = "idx_grc_risks_tenant", columnList = "tenant_id")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_grc_risks_tenant_code", columnNames = {"tenant_id", "code"})
})
@Getter
@Setter
public class GrcRisk extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotBlank
    @Size(max = 100)
    @Column(name = "code", nullable = false, length = 100)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "category", nullable = false, length = 50)
    private String category = "OPERATIONAL";

    @Min(1)
    @Max(5)
    @Column(name = "likelihood", nullable = false)
    private Integer likelihood = 1;

    @Min(1)
    @Max(5)
    @Column(name = "impact", nullable = false)
    private Integer impact = 1;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RiskStatus status = RiskStatus.OPEN;

    @Column(name = "owner_user_id")
    private UUID ownerUserId;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    public int getRiskScore() {
        int l = likelihood == null ? 1 : likelihood;
        int i = impact == null ? 1 : impact;
        return l * i;
    }

    public enum RiskStatus {
        OPEN, MITIGATING, ACCEPTED, CLOSED
    }
}
