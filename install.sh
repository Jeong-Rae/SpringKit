#!/bin/sh
# Run via curl | sh. Only invoke main once the entire script has arrived.
set -eu

fail() {
    printf 'Guidebook: %s\n' "$*" >&2
    exit 1
}

main() {
    [ "$(uname -s)-$(uname -m)" = Linux-x86_64 ] || fail "Linux x86-64가 필요합니다."
    : "${HOME:?HOME is required}"
    for tool in curl tar sha256sum mktemp bash install git flock python3 java; do
        command -v "$tool" >/dev/null || fail "$tool 명령이 필요합니다."
    done
    bash -c '(( BASH_VERSINFO[0] >= 5 ))' || fail "Bash 5 이상이 필요합니다."
    python3 -c 'import sys; sys.exit(sys.version_info < (3, 11))' || fail "Python 3.11 이상이 필요합니다."
    "${JAVA_HOME:+$JAVA_HOME/bin/}java" -version 2>&1 | grep -q 'version "25[."]' || fail "Java 25가 필요합니다."

    archive=agent-guidebook-linux-x64.tar.gz
    url=https://github.com/Jeong-Rae/SpringKit/releases/latest/download
    tmp=$(mktemp -d)
    trap 'rm -rf -- "$tmp"' EXIT
    trap 'exit 1' HUP INT TERM
    (
        cd "$tmp"
        for file in "$archive.sha256" "$archive"; do
            curl --proto '=https' --proto-redir '=https' -fsSL --retry 3 -o "$file" "$url/$file"
        done
        [ "$(sha256sum "$archive")" = "$(cat "$archive.sha256")" ] || fail "SHA-256 검증에 실패했습니다."
        tar -xzf "$archive"
        bash agent-guidebook/bin/install-local.sh
    )
    printf 'Guidebook 설치 완료. 서버를 시작하세요.\n  "%s/.local/bin/guidebook"\n' "$HOME"
    printf '다른 터미널에서 사용할 Git 저장소로 이동해 Hook을 등록하세요.\n  "%s/.local/bin/guidebook" hook\n' "$HOME"
}

main
