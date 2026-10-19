-- An application is a record of where you applied; it should outlive the resume file you used.
-- Deleting a resume now detaches it from applications instead of being blocked.
ALTER TABLE applications ALTER COLUMN resume_id DROP NOT NULL;

-- Resume Battle was removed from the product; its table held a hard FK to resumes that would
-- also block deleting any resume that had been used to create a challenge.
DROP TABLE IF EXISTS battle_challenges;
