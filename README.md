# SpringKit

Jeong-Rae(lyght-dev)가 클라우드 작업 공간에서 쓰는 개발 도구와 에이전트 설정을 한 저장소에서 관리합니다.
저장소를 받은 뒤 `./springkit list`로 현재 사용할 수 있는 도구를 확인합니다.

| 작업 | 명령 |
| --- | --- |
| [Spring 프로젝트 생성](tools/spring-initialize/README.md) | `./springkit initialize single hello-app io.example` |
| [REST Docs](libraries/rest-docs/README.md) 검증 | `(cd libraries/rest-docs && ./gradlew spotlessApply && ./gradlew test && ./gradlew build)` |
| Codex에 RTK와 ZG 등록 | `./springkit install agent-env` (agent-env가 있는 경우) |
| [Guidebook](tools/agent-guidebook/README.md) 개발용 앱 준비 | `(cd tools/agent-guidebook && ./gradlew installDist)` |
| [Workflow](tools/workflow/README.md) CLI 준비 | `(cd tools/workflow && ./gradlew installDist)` |
| 전체 도구 테스트와 JVM 포맷 적용 및 빌드 | `./springkit verify` |

Bash, Git, JDK 25, 24, 17, Python 3을 사용합니다. PR은 GitHub CLI 인증이 필요합니다.
로컬 빌드한 Workflow를 사용하려면 저장소 루트에서 다음 명령을 실행합니다.

```bash
export PATH="$PWD/tools/workflow/build/install/workflow/bin:$HOME/.local/bin:$PATH"
```

## 변경 게시

작업 브랜치에서 변경을 먼저 커밋합니다. 아래 명령 중 하나를 실행합니다.

```bash
./springkit publish
./springkit publish open --title '변경 제목' --body-file /tmp/pr.md
./springkit publish update
```

첫 명령은 현재 브랜치를 origin에 푸시합니다. 나머지는 Workflow로 초안 PR을 만들거나 갱신합니다.
직접 `git push`를 실행하면 로컬 검증을 건너뜁니다.

게시할 때 origin/develop과 HEAD의 공통 조상을 구합니다. 그 뒤 바뀐 도구의 `test.sh`를 실행합니다. 변경된 JVM 도구에는
`spotlessApply`와 테스트를 실행합니다. 테스트가 통과하고 포맷 변경이 있으면
`[Lint] 코드 포멧팅 적용` 커밋을 추가합니다. 실패하면 푸시를 중단합니다.
포맷 변경은 인덱스에 남으므로 확인하고 커밋한 뒤 다시 실행합니다.

## 도구 추가

`tools/<이름>/`에 소스, 테스트, 실행 파일과 사용법을 함께 둡니다.
`springkit`은 하위 디렉터리를 자동으로 찾습니다. 셸 테스트는 실행 가능한 `test.sh`에 둡니다. 설치 기능은 실행 가능한
`install.sh`로 제공하고 JVM 도구는 자체 Gradle Wrapper로 검증합니다.
독립 라이브러리는 `libraries/`에 둡니다. `shared/gradle/`에는 두 Spring 템플릿에 공통으로 들어가는 Wrapper와 설정을 둡니다.
각 Gradle 프로젝트는 자체 Wrapper와 설정을 사용합니다.

Guidebook과 Workflow는 각 도구 코드가 바뀐 PR과 develop 푸시에서 테스트와 전체 소스의
`spotlessCheck`를 실행합니다. 루트 `install.sh`는 Guidebook 설치 코드입니다.
`guidebook-v*`와 `workflow-v*` 태그를 푸시하면 해당 도구를 검증하고 패키지를 초안 릴리스에 첨부합니다.
