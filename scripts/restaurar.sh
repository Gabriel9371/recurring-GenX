#!/usr/bin/env bash
# Substitui TODO o banco atual pelo conteudo de um backup feito por scripts/backup.sh.
# Antes, salva uma copia do banco atual. Se algo falhar no meio, nada muda.
set -euo pipefail

if [ $# -ne 1 ] || [ ! -f "$1" ]; then
    echo "Uso: scripts/restaurar.sh backups/ARQUIVO.dump" >&2
    exit 1
fi
backup="$(realpath "$1")"
cd "$(dirname "$0")/.."

CONTAINER="${CONTAINER:-recurring-genx-postgres}"
sql() { docker exec -i "$CONTAINER" sh -c 'psql -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' sh "$@"; }

if ! docker exec "$CONTAINER" true 2>/dev/null; then
    echo "O banco não está rodando. Inicie com: docker compose up -d" >&2
    exit 1
fi
conexoes="$(sql -At -c "SELECT count(*) FROM pg_stat_activity WHERE datname = current_database() AND pid <> pg_backend_pid()" < /dev/null)"
if [ "$conexoes" -ne 0 ]; then
    echo "Há programas usando o banco. Pare o backend (Ctrl+C) e tente de novo." >&2
    exit 1
fi

# Converte antes de apagar qualquer coisa: arquivo ruim para aqui.
umask 077
script="$(mktemp)"
trap 'rm -f "$script"' EXIT
echo 'SET client_min_messages = warning; DROP SCHEMA public CASCADE; CREATE SCHEMA public;' > "$script"
docker exec -i "$CONTAINER" pg_restore --no-owner -f - < "$backup" >> "$script"

echo "Isto apaga os dados atuais e volta para: $(basename "$backup")"
read -r -p "Digite RESTAURAR para continuar: " resposta
if [ "$resposta" != "RESTAURAR" ]; then
    echo "Cancelado. Nada mudou."
    exit 1
fi

echo "Salvando o banco atual antes de restaurar..."
scripts/backup.sh
sql --single-transaction < "$script" > /dev/null
echo "Pronto. Inicie o backend de novo."
