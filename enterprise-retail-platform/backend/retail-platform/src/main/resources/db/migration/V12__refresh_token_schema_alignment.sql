DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'refresh_tokens' AND column_name = 'revocation_reason'
    ) THEN
        ALTER TABLE refresh_tokens ADD COLUMN revocation_reason VARCHAR(100);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'refresh_tokens' AND column_name = 'updated_at'
    ) THEN
        ALTER TABLE refresh_tokens ADD COLUMN updated_at TIMESTAMPTZ DEFAULT NOW();
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'refresh_tokens' AND column_name = 'revoked_reason'
    ) THEN
        UPDATE refresh_tokens
        SET revocation_reason = COALESCE(revocation_reason, revoked_reason)
        WHERE revocation_reason IS NULL;
    END IF;
END $$;
