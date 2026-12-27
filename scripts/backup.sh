#!/usr/bin/env bash
# Salva uma copia do banco em backups/. Pode rodar com o sistema aberto.
set -euo pipefail
cd "$(dirname "$0")/.."

CONTAINER="${CONTAINER:-recurring-genx-postgres}"
PASTA="${PASTA_BACKUP:-backups}"

if ! docker exec "$CONTAINER" true 2>/dev/null; then
    echo "O banco não está rodando. Inicie com: docker compose up -d" >&2
    exit 1
fi

umask 077 # o arquivo tem dados de clientes: so o dono le
mkdir -p "$PASTA"
arquivo="$PASTA/recurring-genx-$(date +%Y-%m-%d-%H%M%S).dump"
trap 'rm -f "$arquivo.parcial"' EXIT

docker exec "$CONTAINER" sh -c 'pg_dump -Fc -U "$POSTGRES_USER" "$POSTGRES_DB"' > "$arquivo.parcial"
# So vira backup se o arquivo estiver inteiro e legivel.
docker exec -i "$CONTAINER" pg_restore -f /dev/null < "$arquivo.parcial"
mv "$arquivo.parcial" "$arquivo"

echo "Backup salvo em $arquivo ($(du -h "$arquivo" | cut -f1))"
