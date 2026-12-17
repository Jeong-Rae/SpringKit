#!/usr/bin/env bash
set -euo pipefail

cd "$(git rev-parse --show-toplevel)"
git fetch origin develop
if ! git merge-base --is-ancestor origin/develop HEAD; then
  echo '현재 브랜치에 최신 origin/develop을 반영한 뒤 다시 실행하세요.' >&2
  exit 1
fi

tree=$(git write-tree)
snapshot=$(mktemp -d)
trap 'rm -rf -- "$snapshot"' EXIT
git archive "$tree" | tar -x -C "$snapshot"
cd "$snapshot"
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE GIT_COMMON_DIR

# 포맷이 스테이징한 내용을 바꿨는지 확인할 기준을 만듭니다.
git init --quiet
git add --force --all
PYTHONPATH=tools/agent-guidebook/bin python3 -B -m unittest discover -s tools/agent-guidebook/tests
(
  cd agent-guidebook
  ./gradlew spotlessApply
  if ! git diff --quiet; then
    echo '포맷이 변경됐습니다. 원래 작업 공간에서 spotlessApply를 실행하고 다시 스테이징하세요.' >&2
    exit 1
  fi
  ./gradlew test --tests 'com.springkit.agentguidebook.*'
  ./gradlew build releaseTar
)
assets="$snapshot/tools/agent-guidebook/build/distributions"
archive=agent-guidebook-linux-x64.tar.gz
(cd "$assets"; sha256sum "$archive" > "$archive.sha256")
bash tools/agent-guidebook/tests/test-install.sh "$assets"
echo "검증을 통과한 Git 트리 $tree"
