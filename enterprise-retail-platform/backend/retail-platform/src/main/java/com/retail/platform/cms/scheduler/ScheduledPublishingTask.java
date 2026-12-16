package com.retail.platform.cms.scheduler;

import com.retail.platform.cms.*;
import com.retail.platform.cms.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduledPublishingTask {

    private final CorporatePageRepository pageRepository;
    private final BusinessDivisionRepository businessRepository;
    private final CmsBrandRepository brandRepository;
    private final NewsArticleRepository newsRepository;
    private final AuditService auditService;

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void publishScheduledContent() {
        Instant now = Instant.now();

        List<CorporatePage> pages = pageRepository.findByPublishingStatusAndScheduledAtLessThanEqual(PublishingStatus.SCHEDULED, now);
        for (CorporatePage page : pages) {
            page.setPublishingStatus(PublishingStatus.PUBLISHED);
            page.setPublishedAt(now);
            pageRepository.save(page);
            auditService.log(null, "AUTO_PUBLISH_PAGE", "CORPORATE_PAGE", page.getId(), Map.of("slug", page.getSlug()));
            log.info("Auto-published scheduled page: {}", page.getSlug());
        }

        List<BusinessDivision> businesses = businessRepository.findByPublishingStatusAndScheduledAtLessThanEqual(PublishingStatus.SCHEDULED, now);
        for (BusinessDivision biz : businesses) {
            biz.setPublishingStatus(PublishingStatus.PUBLISHED);
            biz.setPublishedAt(now);
            businessRepository.save(biz);
            auditService.log(null, "AUTO_PUBLISH_BUSINESS", "BUSINESS_DIVISION", biz.getId(), Map.of("slug", biz.getSlug()));
            log.info("Auto-published scheduled business: {}", biz.getSlug());
        }

        List<CmsBrand> brands = brandRepository.findByPublishingStatusAndScheduledAtLessThanEqual(PublishingStatus.SCHEDULED, now);
        for (CmsBrand brand : brands) {
            brand.setPublishingStatus(PublishingStatus.PUBLISHED);
            brand.setPublishedAt(now);
            brandRepository.save(brand);
            auditService.log(null, "AUTO_PUBLISH_BRAND", "CMS_BRAND", brand.getId(), Map.of("slug", brand.getSlug()));
            log.info("Auto-published scheduled brand: {}", brand.getSlug());
        }

        List<NewsArticle> articles = newsRepository.findByPublishingStatusAndScheduledAtLessThanEqual(PublishingStatus.SCHEDULED, now);
        for (NewsArticle article : articles) {
            article.setPublishingStatus(PublishingStatus.PUBLISHED);
            article.setPublishedAt(now);
            newsRepository.save(article);
            auditService.log(null, "AUTO_PUBLISH_NEWS", "NEWS_ARTICLE", article.getId(), Map.of("slug", article.getSlug()));
            log.info("Auto-published scheduled news article: {}", article.getSlug());
        }
    }
}
