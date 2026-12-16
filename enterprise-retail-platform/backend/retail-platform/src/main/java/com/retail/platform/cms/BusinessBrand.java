package com.retail.platform.cms;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "business_brands")
@IdClass(BusinessBrand.BusinessBrandId.class)
@Getter
@Setter
public class BusinessBrand {

    @Id
    @Column(name = "business_id", nullable = false)
    private UUID businessId;

    @Id
    @Column(name = "brand_id", nullable = false)
    private UUID brandId;

    @Column(name = "relationship_type", length = 50)
    private String relationshipType = "OWNED";

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BusinessBrandId implements Serializable {
        private UUID businessId;
        private UUID brandId;
    }
}
