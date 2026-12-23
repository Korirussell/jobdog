ALTER TABLE jobs
    ADD COLUMN no_sponsorship        BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN citizenship_required  BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN clearance_required    BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN advanced_degree       BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN eligibility_evidence  JSONB       NOT NULL DEFAULT '{}',
    ADD COLUMN pay_min               NUMERIC(12, 2),
    ADD COLUMN pay_max               NUMERIC(12, 2),
    ADD COLUMN pay_currency          VARCHAR(3),
    ADD COLUMN pay_period            VARCHAR(8),
    ADD COLUMN pay_annual_min        NUMERIC(12, 2),
    ADD COLUMN merged_into           UUID REFERENCES jobs (id) ON DELETE SET NULL,
    ADD COLUMN merge_reason          VARCHAR(32),
    ADD COLUMN facts_version         INTEGER     NOT NULL DEFAULT 0;

CREATE INDEX idx_jobs_merged_into ON jobs (merged_into) WHERE merged_into IS NOT NULL;
CREATE INDEX idx_jobs_facts_version ON jobs (facts_version) WHERE status = 'ACTIVE';
