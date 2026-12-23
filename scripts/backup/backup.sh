#!/usr/bin/env bash
# Usage: backup.sh [folder]. Settings: see README.md in this folder.
set -euo pipefail

folder=${1:-"$HOME/jobdog-backups"}
container=${POSTGRES_CONTAINER:-jobdog-postgres}
database=${POSTGRES_DATABASE:-jobdog}
user=${POSTGRES_ACCOUNT:-jobdog}
keep_days=${BACKUP_KEEP_DAYS:-7}

umask 077
mkdir -p "$folder"
file="$folder/jobdog-$(date -u +%Y%m%dT%H%M%SZ).dump"
trap 'rm -f "$file.part"' EXIT

docker exec "$container" pg_dump -U "$user" -d "$database" --format=custom --compress=6 > "$file.part"
docker exec -i "$container" pg_restore --list < "$file.part" > /dev/null
mv "$file.part" "$file"
echo "Saved $file ($(du -h "$file" | cut -f1))"

if [ -n "${BACKUP_BUCKET:-}" ]; then
  docker run --rm --memory 200m -v "$folder:/backups:ro" \
    -e AWS_ACCESS_KEY_ID="$BACKUP_ACCESS_KEY" -e AWS_SECRET_ACCESS_KEY="$BACKUP_SECRET_KEY" -e AWS_DEFAULT_REGION=auto \
    amazon/aws-cli s3 cp "/backups/$(basename "$file")" "s3://$BACKUP_BUCKET/" --endpoint-url "$BACKUP_ENDPOINT" --only-show-errors
  echo "Copied to $BACKUP_BUCKET"
fi

find "$folder" -name 'jobdog-*.dump' -mtime "+$keep_days" -delete
