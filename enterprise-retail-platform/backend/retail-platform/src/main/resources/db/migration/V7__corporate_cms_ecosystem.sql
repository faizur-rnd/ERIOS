-- Corporate Ecosystem Platform & CMS Schema
-- Version: 7.0.0
-- Description: Multilingual corporate CMS, business divisions, brands, GCC locations, news, careers, enquiries, media, approvals, and audit logs

-- ============================================================================
-- LOCALIZATION
-- ============================================================================

CREATE TABLE IF NOT EXISTS supported_locales (
    code VARCHAR(10) PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    native_name VARCHAR(50) NOT NULL,
    direction VARCHAR(3) NOT NULL DEFAULT 'ltr' CHECK (direction IN ('ltr', 'rtl')),
    is_active BOOLEAN NOT NULL DEFAULT true,
    is_default BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO supported_locales (code, name, native_name, direction, is_active, is_default)
VALUES
    ('en', 'English', 'English', 'ltr', true, true),
    ('ar', 'Arabic', 'العربية', 'rtl', true, false)
ON CONFLICT (code) DO NOTHING;

-- ============================================================================
-- CORPORATE PROFILE, PAGES & SECTIONS
-- ============================================================================

CREATE TABLE IF NOT EXISTS corporate_profiles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    org_name_en VARCHAR(255) NOT NULL,
    org_name_ar VARCHAR(255),
    tagline_en VARCHAR(500),
    tagline_ar VARCHAR(500),
    overview_en TEXT,
    overview_ar TEXT,
    philosophy_en TEXT,
    philosophy_ar TEXT,
    history_en TEXT,
    history_ar TEXT,
    vision_en TEXT,
    vision_ar TEXT,
    mission_en TEXT,
    mission_ar TEXT,
    values_json JSONB NOT NULL DEFAULT '[]',
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID
);

