-- job_snapshots is the append-only history the trend layer reads (see V16), and
-- that history cannot be backfilled. With ON DELETE CASCADE, the scraper's purge
-- of old closed jobs would take every snapshot of those postings with it, the
-- whole lifecycle of every requisition that has closed. Drop the foreign key so
-- snapshots outlive their job row: job_id stays as the posting's identifier, it
-- just no longer has to resolve to a row in `jobs`.
--
-- The scraper's purge refuses to run while this constraint exists, so it never
-- deletes history before this migration has been applied.
ALTER TABLE job_snapshots DROP CONSTRAINT IF EXISTS job_snapshots_job_id_fkey;
