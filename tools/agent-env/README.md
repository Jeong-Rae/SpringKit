# Codex 글로벌 환경

새 클라우드 작업 공간에서 Bash, curl, Node.js 24와 npm을 준비하고 저장소 루트에서 실행합니다.

```bash
export PATH="$HOME/.local/bin:$PATH"
tools/agent-env/install.sh
```

PATH에 있는 RTK와 ZG를 재사용합니다. 없는 경우 Linux x86-64용 RTK 0.46.0과
`@zvec/zvec-grep@0.2.1`을 사용자 계정에 설치합니다. 다른 플랫폼에서는 RTK를 먼저 설치하세요.

`rtk init --global --codex`로 RTK를 설정하고 ZG 검색 지침을 등록합니다.
기본 위치는 `~/.codex/AGENTS.md`이며 `CODEX_HOME`으로 바꿀 수 있습니다.
기존 ZG.md는 유지합니다. 새 세션에서 지침을 적용합니다.
MCP 권한, 원격 임베딩, 저장소 인덱스는 변경하지 않습니다.

`tools/agent-env/test.sh`는 임시 홈에서 기존 지침 보존과 재실행 결과를 검사합니다.
