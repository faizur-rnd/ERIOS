package com.retail.platform.cms;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "supported_locales")
@Getter
@Setter
public class SupportedLocale {

    @Id
    @Column(length = 10)
    private String code;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "native_name", nullable = false, length = 50)
    private String nativeName;

    @Column(nullable = false, length = 3)
    private String direction = "ltr";

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "is_default", nullable = false)
    private Boolean isDefault = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
