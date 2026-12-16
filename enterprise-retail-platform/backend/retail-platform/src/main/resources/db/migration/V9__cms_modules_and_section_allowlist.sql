-- V9: CMS Module Registry + Page Section Allowlist & Page/Section Enable/Lock flags

CREATE TABLE IF NOT EXISTS cms_modules (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    module_key VARCHAR(100) NOT NULL UNIQUE,
    module_name_en VARCHAR(150) NOT NULL,
    module_name_ar VARCHAR(150),
    description_en TEXT,
    description_ar TEXT,
    route_path VARCHAR(200),
    is_enabled BOOLEAN NOT NULL DEFAULT true,
    is_core BOOLEAN NOT NULL DEFAULT false,
    required_role VARCHAR(50),
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO cms_modules (module_key, module_name_en, module_name_ar, route_path, is_enabled, is_core, required_role, display_order) VALUES
('corporate-pages', 'Corporate Pages', 'الصفحات المؤسسية', '/admin/pages', true, true, 'CMS_EDITOR', 1),
('business-divisions', 'Business Divisions', 'قطاعات الأعمال', '/admin/businesses', true, false, 'BUSINESS_MANAGER', 2),
('brand-portfolio', 'Brand Portfolio', 'محفظة العلامات التجارية', '/admin/brands', true, false, 'BRAND_MANAGER', 3),
('news-insights', 'News & Insights', 'الأخبار والرؤى', '/admin/news', true, false, 'CMS_EDITOR', 4),
('careers-recruitment', 'Careers & Recruitment', 'التوظيف والوظائف', '/admin/careers', true, false, 'HR_MANAGER', 5),
('media-library', 'Media Library', 'مكتبة الوسائط', '/admin/media', true, false, 'MEDIA_MANAGER', 6),
('enquiries', 'Enquiries', 'الاستفسارات', '/admin/enquiries', true, false, 'ENQUIRY_MANAGER', 7),
('corporate-resources', 'Corporate Resources', 'الموارد المؤسسية', '/admin/resources', true, false, 'MEDIA_MANAGER', 8),
('leadership-governance', 'Leadership & Governance', 'القيادة والحوكمة', '/admin/settings/leadership', true, false, 'CMS_EDITOR', 9),
('translations', 'Translations', 'الترجمات', '/admin/translations', true, false, 'CMS_EDITOR', 10),
('audit-logs', 'Audit Logs', 'سجلات التدقيق', '/admin/settings/audit-logs', true, true, 'CMS_REVIEWER', 11)
ON CONFLICT (module_key) DO NOTHING;

CREATE INDEX IF NOT EXISTS idx_cms_modules_enabled ON cms_modules(is_enabled);
CREATE INDEX IF NOT EXISTS idx_cms_modules_key ON cms_modules(module_key);

ALTER TABLE corporate_pages
    ADD COLUMN IF NOT EXISTS allowed_section_types JSONB NOT NULL DEFAULT '[]'::jsonb;

ALTER TABLE corporate_pages
    ADD COLUMN IF NOT EXISTS is_enabled BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE page_sections
    ADD COLUMN IF NOT EXISTS is_locked BOOLEAN NOT NULL DEFAULT false;
