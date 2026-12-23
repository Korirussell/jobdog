ALTER TABLE applications
    ALTER COLUMN job_id DROP NOT NULL,
    ALTER COLUMN applied_at DROP NOT NULL,
    ADD COLUMN opened_at TIMESTAMPTZ,
    ADD COLUMN job_title VARCHAR(255),
    ADD COLUMN company   VARCHAR(255),
    ADD COLUMN job_url   VARCHAR(2048),
    ADD CONSTRAINT applications_name_a_job CHECK (job_id IS NOT NULL OR (job_title IS NOT NULL AND company IS NOT NULL));

CREATE TABLE application_events (
    id             UUID PRIMARY KEY,
    application_id UUID        NOT NULL REFERENCES applications (id) ON DELETE CASCADE,
    status         VARCHAR(32) NOT NULL,
    changed_at     TIMESTAMPTZ NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_application_events_application ON application_events (application_id, changed_at);

INSERT INTO application_events (id, application_id, status, changed_at, created_at, updated_at)
SELECT gen_random_uuid(), id, 'APPLIED', applied_at, now(), now()
FROM applications;

INSERT INTO application_events (id, application_id, status, changed_at, created_at, updated_at)
SELECT gen_random_uuid(), id, status, greatest(updated_at, applied_at), now(), now()
FROM applications
WHERE status NOT IN ('APPLIED', 'SCORED');
