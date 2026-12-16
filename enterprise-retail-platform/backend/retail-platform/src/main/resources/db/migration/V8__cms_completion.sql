-- Corporate Ecosystem Platform & CMS Completion Migration
-- Version: 8.0.0
-- Description: Countries, approval state machine, resource manager scoping, missing SEO/profile fields, and performance indexes

-- ============================================================================
-- COUNTRIES (GCC)
-- ============================================================================

CREATE TABLE IF NOT EXISTS cms_countries (
    code CHAR(2) PRIMARY KEY,
    name_en VARCHAR(100) NOT NULL,
    name_ar VARCHAR(100),
    currency_code VARCHAR(3),
    timezone VARCHAR(50),
    is_gcc BOOLEAN NOT NULL DEFAULT true,
    is_active BOOLEAN NOT NULL DEFAULT true
);

INSERT INTO cms_countries (code, name_en, name_ar, currency_code, timezone, is_gcc, is_active) VALUES
('SA', 'Saudi Arabia', 'المملكة العربية السعودية', 'SAR', 'Asia/Riyadh', true, true),
('AE', 'United Arab Emirates', 'الإمارات العربية المتحدة', 'AED', 'Asia/Dubai', true, true),
('QA', 'Qatar', 'قطر', 'QAR', 'Asia/Qatar', true, true),
('KW', 'Kuwait', 'الكويت', 'KWD', 'Asia/Kuwait', true, true),
('BH', 'Bahrain', 'البحرين', 'BHD', 'Asia/Bahrain', true, true),
('OM', 'Oman', 'عُمان', 'OMR', 'Asia/Muscat', true, true)
ON CONFLICT (code) DO NOTHING;

-- ============================================================================
-- CONTENT APPROVAL STATE MACHINE TRANSITIONS
-- ============================================================================

CREATE TABLE IF NOT EXISTS approval_transitions (
    from_status VARCHAR(20) NOT NULL,
    to_status VARCHAR(20) NOT NULL,
    allowed_roles TEXT[] NOT NULL,
    PRIMARY KEY (from_status, to_status)
);

INSERT INTO approval_transitions (from_status, to_status, allowed_roles) VALUES
('DRAFT', 'REVIEW', ARRAY['CMS_ADMIN', 'CMS_EDITOR', 'TENANT_ADMIN']),
('REVIEW', 'APPROVED', ARRAY['CMS_ADMIN', 'CMS_REVIEWER', 'TENANT_ADMIN']),
('REVIEW', 'DRAFT', ARRAY['CMS_ADMIN', 'CMS_REVIEWER', 'TENANT_ADMIN']),
('APPROVED', 'SCHEDULED', ARRAY['CMS_ADMIN', 'CMS_PUBLISHER', 'TENANT_ADMIN']),
('APPROVED', 'PUBLISHED', ARRAY['CMS_ADMIN', 'CMS_PUBLISHER', 'TENANT_ADMIN']),
('SCHEDULED', 'PUBLISHED', ARRAY['CMS_ADMIN', 'CMS_PUBLISHER', 'TENANT_ADMIN']),
('PUBLISHED', 'ARCHIVED', ARRAY['CMS_ADMIN', 'CMS_PUBLISHER', 'TENANT_ADMIN']),
('PUBLISHED', 'DRAFT', ARRAY['CMS_ADMIN', 'CMS_PUBLISHER', 'TENANT_ADMIN']),
('ARCHIVED', 'DRAFT', ARRAY['CMS_ADMIN', 'CMS_EDITOR', 'TENANT_ADMIN'])
ON CONFLICT (from_status, to_status) DO NOTHING;

-- ============================================================================
-- SCHEMA EXTENSIONS ON EXISTING V7 TABLES
-- ============================================================================

ALTER TABLE corporate_profiles
    ADD COLUMN IF NOT EXISTS logo_url VARCHAR(500),
    ADD COLUMN IF NOT EXISTS favicon_url VARCHAR(500);

ALTER TABLE business_divisions
    ADD COLUMN IF NOT EXISTS assigned_manager_id UUID;

ALTER TABLE cms_brands
    ADD COLUMN IF NOT EXISTS seo_description_en VARCHAR(500),
    ADD COLUMN IF NOT EXISTS seo_description_ar VARCHAR(500),
    ADD COLUMN IF NOT EXISTS assigned_manager_id UUID;

-- Extend page_sections section_type check constraint to support MAP and grid/explorer types
ALTER TABLE page_sections DROP CONSTRAINT IF EXISTS page_sections_section_type_check;
ALTER TABLE page_sections ADD CONSTRAINT page_sections_section_type_check CHECK (section_type IN (
    'HERO', 'RICH_TEXT', 'IMAGE_TEXT', 'FEATURE_GRID', 'BUSINESS_CARDS',
    'BRAND_CARDS', 'STATISTICS', 'TIMELINE', 'TESTIMONIALS', 'GALLERY',
    'VIDEO', 'CTA', 'DOCUMENT_LIBRARY', 'NEWS_LISTING', 'CONTACT_SECTION',
    'MAP', 'LEADERSHIP_GRID', 'COUNTRY_SELECTOR', 'REGIONAL_LIST'
));

-- ============================================================================
-- PERFORMANCE INDEXES
-- ============================================================================

CREATE INDEX IF NOT EXISTS idx_business_divisions_publishing_slug
    ON business_divisions(publishing_status, slug);

CREATE INDEX IF NOT EXISTS idx_cms_brands_publishing_slug
    ON cms_brands(publishing_status, slug);

CREATE INDEX IF NOT EXISTS idx_news_articles_publishing_slug
    ON news_articles(publishing_status, slug);

CREATE INDEX IF NOT EXISTS idx_page_sections_page_visible_order
    ON page_sections(page_id, is_visible, display_order);

CREATE INDEX IF NOT EXISTS idx_business_locations_country_publishing
    ON business_locations(country_code, publishing_status);

CREATE INDEX IF NOT EXISTS idx_career_vacancies_country_publishing
    ON career_vacancies(country_code, publishing_status);

CREATE INDEX IF NOT EXISTS idx_contact_enquiries_business_status
    ON contact_enquiries(business_id, status);

CREATE INDEX IF NOT EXISTS idx_media_assets_category_uploaded
    ON media_assets(category, uploaded_by, created_at);