CREATE TABLE IF NOT EXISTS corporate_pages (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(150) NOT NULL UNIQUE,
    page_type VARCHAR(50) NOT NULL DEFAULT 'STANDARD',
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255),
    subtitle_en VARCHAR(500),
    subtitle_ar VARCHAR(500),
    seo_title_en VARCHAR(255),
    seo_title_ar VARCHAR(255),
    seo_description_en VARCHAR(500),
    seo_description_ar VARCHAR(500),
    canonical_url VARCHAR(500),
    og_image_url VARCHAR(500),
    is_indexable BOOLEAN NOT NULL DEFAULT true,
    translation_status_ar VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (translation_status_ar IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    scheduled_at TIMESTAMPTZ,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX idx_corporate_pages_slug ON corporate_pages(slug);
CREATE INDEX idx_corporate_pages_status ON corporate_pages(publishing_status);

CREATE TABLE IF NOT EXISTS page_sections (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    page_id UUID NOT NULL REFERENCES corporate_pages(id) ON DELETE CASCADE,
    section_key VARCHAR(100) NOT NULL,
    section_type VARCHAR(50) NOT NULL CHECK (section_type IN (
        'HERO', 'RICH_TEXT', 'IMAGE_TEXT', 'FEATURE_GRID', 'BUSINESS_CARDS',
        'BRAND_CARDS', 'STATISTICS', 'TIMELINE', 'TESTIMONIALS', 'GALLERY',
        'VIDEO', 'CTA', 'DOCUMENT_LIBRARY', 'NEWS_LISTING', 'CONTACT_SECTION'
    )),
    display_order INT NOT NULL DEFAULT 0,
    is_visible BOOLEAN NOT NULL DEFAULT true,
    schema_version INT NOT NULL DEFAULT 1,
    payload_en JSONB NOT NULL DEFAULT '{}',
    payload_ar JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (page_id, section_key)
);

CREATE INDEX idx_page_sections_page_order ON page_sections(page_id, display_order);

CREATE TABLE IF NOT EXISTS corporate_milestones (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    milestone_year VARCHAR(20) NOT NULL,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255),
    description_en TEXT,
    description_ar TEXT,
    display_order INT NOT NULL DEFAULT 0,
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS leadership_profiles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    full_name_en VARCHAR(255) NOT NULL,
    full_name_ar VARCHAR(255),
    role_title_en VARCHAR(255) NOT NULL,
    role_title_ar VARCHAR(255),
    board_type VARCHAR(30) NOT NULL DEFAULT 'EXECUTIVE' CHECK (board_type IN ('BOARD', 'EXECUTIVE', 'GOVERNANCE')),
    bio_en TEXT,
    bio_ar TEXT,
    photo_url VARCHAR(500),
    display_order INT NOT NULL DEFAULT 0,
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS governance_documents (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255),
    category VARCHAR(60) NOT NULL,
    file_url VARCHAR(500) NOT NULL,
    file_type VARCHAR(30) NOT NULL,
    version VARCHAR(30) DEFAULT '1.0',
    language_code VARCHAR(10) NOT NULL DEFAULT 'en',
    access_level VARCHAR(20) NOT NULL DEFAULT 'PUBLIC' CHECK (access_level IN ('PUBLIC', 'INTERNAL')),
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS corporate_initiatives (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(150) NOT NULL UNIQUE,
    initiative_type VARCHAR(40) NOT NULL CHECK (initiative_type IN ('ENVIRONMENTAL', 'SOCIAL', 'GOVERNANCE', 'CULTURE')),
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255),
    summary_en TEXT,
    summary_ar TEXT,
    content_en TEXT,
    content_ar TEXT,
    cover_image_url VARCHAR(500),
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- BUSINESS DIVISIONS & CAPABILITIES
-- ============================================================================

CREATE TABLE IF NOT EXISTS business_categories (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(100) NOT NULL UNIQUE,
    name_en VARCHAR(150) NOT NULL,
    name_ar VARCHAR(150),
    description_en TEXT,
    description_ar TEXT,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS business_divisions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(150) NOT NULL UNIQUE,
    category_id UUID REFERENCES business_categories(id) ON DELETE SET NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255),
    tagline_en VARCHAR(500),
    tagline_ar VARCHAR(500),
    intro_en TEXT,
    intro_ar TEXT,
    overview_en TEXT,
    overview_ar TEXT,
    logo_url VARCHAR(500),
    banner_url VARCHAR(500),
    contact_email VARCHAR(255),
    contact_phone VARCHAR(50),
    whatsapp_number VARCHAR(50),
    seo_title_en VARCHAR(255),
    seo_title_ar VARCHAR(255),
    seo_description_en VARCHAR(500),
    seo_description_ar VARCHAR(500),
    translation_status_ar VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (translation_status_ar IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    scheduled_at TIMESTAMPTZ,
    published_at TIMESTAMPTZ,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX idx_business_divisions_slug ON business_divisions(slug);
CREATE INDEX idx_business_divisions_status ON business_divisions(publishing_status);
CREATE INDEX idx_business_divisions_category ON business_divisions(category_id);

CREATE TABLE IF NOT EXISTS business_capabilities (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    business_id UUID NOT NULL REFERENCES business_divisions(id) ON DELETE CASCADE,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255),
    description_en TEXT,
    description_ar TEXT,
    icon_name VARCHAR(60),
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS business_services (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    business_id UUID NOT NULL REFERENCES business_divisions(id) ON DELETE CASCADE,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255),
    description_en TEXT,
    description_ar TEXT,
    category VARCHAR(100),
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS business_locations (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    business_id UUID NOT NULL REFERENCES business_divisions(id) ON DELETE CASCADE,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255),
    address_en VARCHAR(500),
    address_ar VARCHAR(500),
    city VARCHAR(120) NOT NULL,
    country_code CHAR(2) NOT NULL,
    country_name_en VARCHAR(100) NOT NULL,
    country_name_ar VARCHAR(100),
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    location_category VARCHAR(60) NOT NULL DEFAULT 'OFFICE',
    description_en TEXT,
    description_ar TEXT,
    phone VARCHAR(50),
    email VARCHAR(255),
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_business_locations_country ON business_locations(country_code, publishing_status);
CREATE INDEX idx_business_locations_business ON business_locations(business_id);

-- ============================================================================
-- BRAND PORTFOLIO
-- ============================================================================

CREATE TABLE IF NOT EXISTS brand_categories (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(100) NOT NULL UNIQUE,
    name_en VARCHAR(150) NOT NULL,
    name_ar VARCHAR(150),
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS cms_brands (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(150) NOT NULL UNIQUE,
    category_id UUID REFERENCES brand_categories(id) ON DELETE SET NULL,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255),
    short_desc_en VARCHAR(500),
    short_desc_ar VARCHAR(500),
    description_en TEXT,
    description_ar TEXT,
    logo_url VARCHAR(500),
    cover_url VARCHAR(500),
    website_url VARCHAR(500),
    seo_title_en VARCHAR(255),
    seo_title_ar VARCHAR(255),
    translation_status_ar VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (translation_status_ar IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    scheduled_at TIMESTAMPTZ,
    published_at TIMESTAMPTZ,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX idx_cms_brands_slug ON cms_brands(slug);
CREATE INDEX idx_cms_brands_status ON cms_brands(publishing_status);

CREATE TABLE IF NOT EXISTS business_brands (
    business_id UUID NOT NULL REFERENCES business_divisions(id) ON DELETE CASCADE,
    brand_id UUID NOT NULL REFERENCES cms_brands(id) ON DELETE CASCADE,
    relationship_type VARCHAR(50) DEFAULT 'OWNED',
    display_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (business_id, brand_id)
);

-- ============================================================================
-- NEWS & INSIGHTS
-- ============================================================================

CREATE TABLE IF NOT EXISTS news_categories (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(100) NOT NULL UNIQUE,
    name_en VARCHAR(150) NOT NULL,
    name_ar VARCHAR(150),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS news_articles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(180) NOT NULL UNIQUE,
    category_id UUID REFERENCES news_categories(id) ON DELETE SET NULL,
    title_en VARCHAR(300) NOT NULL,
    title_ar VARCHAR(300),
    summary_en TEXT,
    summary_ar TEXT,
    content_en TEXT,
    content_ar TEXT,
    author_name VARCHAR(150),
    featured_image_url VARCHAR(500),
    is_featured BOOLEAN NOT NULL DEFAULT false,
    language_code VARCHAR(10) NOT NULL DEFAULT 'en',
    seo_title_en VARCHAR(255),
    seo_title_ar VARCHAR(255),
    seo_description_en VARCHAR(500),
    seo_description_ar VARCHAR(500),
    translation_status_ar VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (translation_status_ar IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    scheduled_at TIMESTAMPTZ,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX idx_news_articles_slug ON news_articles(slug);
CREATE INDEX idx_news_articles_status_pub ON news_articles(publishing_status, published_at DESC);

CREATE TABLE IF NOT EXISTS article_businesses (
    article_id UUID NOT NULL REFERENCES news_articles(id) ON DELETE CASCADE,
    business_id UUID NOT NULL REFERENCES business_divisions(id) ON DELETE CASCADE,
    PRIMARY KEY (article_id, business_id)
);

CREATE TABLE IF NOT EXISTS article_brands (
    article_id UUID NOT NULL REFERENCES news_articles(id) ON DELETE CASCADE,
    brand_id UUID NOT NULL REFERENCES cms_brands(id) ON DELETE CASCADE,
    PRIMARY KEY (article_id, brand_id)
);

-- ============================================================================
-- CAREERS & APPLICATIONS
-- ============================================================================

CREATE TABLE IF NOT EXISTS career_vacancies (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(180) NOT NULL UNIQUE,
    business_id UUID REFERENCES business_divisions(id) ON DELETE SET NULL,
    title_en VARCHAR(255) NOT NULL,
    title_ar VARCHAR(255),
    department VARCHAR(120) NOT NULL,
    country_code CHAR(2) NOT NULL,
    location_en VARCHAR(255) NOT NULL,
    location_ar VARCHAR(255),
    employment_type VARCHAR(50) NOT NULL DEFAULT 'FULL_TIME',
    description_en TEXT NOT NULL,
    description_ar TEXT,
    responsibilities_en TEXT,
    responsibilities_ar TEXT,
    requirements_en TEXT,
    requirements_ar TEXT,
    expires_at TIMESTAMPTZ,
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_career_vacancies_status ON career_vacancies(publishing_status, country_code);

CREATE TABLE IF NOT EXISTS job_applications (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    vacancy_id UUID NOT NULL REFERENCES career_vacancies(id) ON DELETE RESTRICT,
    applicant_name VARCHAR(255) NOT NULL,
    applicant_email VARCHAR(255) NOT NULL,
    phone VARCHAR(50),
    country_code CHAR(2),
    cover_letter TEXT,
    cv_file_url VARCHAR(500),
    cv_file_name VARCHAR(255),
    status VARCHAR(30) NOT NULL DEFAULT 'RECEIVED'
        CHECK (status IN ('RECEIVED', 'SCREENING', 'INTERVIEW', 'OFFER', 'HIRED', 'REJECTED')),
    assigned_to UUID,
    consent_given BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- CONTACT & PARTNERSHIP ENQUIRIES
-- ============================================================================

CREATE TABLE IF NOT EXISTS contact_enquiries (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    reference_number VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    company VARCHAR(255),
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(50),
    country_code CHAR(2),
    enquiry_type VARCHAR(50) NOT NULL,
    business_id UUID REFERENCES business_divisions(id) ON DELETE SET NULL,
    subject VARCHAR(300) NOT NULL,
    message TEXT NOT NULL,
    consent_given BOOLEAN NOT NULL DEFAULT true,
    status VARCHAR(30) NOT NULL DEFAULT 'NEW'
        CHECK (status IN ('NEW', 'IN_REVIEW', 'ASSIGNED', 'RESPONDED', 'CLOSED')),
    assigned_to UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_contact_enquiries_status ON contact_enquiries(status, created_at DESC);

CREATE TABLE IF NOT EXISTS enquiry_comments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    enquiry_id UUID NOT NULL REFERENCES contact_enquiries(id) ON DELETE CASCADE,
    author_id UUID,
    author_name VARCHAR(255),
    comment TEXT NOT NULL,
    is_internal BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- MEDIA LIBRARY, WORKFLOW, REVISIONS & AUDIT
-- ============================================================================

CREATE TABLE IF NOT EXISTS media_assets (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    file_name VARCHAR(255) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    mime_type VARCHAR(120) NOT NULL,
    file_size BIGINT NOT NULL DEFAULT 0,
    bucket VARCHAR(120) NOT NULL DEFAULT 'retail-platform-docs',
    object_key VARCHAR(500) NOT NULL,
    public_url VARCHAR(500) NOT NULL,
    category VARCHAR(60) NOT NULL DEFAULT 'GENERAL',
    alt_text_en VARCHAR(300),
    alt_text_ar VARCHAR(300),
    caption_en VARCHAR(500),
    caption_ar VARCHAR(500),
    uploaded_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS content_revisions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    entity_type VARCHAR(60) NOT NULL,
    entity_id UUID NOT NULL,
    version_number INT NOT NULL,
    snapshot JSONB NOT NULL,
    changed_by UUID,
    change_note VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_content_revisions_entity ON content_revisions(entity_type, entity_id, version_number DESC);

CREATE TABLE IF NOT EXISTS content_approvals (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    entity_type VARCHAR(60) NOT NULL,
    entity_id UUID NOT NULL,
    from_status VARCHAR(20) NOT NULL,
    to_status VARCHAR(20) NOT NULL,
    reviewer_id UUID,
    reviewer_name VARCHAR(255),
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS cms_audit_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    actor_id UUID,
    actor_name VARCHAR(255),
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id UUID,
    details JSONB NOT NULL DEFAULT '{}',
    ip_address VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_cms_audit_logs_created ON cms_audit_logs(created_at DESC);
