#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export PATH="$HOME/.local/bin:$PATH"
export CODEX_HOME="${CODEX_HOME:-$HOME/.codex}"
mkdir -p "$HOME/.local/bin" "$CODEX_HOME"

if ! command -v rtk >/dev/null; then
    [[ $(uname -sm) == "Linux x86_64" ]] || { echo "RTK를 먼저 설치하세요." >&2; exit 1; }
    tmp=$(mktemp -d)
    trap 'rm -rf "$tmp"' EXIT
    curl -fsSL --retry 3 https://github.com/rtk-ai/rtk/releases/download/v0.46.0/rtk-x86_64-unknown-linux-musl.tar.gz -o "$tmp/rtk.tar.gz"
    echo "79aa5b89c69566bbfeceb66c8a27cfbe52237fc7ee3e683115f43745a3262d21  $tmp/rtk.tar.gz" | sha256sum -c -
    tar -xzf "$tmp/rtk.tar.gz" -C "$tmp" rtk
    install -m 755 "$tmp/rtk" "$HOME/.local/bin/rtk"
fi
if ! command -v zg >/dev/null; then
    npm install --global --prefix "$HOME/.local" @zvec/zvec-grep@0.2.1
fi
rtk --version
zg --version
rtk init --global --codex
if [[ ! -e "$CODEX_HOME/ZG.md" ]]; then
    install -m 644 ZG.md "$CODEX_HOME/ZG.md"
fi
agents="$CODEX_HOME/AGENTS.md"
if ! grep -Fxq "@$CODEX_HOME/ZG.md" "$agents"; then
    printf '\n@%s/ZG.md\n' "$CODEX_HOME" >> "$agents"
fi
echo '새 터미널에서도 ~/.local/bin을 PATH에 포함하세요. 새 Codex 세션부터 적용됩니다.'
