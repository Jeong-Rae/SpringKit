#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export HOME=$(mktemp -d)
trap 'rm -rf "$HOME"' EXIT
export CODEX_HOME="$HOME/custom"
mkdir -p "$CODEX_HOME"
echo '기존 지시사항' > "$CODEX_HOME/AGENTS.md"
./install.sh
grep -Fx '기존 지시사항' "$CODEX_HOME/AGENTS.md"
for name in RTK ZG; do
    test -s "$CODEX_HOME/$name.md"
    grep -Fx "@$CODEX_HOME/$name.md" "$CODEX_HOME/AGENTS.md"
done
cp "$CODEX_HOME/AGENTS.md" "$HOME/expected"
echo '개인 설정' >> "$CODEX_HOME/ZG.md"
./install.sh
cmp "$HOME/expected" "$CODEX_HOME/AGENTS.md"
grep -Fx '개인 설정' "$CODEX_HOME/ZG.md"
