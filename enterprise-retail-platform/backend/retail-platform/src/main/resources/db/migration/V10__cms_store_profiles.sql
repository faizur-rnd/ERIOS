CREATE TABLE IF NOT EXISTS cms_store_profiles (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    slug VARCHAR(150) NOT NULL UNIQUE,
    name_en VARCHAR(255) NOT NULL,
    name_ar VARCHAR(255),
    short_desc_en VARCHAR(500),
    short_desc_ar VARCHAR(500),
    description_en TEXT,
    description_ar TEXT,
    logo_url VARCHAR(500),
    cover_url VARCHAR(500),
    storefront_url VARCHAR(500) NOT NULL,
    branding_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    content_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    translation_status_ar VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (translation_status_ar IN ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
    publishing_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
        CHECK (publishing_status IN ('DRAFT', 'REVIEW', 'APPROVED', 'SCHEDULED', 'PUBLISHED', 'ARCHIVED')),
    scheduled_at TIMESTAMPTZ,
    published_at TIMESTAMPTZ,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_cms_store_profiles_slug ON cms_store_profiles(slug);
CREATE INDEX IF NOT EXISTS idx_cms_store_profiles_status ON cms_store_profiles(publishing_status);
