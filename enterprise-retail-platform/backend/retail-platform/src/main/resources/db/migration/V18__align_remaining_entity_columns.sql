-- Align remaining entity columns across organization, stores, identity, and audit_events with JPA mappings

ALTER TABLE regions
    ADD COLUMN IF NOT EXISTS timezone VARCHAR(50),
    ADD COLUMN IF NOT EXISTS currency VARCHAR(3);

ALTER TABLE departments
    ADD COLUMN IF NOT EXISTS store_id UUID REFERENCES stores(id),
    ADD COLUMN IF NOT EXISTS department_type VARCHAR(50);

ALTER TABLE store_departments
    ADD COLUMN IF NOT EXISTS is_primary BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS floor_area_sqm NUMERIC(10, 2),
    ADD COLUMN IF NOT EXISTS capacity INTEGER,
    ADD COLUMN IF NOT EXISTS manager_id UUID,
    ADD COLUMN IF NOT EXISTS settings JSONB NOT NULL DEFAULT '{}'::jsonb;

ALTER TABLE user_store_assignments
    ADD COLUMN IF NOT EXISTS is_primary BOOLEAN NOT NULL DEFAULT false,
    ADD COLUMN IF NOT EXISTS valid_until TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS assigned_by UUID REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS settings JSONB NOT NULL DEFAULT '{}'::jsonb;

ALTER TABLE audit_events
    ADD COLUMN IF NOT EXISTS action VARCHAR(100) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS timestamp TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
