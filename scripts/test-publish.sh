#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
git init -q --bare "$tmp/origin"
git init -q -b develop "$tmp/work"
mkdir "$tmp/work/scripts"
cp springkit "$tmp/work"
cp scripts/publish.sh "$tmp/work/scripts"
cd "$tmp/work"
git config user.name Test
git config user.email test@example.org
git remote add origin "$tmp/origin"
mkdir -p tools/{one,two}
cat > tools/one/gradlew <<'GRADLE'
#!/usr/bin/env bash
set -eu
test "$SPOTLESS_RATCHET_FROM" = "$(git rev-parse develop)"
case "$1" in
    spotlessApply) sed -i 's/bad/good/' code ;;
    test) grep -qx good code ;;
    *) exit 1 ;;
esac
GRADLE
printf '#!/bin/sh\nexit 1\n' >tools/two/gradlew
chmod +x tools/*/gradlew
git add .
git commit -qm base
git push -q origin develop
git switch -qc feature/test
mkdir tools/shell
printf '#!/bin/sh\ntouch "$TEST_MARKER"\n' >tools/shell/test.sh
chmod +x tools/shell/test.sh
export TEST_MARKER="$tmp/verified"
echo bad >tools/one/code
git add .
git commit -qm change
./springkit publish
test "$(git log -1 --format=%s)" = '[Lint] 코드 포멧팅 적용'
test -f "$TEST_MARKER"
head=$(git rev-parse HEAD)
./springkit publish
test "$(git rev-parse HEAD)" = "$head"
echo fail >tools/one/code
if ./springkit publish; then exit 1; fi
git commit -qam failure
if ./springkit publish; then exit 1; fi
test "$(git --git-dir="$tmp/origin" rev-parse feature/test)" = "$head"
