#!/usr/bin/env sh
set -eu
cd "$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
mkdir -p backups
stamp=$(TZ=Asia/Ho_Chi_Minh date +%Y%m%d_%H%M%S)
output="backups/consulting_${stamp}.sql.gz"
temporary="${output}.tmp"
trap 'rm -f -- "$temporary" "${temporary}.sql"' EXIT HUP INT TERM
# MYSQL_PWD is resolved inside the container; credentials are not printed or put in host arguments.
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -u root --single-transaction --routines --triggers --set-gtid-purged=OFF --no-tablespaces consulting_booking' > "${temporary}.sql"
gzip -c "${temporary}.sql" > "$temporary"
rm -f -- "${temporary}.sql"
mv -- "$temporary" "$output"
printf 'Backup: %s\n' "$output"
