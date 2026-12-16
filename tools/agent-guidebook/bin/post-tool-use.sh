#!/usr/bin/env bash
set -u
[[ "${GUIDEBOOK_EVALUATOR:-}" == 1 ]] && exit 0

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

socket="${GUIDEBOOK_SOCKET:-}"
if [[ -z "$socket" && -z "${GUIDEBOOK_TRACE:-}" ]]; then
  exec "$app_executable"
fi

export GUIDEBOOK_CALL="$BASHPID-${EPOCHREALTIME:-$SECONDS}"
log_process() {
  [[ -n "${GUIDEBOOK_TRACE:-}" ]] || return 0
  { printf '%s\tprocess\t%s\t%s\n' "$GUIDEBOOK_CALL" "$1" "$2" >> "$GUIDEBOOK_TRACE"; } 2>/dev/null || :
}

run_client() {
  local directory=${socket%/*}
  if [[ "$socket" != /* || ! -O "$directory" || "$(stat -Lc %a -- "$directory")" != 700 ]]; then
    printf '%s\n' '현재 사용자의 권한 700 소켓 디렉터리가 필요합니다.' >&2
    return 64
  fi
  { printf '%s\n' "$GUIDEBOOK_CALL"; cat; } |
    timeout -k 1 8 "${GUIDEBOOK_CLIENT:?GUIDEBOOK_CLIENT 경로가 필요합니다.}" "$socket"
}

log_process start 0
start=${EPOCHREALTIME:-0}
if [[ -n "$socket" ]]; then
  run_client
else
  export GUIDEBOOK_STARTED_US="${start/./}"
  "$app_executable"
fi
status=$?
end=${EPOCHREALTIME:-0}
log_process "$status" "$(( (${end/./} - ${start/./}) * 1000 ))"
exit "$status"
