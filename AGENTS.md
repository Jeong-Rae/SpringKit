# Workflow

개발 작업에는 [$workflow](.agents/skills/workflow/SKILL.md)를 적용합니다.
사용자와 Agent는 같은 `workflow` CLI로 작업 공간, PR, 리뷰 대화와 병합을 관리합니다.

- 사용자가 지정한 Goal ID와 Change ID를 유지합니다. Change 하나를 PR 하나로 검토합니다.
- 독립적인 Change는 별도 Worktree에서 진행합니다. 선행 코드가 필요할 때만 선형 Stack을 구성합니다.
- 각 Change를 독립적으로 검증할 수 있는 단계로 나누고, 단계별 완료 조건을 검증한 뒤 커밋합니다.
- 선택한 방법이 실패하면 승인된 범위에서 다른 방법을 시도합니다.
  일부 작업이 막히면 독립적으로 진행할 수 있는 작업을 마치고 남은 작업과 원인을 보고합니다.
- `./lyghtkit publish open`으로 초안 PR을 게시하고 Diff, 상태, CI, 승인 및 리뷰 의견을 보고합니다.
  사용자가 요청한 의견만 같은 Space에서 반영하고 검증한 뒤 `./lyghtkit publish update`로 게시합니다.
- Agent는 사용자가 해당 행위를 개별적으로 승인한 경우에만 `change ready`, `change keep`,
  `change drop`, `change finish`를 실행합니다. 유지와 병합은 별도 결정입니다.
- Agent가 GitHub PR 및 Issue에 작성하는 댓글과 답글은 `[Agent]`로 시작합니다.
- LyghtKit은 `.workflow.toml`에서 병합 대상을 `develop`으로 지정합니다.
  원격 PR의 Squash Commit을 기준으로 로컬 브랜치를 fast-forward하고 검증 후 정리합니다.

[명령](.agents/skills/workflow/references/cli.md)과
[커밋 및 PR 형식](.agents/skills/workflow/references/commit-pr.md)을 따릅니다.

# 빌드 명령

- [Must] 빌드와 배포에는 프로젝트에서 정한 CLI(Command line interface)와 명령만 사용해야 합니다.
- [Must] JVM 빌드에는 Gradle만 사용해야 합니다.
- [Must] `build`는 `clean` 없이 증분 방식으로 실행해야 합니다.
- [Must] `spotlessApply`, `test`, `build` 순으로 실행해야 합니다. `check`는 별도로 실행하지 않습니다.

```sh
./gradlew spotlessApply # 전체 도구 소스에 기계적 포맷을 적용합니다.
./gradlew test --tests "com.example.mypackage.*" # Change 범위의 패키지 테스트를 실행합니다.
./gradlew build # clean 없이 증분 빌드를 실행합니다.
```

각 JVM 도구의 디렉터리에서 실행합니다. 기본 Spotless 대상은 해당 도구의 전체 소스입니다.
게시 스크립트는 origin/develop과 HEAD의 공통 조상을 `SPOTLESS_RATCHET_FROM`으로 지정합니다.
`-PspotlessRatchetFrom`으로 기준을 직접 지정할 수도 있습니다. CI에서는 기준을 지정하지 않습니다.

# Declarative REST Docs 작성 규칙

- [Must] `sample`에는 `null`을 사용하지 않아야 합니다. `null` 전달이 API 의미에 필요하면 `sample`로 표현하지 않고 해당 의미를 나타내는 다른 API 메서드 또는 엔드포인트로 설계해야 합니다.
- [Must] 필드 또는 키가 생략될 수 있는 계약은 `optional = true`로 표현해야 합니다.
- [Must] `optional = true`인 요소도 `sample`에는 정상 처리되는 대표 값을 명시해야 합니다. `optional`은 값의 부재 가능성만 나타내며 `null` sample을 허용하는 의미로 사용하지 않습니다.

# 주요 디렉터리

- `./lyghtkit list`로 도구 목록을 확인합니다. [사용법](README.md)을 참고하세요.
- `tools/spring-initialize`의 Bash 생성기가 `shared/gradle`과 템플릿을 조합합니다.
- `libraries/rest-docs`는 독립 Gradle 프로젝트입니다. Spring 의존성은 `spring` 모듈에만 둡니다.
- `tools/agent-guidebook`에 Guidebook 코드와 설치 스크립트가 있습니다.
- `tools/workflow`에 Java 25 CLI와 [설치 안내](tools/workflow/README.md)가 있습니다.

# 전문 스킬

- `$writing-guide`를 사용해야 합니다. 텍스트 기반 콘텐츠와 대화 응답을 작성, 수정, 검토할 때 스킬이 정한 글쓰기 기준을 적용해야 합니다.
