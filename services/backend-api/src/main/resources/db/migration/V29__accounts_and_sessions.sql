ALTER TABLE users
    ADD COLUMN email_verified_at   TIMESTAMPTZ,
    ADD COLUMN sessions_valid_from TIMESTAMPTZ;

UPDATE users SET email_verified_at = created_at WHERE password_hash = 'OAUTH2_LOGIN';

UPDATE users u
SET email = LOWER(TRIM(u.email))
WHERE u.email <> LOWER(TRIM(u.email))
  AND NOT EXISTS (
      SELECT 1 FROM users other
      WHERE other.id <> u.id AND LOWER(TRIM(other.email)) = LOWER(TRIM(u.email))
  );

UPDATE users SET profile_visibility = 'PUBLIC' WHERE share_resume OR share_name IS NOT NULL;

CREATE TABLE user_sessions (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_user_sessions_user ON user_sessions (user_id);

CREATE TABLE account_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    purpose    VARCHAR(32) NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_account_tokens_user ON account_tokens (user_id, purpose);

CREATE TABLE social_identities (
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider   VARCHAR(32)  NOT NULL,
    subject    VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_social_identities_provider_subject UNIQUE (provider, subject)
);
CREATE INDEX idx_social_identities_user ON social_identities (user_id);
