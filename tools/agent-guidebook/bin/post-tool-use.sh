#!/usr/bin/env bash
set -u

app_executable="${AGENT_GUIDEBOOK_APP_EXECUTABLE-}"

if [[ -z "$app_executable" ]]; then
  printf '%s\n' '앱 실행 파일 경로가 설정되지 않았습니다.' >&2
  exit 64
fi

if [[ "$app_executable" != /* ]]; then
  printf '%s\n' '앱 실행 파일 경로는 절대 경로여야 합니다.' >&2
  exit 64
fi

if [[ ! -e "$app_executable" ]]; then
  printf '%s\n' '앱 실행 파일을 찾을 수 없습니다.' >&2
  exit 127
fi

if [[ ! -f "$app_executable" || ! -x "$app_executable" ]]; then
  printf '%s\n' '앱 실행 파일을 실행할 수 없습니다.' >&2
  exit 126
fi

if [[ -z "${GUIDEBOOK_TRACE:-}" || -z "${EPOCHREALTIME:-}" ]]; then
  exec "$app_executable"
fi

export GUIDEBOOK_CALL="$BASHPID-$EPOCHREALTIME"
log_process() {
  { printf '%s\tprocess\t%s\t%s\n' "$GUIDEBOOK_CALL" "$1" "$2" >> "$GUIDEBOOK_TRACE"; } 2>/dev/null || :
}
log_process start 0
start=${EPOCHREALTIME/./}
export GUIDEBOOK_STARTED_US="$start"
"$app_executable"
status=$?
log_process "$status" "$(( (${EPOCHREALTIME/./} - start) * 1000 ))"
exit "$status"
