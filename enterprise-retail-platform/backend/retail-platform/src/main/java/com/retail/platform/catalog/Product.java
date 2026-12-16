package com.retail.platform.catalog;

import com.retail.platform.common.BaseEntity;
import com.retail.platform.organization.LegalEntity;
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
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_products_tenant", columnList = "tenant_id"),
    @Index(name = "idx_products_legal_entity", columnList = "legal_entity_id"),
    @Index(name = "idx_products_category", columnList = "category_id"),
    @Index(name = "idx_products_brand", columnList = "brand_id"),
    @Index(name = "idx_products_sku", columnList = "tenant_id, sku"),
    @Index(name = "idx_products_barcode", columnList = "barcode"),
    @Index(name = "idx_products_status", columnList = "tenant_id, status"),
    @Index(name = "idx_products_type", columnList = "product_type")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_products_tenant_sku", columnNames = {"tenant_id", "sku"})
})
@Getter
@Setter
public class Product extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne
    @JoinColumn(name = "legal_entity_id")
    private LegalEntity legalEntity;

    @ManyToOne
    @JoinColumn(name = "category_id")
    private Category category;

    @ManyToOne
    @JoinColumn(name = "brand_id")
    private Brand brand;

    @NotBlank
    @Size(max = 100)
    @Column(name = "sku", nullable = false, length = 100)
    private String sku;

    @Size(max = 100)
    @Column(name = "barcode", length = 100)
    private String barcode;

    @NotBlank
    @Size(max = 255)
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Size(max = 500)
    @Column(name = "short_description", length = 500)
    private String shortDescription;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 30)
    private ProductType productType = ProductType.PHYSICAL;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProductStatus status = ProductStatus.ACTIVE;

    @Size(max = 20)
    @Column(name = "unit_of_measure", length = 20)
    private String unitOfMeasure = "EA";

    @Column(name = "weight_kg", precision = 10, scale = 3)
    private BigDecimal weightKg;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dimensions_cm", columnDefinition = "JSONB")
    private Map<String, Object> dimensionsCm;

    @Size(max = 50)
    @Column(name = "tax_code", length = 50)
    private String taxCode;

    @Column(name = "tax_rate", precision = 5, scale = 4)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(name = "cost_price", precision = 15, scale = 4)
    private BigDecimal costPrice = BigDecimal.ZERO;

    @Column(name = "list_price", precision = 15, scale = 4)
    private BigDecimal listPrice = BigDecimal.ZERO;

    @Column(name = "min_price", precision = 15, scale = 4)
    private BigDecimal minPrice = BigDecimal.ZERO;

    @Column(name = "max_price", precision = 15, scale = 4)
    private BigDecimal maxPrice = BigDecimal.ZERO;

    @Size(max = 3)
    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Column(name = "reorder_point")
    private Integer reorderPoint = 0;

    @Column(name = "reorder_quantity")
    private Integer reorderQuantity = 0;

    @Column(name = "lead_time_days")
    private Integer leadTimeDays = 0;

    @Column(name = "shelf_life_days")
    private Integer shelfLifeDays;

    @Column(name = "requires_serial")
    private Boolean requiresSerial = false;

    @Column(name = "requires_batch")
    private Boolean requiresBatch = false;

    @Column(name = "is_returnable")
    private Boolean isReturnable = true;

    @Column(name = "is_discountable")
    private Boolean isDiscountable = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> attributes = Map.of();

    @Column(name = "tags", columnDefinition = "TEXT[]")
    private List<String> tags = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "images", columnDefinition = "JSONB", nullable = false)
    private List<Map<String, Object>> images = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "seo_data", columnDefinition = "JSONB")
    private Map<String, Object> seoData = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSONB", nullable = false)
    private Map<String, Object> settings = Map.of();

    public enum ProductType {
        PHYSICAL, DIGITAL, SERVICE, BUNDLE, GIFT_CARD
    }

    public enum ProductStatus {
        ACTIVE, INACTIVE, DRAFT, ARCHIVED, DISCONTINUED
    }
}