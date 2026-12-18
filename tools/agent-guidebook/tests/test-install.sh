#!/usr/bin/env bash
set -euo pipefail
# Test the piped installer against the packaged release without publishing it.
export ASSETS="$(realpath "$1")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
export HOME="$work/home" TMPDIR="$work/tmp"
export JAVA_HOME="$work/stale-java"
mkdir -p "$HOME" "$TMPDIR" "$work/bin" "$JAVA_HOME/bin"
cat > "$JAVA_HOME/bin/java" <<'MOCK'
#!/bin/sh
if [ "$1" = -version ]; then
    echo 'openjdk version "11.0.30"' >&2
    exit 0
fi
exit 1
MOCK
chmod +x "$JAVA_HOME/bin/java"
cat > "$work/bin/curl" <<'MOCK'
#!/bin/sh
set -eu
while [ "$1" != -o ]; do shift; done
test "$3" = "https://github.com/Jeong-Rae/LyghtKit/releases/latest/download/$2"
cp "$ASSETS/$2" "$2"
if [ "${CORRUPT:-}" = yes ]; then printf x >> "$2"; fi
MOCK
cat > "$work/bin/python3" <<'MOCK'
#!/bin/sh
touch "$HOME/python-called"
exit 127
MOCK
chmod +x "$work/bin/curl" "$work/bin/python3"
export PATH="$work/bin:$PATH"
cat install.sh | sh
test -x "$HOME/.local/bin/guidebook"
"$HOME/.local/share/agent-guidebook/bin/guidebook-client"
git init --quiet "$work/repo"
(cd "$work/repo"; "$HOME/.local/bin/guidebook" hook </dev/null)
grep -F 'guidebook" post-tool-use' "$work/repo/.codex/config.toml"
config="$work/repo/.codex/config.toml"
cp "$config" "$work/registered"
(cd "$work/repo"; "$HOME/.local/bin/guidebook" hook </dev/null)
cmp "$work/registered" "$config"
sed -i 's/guidebook" post-tool-use/guidebook" hook/' "$config"
(cd "$work/repo"; "$HOME/.local/bin/guidebook" hook </dev/null)
cmp "$work/registered" "$config"
echo '[invalid' > "$config"
if (cd "$work/repo"; "$HOME/.local/bin/guidebook" hook </dev/null 2>/dev/null); then exit 1; fi
grep -Fxq '[invalid' "$config"
test ! -e "$HOME/python-called"
echo unchanged > "$HOME/.local/bin/guidebook"
if cat install.sh | CORRUPT=yes sh; then exit 1; fi
grep -qx unchanged "$HOME/.local/bin/guidebook"
test -z "$(ls -A "$TMPDIR")"
