DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'users' AND column_name = 'tenant_id'
    ) THEN
        ALTER TABLE users ADD COLUMN tenant_id UUID REFERENCES tenants(id);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'users' AND column_name = 'created_by'
    ) THEN
        ALTER TABLE users ADD COLUMN created_by UUID;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'users' AND column_name = 'updated_by'
    ) THEN
        ALTER TABLE users ADD COLUMN updated_by UUID;
    END IF;
END $$;

UPDATE users u
SET tenant_id = t.id
FROM tenants t
WHERE u.tenant_id IS NULL
  AND t.code = 'default';

UPDATE users u
SET tenant_id = t.id
FROM tenants t
WHERE u.tenant_id IS NULL
  AND t.id = (SELECT id FROM tenants ORDER BY created_at ASC LIMIT 1);

ALTER TABLE users ALTER COLUMN tenant_id SET NOT NULL;

