# Agent Guidebook

## 준비

필요한 도구는 Java 25, Bash, Gradle Wrapper, Codex CLI입니다. SpringKit 루트에서 JVM 앱의 배포본을 준비합니다.

```sh
cd agent-guidebook
./gradlew installDist
cd ..
```

Gradle 산출물은 `tools/agent-guidebook/build` 아래에 생성됩니다. 실행 앱은 `tools/agent-guidebook/build/install/agent-guidebook/bin/agent-guidebook`이고, 프로젝트 Hook 진입점은 `tools/agent-guidebook/bin/post-tool-use.sh`입니다.

## 사용

Codex는 SpringKit 프로젝트 루트에서 실행합니다.

```sh
codex
```

프로젝트 `.codex/config.toml`은 `apply_patch`와 `Bash` 도구 실행 이후 Agent Guidebook Hook을 호출합니다. 최초 실행 때 `/hooks`에서 이 Hook 정의를 신뢰해야 합니다. 프로젝트 설정 등록은 Hook 신뢰를 대신하지 않습니다. 자세한 내용은 [Codex Hooks 문서](https://learn.chatgpt.com/docs/hooks)를 참고합니다.

프로젝트별 지침은 `.agents/guides` 아래 `guideline.yaml` 파일로 준비합니다. Hook은 프로젝트 Git `origin`과 지침 범위가 일치할 때 관련 지침을 제공합니다.

같은 Session에는 각 지침을 한 번만 제공합니다. 제공 이력은 `~/.adaptive-guidebook/adaptive-guidebook.db`에 기록합니다.

## Shell 도구 변경 파일 검색

`Bash` 도구 실행 이후 JGit으로 Worktree와 Index의 변경 파일을 조회합니다. `sed`, Python, 리다이렉션 등 명령의 종류와 종료 코드에 관계없이 현재 추가, 수정 또는 충돌 상태인 일반 파일을 기존 지침 검색에 전달합니다. 삭제된 파일은 제외합니다.

이전에 변경한 파일도 검색 대상이 될 수 있습니다. 같은 Session에 이미 제공한 지침은 다시 제공하지 않습니다. Git에 무시된 파일, 명령 내부에서 커밋하거나 원래 내용으로 되돌린 파일은 Git 상태에 남지 않으면 검색하지 않습니다. Codex는 프로젝트 루트에서 실행합니다.
