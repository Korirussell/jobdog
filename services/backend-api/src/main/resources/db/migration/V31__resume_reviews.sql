ALTER TABLE resume_analyses
    ADD COLUMN rubric_version   INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN top_edits        JSONB   NOT NULL DEFAULT '[]',
    ADD COLUMN characters_read  INTEGER,
    ADD COLUMN characters_total INTEGER;

ALTER TABLE resumes
    ADD COLUMN failure_reason VARCHAR(32);
