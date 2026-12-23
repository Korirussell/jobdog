# Database backups

`backup.sh` saves the whole database to `~/jobdog-backups` on the server and keeps 7 days. With a bucket set, it also copies each file
off the server. Set one: a backup on the same disk does not survive losing the server.

`test-restore.sh` runs in the Backups pipeline. It backs up a test database, restores it, and compares every table.

## Turn it on

On the server:

1. In Cloudflare R2, create a private bucket for backups, separate from the resumes one, and an API token that can only use that bucket.
   Add a lifecycle rule that deletes files after 30 days.
2. Create `~/jobdog-backup.env` and run `chmod 600 ~/jobdog-backup.env`:
   ```
   BACKUP_BUCKET=jobdog-backups
   BACKUP_ENDPOINT=https://<account-id>.r2.cloudflarestorage.com
   BACKUP_ACCESS_KEY=...
   BACKUP_SECRET_KEY=...
   ```
3. Run it once and check that the file reaches the bucket:
   ```
   set -a; . ~/jobdog-backup.env; set +a; ~/jobdog/scripts/backup/backup.sh
   ```
4. Run `crontab -e` and add this line (9:20 UTC every day):
   ```
   20 9 * * * set -a; . $HOME/jobdog-backup.env; set +a; $HOME/jobdog/scripts/backup/backup.sh >> $HOME/jobdog-backups/backup.log 2>&1
   ```
   Amazon Linux 2023 has no cron by default: `sudo dnf install -y cronie && sudo systemctl enable --now crond`.

Backups hold personal data. When someone deletes their account, copies stay in backups until they expire, at most 30 days with the rule above.

## Restore

1. Restore into a new database. Nothing in use is touched:
   ```
   ~/jobdog/scripts/backup/restore.sh ~/jobdog-backups/jobdog-<time>.dump jobdog_restored
   ```
2. Check the counts it prints.
3. Swap the databases:
   ```
   cd ~/jobdog && docker compose stop backend-api scraper-worker
   docker exec jobdog-postgres psql -U jobdog -d postgres -c 'ALTER DATABASE jobdog RENAME TO jobdog_broken'
   docker exec jobdog-postgres psql -U jobdog -d postgres -c 'ALTER DATABASE jobdog_restored RENAME TO jobdog'
   docker compose up -d
   ```
4. Once the site works, drop `jobdog_broken`.
