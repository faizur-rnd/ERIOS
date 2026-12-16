package com.retail.platform.cms;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "article_brands")
@IdClass(ArticleBrand.ArticleBrandId.class)
@Getter
@Setter
public class ArticleBrand {

    @Id
    @Column(name = "article_id", nullable = false)
    private UUID articleId;

    @Id
    @Column(name = "brand_id", nullable = false)
    private UUID brandId;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ArticleBrandId implements Serializable {
        private UUID articleId;
        private UUID brandId;
    }
}
