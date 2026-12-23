-- Nothing reads or writes these tables any more. Their links to jobs go first, so the
-- scraper can delete old jobs without knowing about them. A later release drops the tables.
DO $$
DECLARE
    link RECORD;
BEGIN
    FOR link IN
        SELECT conrelid::regclass AS table_name, conname
        FROM pg_constraint
        WHERE contype = 'f' AND confrelid = 'jobs'::regclass
          AND conrelid::regclass::text IN ('benchmark_jobs', 'roast_history', 'ghost_reports')
    LOOP
        EXECUTE format('ALTER TABLE %s DROP CONSTRAINT %I', link.table_name, link.conname);
    END LOOP;
END $$;
