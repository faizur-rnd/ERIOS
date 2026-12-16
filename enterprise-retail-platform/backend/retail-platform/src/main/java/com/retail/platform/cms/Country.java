package com.retail.platform.cms;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Entity(name = "CmsCountry")
@Table(name = "cms_countries")
@Getter
@Setter
public class Country {

    @Id
    @Column(length = 2, columnDefinition = "CHAR(2)")
    private String code;

    @NotBlank
    @Column(name = "name_en", nullable = false, length = 100)
    private String nameEn;

    @Column(name = "name_ar", length = 100)
    private String nameAr;

    @Column(name = "currency_code", length = 3)
    private String currencyCode;

    @Column(length = 50)
    private String timezone;

    @Column(name = "is_gcc", nullable = false)
    private Boolean isGcc = true;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;
}
