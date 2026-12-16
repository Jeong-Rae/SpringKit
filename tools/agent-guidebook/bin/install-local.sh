#!/usr/bin/env bash
set -euo pipefail

bin=$(cd -- "$(dirname -- "$0")" && pwd)
build="$bin/../build"
dist="$build/install/agent-guidebook"
target="$HOME/.local/share/agent-guidebook"
if [[ ! -x "$dist/bin/agent-guidebook" || ! -x "$build/guidebook-client" ]]; then
  echo 'agent-guidebook에서 ./gradlew --no-daemon nativeClient를 먼저 실행하세요.' >&2
  exit 1
fi

install -d "$target" "$HOME/.local/bin"
cp -R "$dist/." "$target/"
install -m 755 "$build/guidebook-client" "$target/bin/guidebook-client"
install -m 644 "$bin/score.py" "$target/bin/score.py"
install -m 644 "$bin/snapshot_worker.py" "$target/bin/snapshot_worker.py"
install -m 644 "$bin/snapshot_mail.py" "$target/bin/snapshot_mail.py"
install -m 644 "$bin/register-hook.py" "$target/bin/register-hook.py"
install -m 755 "$bin/guidebook" "$HOME/.local/bin/guidebook"
