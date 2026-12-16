package com.retail.platform.cms;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "article_businesses")
@IdClass(ArticleBusiness.ArticleBusinessId.class)
@Getter
@Setter
public class ArticleBusiness {

    @Id
    @Column(name = "article_id", nullable = false)
    private UUID articleId;

    @Id
    @Column(name = "business_id", nullable = false)
    private UUID businessId;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ArticleBusinessId implements Serializable {
        private UUID articleId;
        private UUID businessId;
    }
}
