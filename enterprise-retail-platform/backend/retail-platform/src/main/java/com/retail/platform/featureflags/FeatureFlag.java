package com.retail.platform.featureflags;

import com.retail.platform.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "feature_flags", indexes = {
    @Index(name = "idx_feature_flags_key", columnList = "flag_key"),
    @Index(name = "idx_feature_flags_category", columnList = "category")
})
@Getter
@Setter
public class FeatureFlag extends BaseEntity {

    @NotBlank
    @Size(max = 100)
    @Column(name = "flag_key", nullable = false, unique = true, length = 100)
    private String flagKey;

    @NotBlank
    @Size(max = 200)
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @NotBlank
    @Size(max = 50)
    @Column(name = "category", nullable = false, length = 50)
    private String category = "PLATFORM";

    @NotNull
    @Column(name = "default_enabled", nullable = false)
    private Boolean defaultEnabled = Boolean.FALSE;

    @NotNull
    @Min(0)
    @Max(100)
    @Column(name = "rollout_percentage", nullable = false)
    private Integer rolloutPercentage = 0;

    @NotBlank
    @Size(max = 50)
    @Column(name = "environment_scope", nullable = false, length = 50)
    private String environmentScope = "ALL";
}
