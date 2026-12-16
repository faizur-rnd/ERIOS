-- Native IAM: Add password_hash column to users table
-- This enables native password-based authentication independent of Keycloak

-- Add password_hash column to users table
ALTER TABLE users
ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255);

-- Add index for username lookups (for native auth)
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);

-- Add comment
COMMENT ON COLUMN users.password_hash IS 'BCrypt hash of the user password for native IAM authentication. Null for Keycloak-only users.';
