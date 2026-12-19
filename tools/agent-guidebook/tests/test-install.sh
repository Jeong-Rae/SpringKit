#!/usr/bin/env bash
set -euo pipefail
# Test the piped installer against the packaged release without publishing it.
export ASSETS="$(realpath "$1")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
export HOME="$work/home" TMPDIR="$work/tmp"
mkdir -p "$HOME" "$TMPDIR" "$work/bin"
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
guidebook="$HOME/.local/bin/guidebook"
test -x "$guidebook"
(
    cd "$work"
    "$guidebook" --help > usage
    grep -F '인수 없이 실행하면 Codex Hook' usage
    for command in http hook dev; do
        grep -E "^  $command +" usage
    done
    if grep -E '^  (investigate|score|snapshot-plan|evaluate|notify|post-tool-use) ' usage; then exit 1; fi
    "$guidebook" dev > usage
    for command in investigate score snapshot-plan evaluate notify; do
        grep -E "^  $command +" usage
        "$guidebook" dev "$command" --help > command-usage
        grep -F "guidebook dev $command" command-usage
    done
    "$guidebook" http --help | grep -F '[<PORT>]'
    "$guidebook" dev score --help | grep -F '<DIR>'
    "$guidebook" dev snapshot-plan --help | grep -F '<FILE>'
    "$guidebook" dev evaluate --help | grep -F '<MODEL>'
    "$guidebook" score --help | grep -F '<DIR>'
    if "$guidebook" http invalid > output 2> error; then exit 1; fi
    test ! -s output
    grep -F '<PORT>' error
)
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
