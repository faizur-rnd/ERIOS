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
@Table(name = "countries", indexes = {
    @Index(name = "idx_countries_tenant", columnList = "tenant_id"),
    @Index(name = "idx_countries_active", columnList = "tenant_id, is_active")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_countries_tenant_code", columnNames = {"tenant_id", "code"})
})
@Getter
@Setter
public class Country extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @NotBlank
    @Size(max = 2)
    @Column(name = "code", nullable = false, length = 2)
    private String code;

    @NotBlank
    @Size(max = 100)
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Size(max = 100)
    @Column(name = "native_name", length = 100)
    private String nativeName;

    @NotBlank
    @Size(max = 3)
    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode;

    @Size(max = 10)
    @Column(name = "currency_symbol", length = 10)
    private String currencySymbol;

    @NotBlank
    @Size(max = 2)
    @Column(name = "language_code", nullable = false, length = 2)
    private String languageCode;

    @NotBlank
    @Size(max = 50)
    @Column(name = "timezone", nullable = false, length = 50)
    private String timezone;

    @Size(max = 20)
    @Column(name = "date_format", length = 20)
    private String dateFormat = "YYYY-MM-DD";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "number_format", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> numberFormat = Map.of("decimal", ".", "thousands", ",", "precision", 2);

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tax_config", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> taxConfig = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "invoicing_config", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> invoicingConfig = Map.of();

    @Size(max = 50)
    @Column(name = "data_region", length = 50)
    private String dataRegion;

    @NotNull
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "display_order")
    private Integer displayOrder = 0;
}