package com.retail.platform.subscription;

import com.retail.platform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;

@Entity
@Table(name = "plan_features", indexes = {
    @Index(name = "idx_plan_features_plan", columnList = "plan_id"),
    @Index(name = "idx_plan_features_code", columnList = "feature_code"),
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_plan_features_plan_code", columnNames = {"plan_id", "feature_code"})
})
@Getter
@Setter
public class PlanFeature extends BaseEntity {

    @NotNull
    @ManyToOne
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    @NotNull
    @Size(max = 100)
    @Column(name = "feature_code", nullable = false, length = 100)
    private String featureCode;

    @Size(max = 255)
    @Column(name = "feature_name", length = 255)
    private String featureName;

    @NotNull
    @Column(name = "included", nullable = false)
    private Boolean included = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "JSONB")
    private Map<String, Object> metadata;
}