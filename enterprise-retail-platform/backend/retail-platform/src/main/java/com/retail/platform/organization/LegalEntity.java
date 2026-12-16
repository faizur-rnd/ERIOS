package com.retail.platform.organization;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.tenancy.Tenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.util.Map;

@Entity
@Table(name = "legal_entities", indexes = {
    @Index(name = "idx_legal_entities_tenant", columnList = "tenant_id"),
    @Index(name = "idx_legal_entities_country", columnList = "country_id"),
    @Index(name = "idx_legal_entities_active", columnList = "tenant_id, is_active")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_legal_entities_tenant_code", columnNames = {"tenant_id", "code"})
})
@Getter
@Setter
public class LegalEntity extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "country_id", nullable = false)
    private Country country;

    @NotBlank
    @Size(max = 50)
    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @NotBlank
    @Size(max = 255)
    @Column(name = "legal_name", nullable = false, length = 255)
    private String legalName;

    @Size(max = 255)
    @Column(name = "trade_name", length = 255)
    private String tradeName;

    @Size(max = 100)
    @Column(name = "registration_number", length = 100)
    private String registrationNumber;

    @Size(max = 100)
    @Column(name = "tax_id", length = 100)
    private String taxId;

    @Size(max = 100)
    @Column(name = "vat_number", length = 100)
    private String vatNumber;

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

    @Size(max = 50)
    @Column(name = "phone", length = 50)
    private String phone;

    @Size(max = 255)
    @Column(name = "email", length = 255)
    private String email;

    @Size(max = 255)
    @Column(name = "website", length = 255)
    private String website;

    @Size(max = 500)
    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> settings = Map.of();

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    public String getDisplayName() {
        return tradeName != null ? tradeName : legalName;
    }
}