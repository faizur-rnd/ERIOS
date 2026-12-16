-- Align cross_store_permissions and regions columns with JPA entities

ALTER TABLE cross_store_permissions
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE regions
    ADD COLUMN IF NOT EXISTS country_id UUID REFERENCES countries(id) ON DELETE SET NULL;

UPDATE regions r
SET country_id = le.country_id
FROM legal_entities le
WHERE r.legal_entity_id = le.id
  AND r.country_id IS NULL;
