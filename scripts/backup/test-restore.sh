#!/usr/bin/env bash
# Backs up a throwaway database, restores it, and compares every table.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
export POSTGRES_CONTAINER=jobdog-backup-test
folder=$(mktemp -d)
trap 'docker rm -f "$POSTGRES_CONTAINER" > /dev/null; rm -rf "$folder"' EXIT

docker run -d --name "$POSTGRES_CONTAINER" -e POSTGRES_DB=jobdog -e POSTGRES_USER=jobdog -e POSTGRES_PASSWORD=jobdog postgres:15-alpine > /dev/null
until docker exec "$POSTGRES_CONTAINER" psql -h 127.0.0.1 -U jobdog -d jobdog -c 'SELECT 1' > /dev/null 2>&1; do sleep 1; done
sql() { docker exec -i "$POSTGRES_CONTAINER" psql -v ON_ERROR_STOP=1 -q -U jobdog -d "$1" -At; }

for migration in $(ls "$here"/../../services/backend-api/src/main/resources/db/migration/V*.sql | sort -V); do
  sql jobdog < "$migration"
done
sql jobdog <<'SQL'
INSERT INTO users (id, email, password_hash, display_name, role, created_at, updated_at)
SELECT gen_random_uuid(), 'person' || n || '@example.com', 'x', 'Zoë ' || n, 'USER', now(), now() FROM generate_series(1, 50) n;
INSERT INTO jobs (id, source, source_url, title, company, description_text, description_hash, status, scraped_at, created_at, updated_at)
SELECT gen_random_uuid(), 'test', 'https://example.com/' || n, 'Intern ' || n, 'Acme', repeat('text ', 200), 'x', 'ACTIVE', now(), now(), now() FROM generate_series(1, 500) n;
INSERT INTO applications (id, user_id, job_id, status, applied_at, created_at, updated_at)
SELECT gen_random_uuid(), (SELECT id FROM users LIMIT 1), id, 'APPLIED', now(), now(), now() FROM jobs LIMIT 40;
SQL

fingerprint() {
  for table in $(sql "$1" <<< "SELECT tablename FROM pg_tables WHERE schemaname = 'public' ORDER BY 1"); do
    echo "$table $(sql "$1" <<< "SELECT count(*), md5(coalesce(string_agg(t::text, '' ORDER BY t::text), '')) FROM \"$table\" t")"
  done
}

"$here/backup.sh" "$folder"
"$here/restore.sh" "$folder"/jobdog-*.dump jobdog_restored
if "$here/restore.sh" "$folder"/jobdog-*.dump jobdog 2> /dev/null; then
  echo "The restore overwrote an existing database" >&2
  exit 1
fi
diff <(fingerprint jobdog) <(fingerprint jobdog_restored)
echo "Every table matches after the restore"
