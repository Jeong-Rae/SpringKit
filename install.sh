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
    for tool in curl tar sha256sum mktemp bash install git flock; do
        command -v "$tool" >/dev/null || fail "$tool 명령이 필요합니다."
    done
    bash -c '(( BASH_VERSINFO[0] >= 5 ))' || fail "Bash 5 이상이 필요합니다."
    java=$(command -v java) || java=${JAVA_HOME:+$JAVA_HOME/bin/java}
    [ -n "$java" ] || fail "Java를 찾을 수 없습니다. PATH 또는 JAVA_HOME을 확인하세요."
    java_version=$("$java" -version 2>&1) || fail "Java를 실행할 수 없습니다. ($java)"
    java_major=$(printf '%s\n' "$java_version" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p' | head -n 1)
    [ "${java_major:-0}" -ge 17 ] || fail "Java 17 이상이 필요합니다."

    archive=agent-guidebook-linux-x64.tar.gz
    url=https://github.com/Jeong-Rae/LyghtKit/releases/latest/download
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
        # Packages predating the runtime marker contain Java 25 bytecode and a Python registrar.
        minimum=25
        if [ -f agent-guidebook/bin/java-min-version ]; then
            minimum=$(cat agent-guidebook/bin/java-min-version)
        else
            python3 -c 'import sys; sys.exit(sys.version_info < (3, 11))' || fail "이 릴리스의 Hook 등록에는 Python 3.11 이상이 필요합니다."
        fi
        [ "$java_major" -ge "$minimum" ] || fail "이 릴리스에는 Java $minimum 이상이 필요합니다. ($java: Java $java_major)"
        bash agent-guidebook/bin/install-local.sh
    )
    printf 'Guidebook 설치 완료. 서버를 시작하세요.\n  "%s/.local/bin/guidebook"\n' "$HOME"
    printf '다른 터미널에서 사용할 Git 저장소로 이동해 Hook을 등록하세요.\n  "%s/.local/bin/guidebook" hook\n' "$HOME"
}

main
