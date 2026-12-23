CREATE TABLE email_preferences (
    user_id         UUID PRIMARY KEY REFERENCES users (id),
    unsubscribe_key UUID        NOT NULL UNIQUE,
    emails_on       BOOLEAN     NOT NULL DEFAULT TRUE,
    closed_job_news BOOLEAN     NOT NULL DEFAULT TRUE,
    last_checked_on DATE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE job_alerts (
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL REFERENCES users (id),
    name       VARCHAR(200) NOT NULL,
    criteria   JSONB        NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_job_alerts_user_criteria UNIQUE (user_id, criteria)
);

CREATE TABLE alert_digests (
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL REFERENCES users (id),
    day        DATE         NOT NULL,
    status     VARCHAR(16)  NOT NULL,
    subject    VARCHAR(200) NOT NULL,
    body       TEXT,
    attempts   INTEGER      NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    sent_at    TIMESTAMPTZ,
    CONSTRAINT uq_alert_digests_user_day UNIQUE (user_id, day)
);
CREATE INDEX idx_alert_digests_pending ON alert_digests (created_at) WHERE status = 'PENDING';

CREATE TABLE alert_deliveries (
    user_id   UUID NOT NULL REFERENCES users (id),
    job_id    UUID NOT NULL REFERENCES jobs (id) ON DELETE CASCADE,
    digest_id UUID REFERENCES alert_digests (id) ON DELETE SET NULL,
    PRIMARY KEY (user_id, job_id)
);
CREATE INDEX idx_alert_deliveries_digest ON alert_deliveries (digest_id);

ALTER TABLE saved_jobs
    ADD COLUMN closed_notice_at     TIMESTAMPTZ,
    ADD COLUMN closed_notice_digest UUID;

CREATE TABLE usage_counts (
    day   DATE        NOT NULL,
    event VARCHAR(32) NOT NULL,
    count BIGINT      NOT NULL,
    PRIMARY KEY (day, event)
);
