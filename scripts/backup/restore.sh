#!/usr/bin/env bash
# Usage: restore.sh <file.dump> <new database name>. It never writes to an existing database.
set -euo pipefail

file=${1:?Give the backup file}
target=${2:?Give a name for the new database}
container=${POSTGRES_CONTAINER:-jobdog-postgres}
user=${POSTGRES_ACCOUNT:-jobdog}

if [ "$(docker exec "$container" psql -U "$user" -d postgres -Atc "SELECT 1 FROM pg_database WHERE datname = '$target'")" = "1" ]; then
  echo "A database named $target already exists. Choose another name." >&2
  exit 1
fi

docker exec "$container" createdb -U "$user" "$target"
docker exec -i "$container" pg_restore -U "$user" -d "$target" --no-owner --exit-on-error < "$file"
docker exec "$container" psql -U "$user" -d "$target" -Atc \
  "SELECT 'jobs ' || (SELECT count(*) FROM jobs) || ', users ' || (SELECT count(*) FROM users) || ', applications ' || (SELECT count(*) FROM applications)"
