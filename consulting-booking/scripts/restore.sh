#!/usr/bin/env sh
set -eu
if [ "$#" -ne 1 ] || [ ! -f "$1" ]; then printf 'Usage: sh restore.sh /absolute/path/backup.sql.gz\n' >&2; exit 1; fi
archive=$(realpath "$1")
cd "$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
docker compose stop backend
temporary=$(mktemp)
trap 'rm -f -- "$temporary"' EXIT HUP INT TERM
gzip -dc "$archive" > "$temporary"
docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysql -u root consulting_booking' < "$temporary"
docker compose start backend
printf 'Restored database. Restore the matching uploads volume as described in README.md.\n'
