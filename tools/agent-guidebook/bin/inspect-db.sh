#!/usr/bin/env bash
set -eu

db="${2:-$HOME/.adaptive-guidebook/adaptive-guidebook.db}"
case "${1:-recent}" in
  recent)
    query='SELECT session_id, guideline_id, provided_at FROM provision
           ORDER BY julianday(provided_at) DESC, session_id, guideline_id LIMIT 30;'
    ;;
  sessions)
    query='SELECT session_id, COUNT(*) AS provision_count FROM provision
           GROUP BY session_id ORDER BY provision_count DESC, session_id;'
    ;;
  guidelines)
    query='SELECT guideline_id, COUNT(*) AS provision_count FROM provision
           GROUP BY guideline_id ORDER BY provision_count DESC, guideline_id;'
    ;;
  schema)
    query='.schema provision'
    ;;
  *)
    echo "사용법: $0 [recent|sessions|guidelines|schema] [DB 경로]" >&2
    exit 64
    ;;
esac

if [[ ! -f "$db" ]]; then
  echo "제공 이력 DB를 찾을 수 없습니다. $db" >&2
  exit 1
fi
if [[ "$db" != /* ]]; then
  db="$PWD/$db"
fi
exec sqlite3 -init /dev/null -readonly -bail -header -column "$db" "$query"
