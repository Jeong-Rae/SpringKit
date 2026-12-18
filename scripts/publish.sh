#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

case ${1:-} in
    open|update) ;;
    '') ;;
    *) echo 'publish [open|update ...]' >&2; exit 2 ;;
esac

branch=$(git symbolic-ref --short HEAD)
if [[ $branch == develop || -n $(git status --porcelain) ]]; then
    echo '변경을 모두 커밋한 작업 브랜치에서 실행하세요.' >&2
    exit 1
fi
git fetch origin develop
base=$(git merge-base HEAD FETCH_HEAD)
export SPOTLESS_RATCHET_FROM=$base

for tool in tools/* libraries/*; do
    [[ -d $tool ]] || continue
    paths=("$tool")
    if [[ $tool == tools/agent-guidebook ]]; then paths+=(install.sh); fi
    if [[ $tool == tools/spring-initialize ]]; then paths+=(shared/gradle springkit); fi
    if git diff --quiet "$base" HEAD -- "${paths[@]}"; then continue; fi
    if [[ -x $tool/test.sh ]]; then "$tool/test.sh"; fi
    [[ -x $tool/gradlew ]] || continue
    (
        cd "$tool"
        ./gradlew spotlessApply
        git add -u -- .
        ./gradlew test
        if [[ -d tests ]]; then
            PYTHONPATH=bin python3 -B -m unittest discover -s tests
        fi
    )
done
git diff --exit-code
if ! git diff --cached --quiet; then
    git commit -m '[Lint] 코드 포멧팅 적용'
fi
if (($#)); then
    exec workflow review "$@"
fi
exec git push -u origin "HEAD:refs/heads/$branch"
