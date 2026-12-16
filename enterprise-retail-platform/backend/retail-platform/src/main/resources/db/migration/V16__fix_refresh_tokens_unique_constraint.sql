-- Allow multiple revoked/rotated refresh_tokens rows per (user_id, device_id) so rotation
-- and replay detection work while enforcing uniqueness only on active (unrevoked) tokens.

ALTER TABLE refresh_tokens
    DROP CONSTRAINT IF EXISTS refresh_tokens_user_id_device_id_key;

CREATE UNIQUE INDEX IF NOT EXISTS uq_refresh_tokens_active_user_device
    ON refresh_tokens (user_id, device_id)
    WHERE revoked_at IS NULL;
