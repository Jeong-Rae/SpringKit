# Agent Guidebook

Codex가 Git 저장소에서 파일을 변경하면 Guidebook이 관련 지침을 찾아 전달합니다.

## 설치와 실행

Linux x86-64에서 Java 17 이상, Git, Bash 5 이상, GNU coreutils, flock, curl, tar와 Codex CLI를 준비합니다.

기본 설치, 서버 실행과 Hook 등록은 셸과 JVM으로 처리합니다. 조사 결과 채점(`score`), Codex 평가(`evaluate`), 메일 발송(`notify`)에는 Python 3.11 이상이 필요합니다.

기존 공개 릴리스 `guidebook-v0.1.0`은 Java 25와 Python 3.11 이상을 사용합니다. 웹 설치 시 내려받은 릴리스에 맞춰 요구 사항을 확인합니다.

### 1. Guidebook 설치

```sh
curl -fsSL https://tool.jeongrae.me/guidebook | sh
```

설치 스크립트는 최신 공개 릴리스의 SHA-256을 확인하고 현재 사용자의 `~/.local`에 설치합니다. 업데이트할 때는 서버를 먼저 종료한 뒤 같은 명령을 실행합니다.

### 2. 서버 시작

```sh
"$HOME/.local/bin/guidebook"
```

서버 터미널을 열어 둡니다. 같은 사용자의 여러 Git 저장소가 이 서버를 공유합니다. 서버를 종료하려면 Ctrl+C를 누릅니다.

### 3. 저장소에 Codex Hook 등록

다른 터미널에서 Guidebook을 사용할 Git 저장소로 이동한 뒤 다음 명령을 실행합니다.

```sh
"$HOME/.local/bin/guidebook" hook
codex
```

등록 명령은 저장소의 `.codex/config.toml`에 파일 변경 후 실행할 Hook을 추가합니다. Codex의 `/hooks`에서 Guidebook Hook을 신뢰합니다. 사용할 저장소마다 등록합니다. `~/.local/bin`을 PATH에 추가했다면 `guidebook`과 `guidebook hook`으로 실행할 수 있습니다.

저장소에 Git `origin`을 설정하고 [지침 파일](#지침-파일-구성)을 배치하면 변경된 파일에 맞는 지침을 받을 수 있습니다.

### 직접 설치

[GitHub Releases](https://github.com/Jeong-Rae/SpringKit/releases)에서 `agent-guidebook-linux-x64.tar.gz`와 같은 이름의 `.sha256` 파일을 받습니다.

```bash
sha256sum -c agent-guidebook-linux-x64.tar.gz.sha256
tar -xzf agent-guidebook-linux-x64.tar.gz
agent-guidebook/bin/install-local.sh
```

설치가 끝나면 [서버 시작](#2-서버-시작)부터 같은 절차를 따릅니다. SQLite 조회 도구는 압축을 푼 디렉터리의 `bin/inspect-db.sh`입니다.

## PR 전 로컬 검증과 릴리스

PR에 포함할 변경을 스테이징한 뒤 SpringKit 루트에서 실행합니다. JDK 17,
GraalVM 25의 `native-image`, C 빌드 도구와 Python 3.11 이상이 필요합니다.

```sh
bash tools/agent-guidebook/bin/verify-local.sh
```

이 명령은 브랜치에 최신 `origin/develop`이 포함됐는지 확인합니다.
스테이징한 파일을 임시 디렉터리에 복사해 포맷, 테스트, 패키지 빌드와 설치를 검증합니다.
포맷을 고쳐야 하면 원래 작업 공간에서 포맷을 적용하고 다시 스테이징합니다.
검증을 마치면 확인한 Git 트리 ID를 출력합니다.

GitHub Actions는 새 `guidebook-v*` 태그를 푸시할 때 패키지를 빌드하고 검증합니다.
패키지와 SHA-256 체크섬을 실행 산출물과 해당 태그의 초안 릴리스에 첨부합니다.
같은 실행을 다시 시도하면 초안 릴리스에서 이름이 같은 파일을 교체합니다.

## 개발용 빌드

필요한 도구는 JDK 17, Bash, Gradle Wrapper, Codex CLI입니다. SpringKit 루트에서 JVM 앱의 배포본을 준비합니다.

```sh
cd agent-guidebook
./gradlew installDist
cd ..
```

Gradle 산출물은 `tools/agent-guidebook/build` 아래에 생성됩니다. 실행 앱은 `tools/agent-guidebook/build/install/agent-guidebook/bin/agent-guidebook`이고, 프로젝트 Hook 진입점은 `tools/agent-guidebook/bin/post-tool-use.sh`입니다.

## 지침 제공 방식

`apply_patch`와 Bash 도구 실행 후 Hook이 파일 변경을 확인합니다.

프로젝트별 지침은 `.agent`(해당 디렉터리가 없으면 `.agents/guides`) 아래 지침별 디렉터리에 `guideline.yaml`과 `content.md`를 함께 둡니다. Hook은 프로젝트 Git `origin`과 지침 범위가 일치할 때 관련 지침을 제공합니다.

같은 세션에서 `apply_patch`와 `Bash`는 검증 이력을 공유합니다. 절대 경로와 내용의 SHA-256이 이전에 검증한 파일과 같으면 지침 검색을 건너뜁니다. 검색에 실패한 파일은 다음 호출에서 다시 검증합니다.

같은 Session에는 각 지침을 한 번만 제공합니다. 제공 이력은 `~/.adaptive-guidebook/adaptive-guidebook.db`에 기록합니다.

## 언어별 지침

`.agents/guides/kt`와 `.agents/guides/java`에 언어별 지침을 둡니다. 디렉터리 이름은 탐색 경로이며 실제 적용 언어는 YAML의 `scope.languages`로 결정합니다. Kotlin 지침은 기존 ID를 유지하고 Java 지침에는 `-java`를 붙입니다.

검색과 조사에서 읽을 파일은 프로젝트 루트의 `.guidebook.toml`에 지정합니다. 설정 파일이 없으면 Java와 Kotlin 파일만 읽습니다. 다음 예시는 기본 목록에 Python을 추가합니다.

```toml
allowed_extensions = ["java", "kt", "kts", "py"]
```

목록은 기본값을 대체하며 다음 요청부터 적용됩니다. 확장자는 점 없이 적습니다. 대소문자를 구분하지 않으며 빈 배열은 모든 파일을 제외합니다. 확장자가 없거나 목록에 없는 파일은 공통 지침도 검색하지 않습니다. 기존에 다른 확장자를 검색했다면 해당 확장자를 목록에 추가하세요.

허용한 파일은 UTF-8로 읽습니다. `.kt`와 `.kts`는 `kotlin`, 나머지는 소문자 확장자를 언어 이름으로 사용합니다. 잘못된 설정이나 UTF-8 디코딩 오류는 소스 읽기 오류로 보고합니다.

Java 정규식은 변경된 파일 전체에서 관련 지침을 선택하는 조건입니다. 관련 지침의 검색 누락(False Negative)을 최소화하기 위해 Java 구문과 관련 토큰을 넓게 감지합니다. 주석, 문자열, 올바른 구현 또는 관련성이 낮은 코드가 일치하는 경우(False Positive)도 허용합니다. Agent는 제공된 본문을 참고해 적용 여부를 판단합니다. 정규식 일치는 설계 규칙 위반을 확정하지 않습니다. 모든 Do Not 예제와 관련 Java 구문을 검색 대상으로 검증합니다.

## JPA와 Spring Java 지침

JPA, 트랜잭션, Spring 지침 13개는 `scope.repositories: ["*"]`로 모든 저장소의 Java 파일 변경에 적용합니다. 지침을 사용하려면 대상 저장소에서 Guidebook이 탐색하는 디렉터리에 지침을 배치하고 Codex Hook을 연결합니다. 기존 통합 JPA 및 Spring Boot 지침 디렉터리 두 개는 제거합니다. 지침 ID가 변경되므로 기존 세션에서도 관련 파일을 다시 검색하면 새 지침이 제공될 수 있습니다.

Javadoc 반환 및 예외 조건 지침은 기존과 같이 `Jeong-Rae/MasterServer`에만 적용합니다. 기존 인라인 YAML 지침이 있다면 Guidebook이 탐색하는 디렉터리 밖으로 옮깁니다.

## 지침 파일 구성

```text
.agents/guides/java/{guideline}/
  guideline.yaml
  content.md
```

`guideline.yaml`에는 지침 ID, 적용 범위, 이벤트, 매칭 조건과 본문 참조를 둡니다.

```yaml
id: example-java
scope:
  repositories: ["*"]
  languages: [java]
when: [file_changed]
match:
  any:
    - regex:
        pattern: '\binterface\b'
content: content.md
```

`content.md`에는 에이전트에 제공할 Markdown 본문을 작성합니다. `content`는 같은 디렉터리의 `content.md`를 가리켜야 합니다. 본문 파일이 없거나 비어 있거나 UTF-8로 읽을 수 없으면 지침 로딩 오류가 발생합니다. 절대 경로, 상위 디렉터리 참조, 심볼릭 링크 및 인라인 본문은 허용하지 않습니다.

## Shell 도구 변경 파일 검색

`Bash` 도구 실행 이후 JGit으로 Worktree와 Index의 변경 파일을 조회합니다. `sed`, Python, 리다이렉션 등 명령의 종류와 종료 코드에 관계없이 현재 추가, 수정 또는 충돌 상태인 일반 파일을 기존 지침 검색에 전달합니다. 삭제된 파일은 제외합니다.

이전에 변경한 파일도 검색 대상이 될 수 있습니다. 같은 Session에 이미 제공한 지침은 다시 제공하지 않습니다. Git에 무시된 파일, 명령 내부에서 커밋하거나 원래 내용으로 되돌린 파일은 Git 상태에 남지 않으면 검색하지 않습니다. Codex는 프로젝트 루트에서 실행합니다.

## 호출별 시간 측정

Bash 5 이상에서 기록할 일반 파일의 절대 경로를 지정합니다. Hook을 실행할 프로젝트 루트에서 설치 경로를 맞춰 실행합니다. 실제 세션 이력과 분리하려면 새 임시 디렉터리를 Java의 사용자 디렉터리로 지정합니다.

```bash
app=/workspaces/SpringKit/tools/agent-guidebook/build/install/agent-guidebook
run_dir=$(mktemp -d)
export GUIDEBOOK_TRACE="$run_dir/timing.tsv"
export AGENT_GUIDEBOOK_APP_EXECUTABLE="$app/bin/agent-guidebook"
export JAVA_OPTS="-Duser.home=$run_dir"
printf '{"hook_event_name":"PostToolUse","tool_name":"Bash","session_id":"sample","cwd":"%s"}' "$PWD" |
  "$app/hooks/post-tool-use.sh"
cat "$GUIDEBOOK_TRACE"
```

탭으로 구분한 열은 호출 ID, 작업, 상태, 경과 시간(ns) 순입니다. `process`는 Bash가 앱을 시작해 종료 코드를 받기까지의 벽시계 시간입니다. 내부 작업은 단조 시계로 측정합니다. `factory`와 `application`을 뺀 나머지에는 JVM 시작과 종료, 계측 비용도 포함됩니다. `input`은 `git` 또는 `paths`를 포함하며 `provide`는 DB와 검색을 포함합니다. 중첩 시간을 합산하면 중복됩니다.

`start` 다음에 `ok` 또는 `error`가 기록됩니다. `process`의 종료 상태는 앱 종료 코드입니다. 강제 종료 시 완료 기록이 없는 가장 안쪽 작업부터 확인합니다. 처리 대상이 없으면 `provide`가 없습니다. 기록 실패는 무시합니다. `unset GUIDEBOOK_TRACE`로 끕니다.

`boot`는 Bash에서 앱을 호출하기 직전부터 JVM이 main에 진입할 때까지입니다. 벽시계 해상도는 1ms입니다. `stdin`, `parse`, `gitOpen`, `gitStatus`는 입력과 Git 처리에 속합니다. `sources`는 소스 검증과 읽기, `review`는 파일별 검증 이력 처리이며 `hash`를 포함합니다.

`guides`에는 경로 탐색(discover), YAML 읽기와 해석(yamlRead, yamlParse), 본문 조회(document), 정규식 컴파일(compile)이 포함됩니다. `match`에서 정규식을 평가한 시간은 `regex`입니다. `connect`는 JDBC 연결, `schema`는 테이블 확인, `history`와 `record`는 제공 이력 조회와 저장입니다. `response`는 응답 생성(render)과 쓰기(write)를 포함합니다. 각 호출에서 반복한 구간은 같은 이름의 완료 시간을 더해 비교합니다.

## 여러 Git 저장소에서 로컬 서버 공유

Linux 사용자 한 명이 서버 한 개를 실행하고 여러 터미널에서 같은 Hook을 호출할 수 있습니다. JDK 17, Bash 5, GNU coreutils, util-linux의 flock, GraalVM 25의 native-image와 C 빌드 도구가 필요합니다. SpringKit 루트에서 빌드하고 설치합니다.

```bash
cd agent-guidebook
./gradlew --no-daemon nativeClient
cd ..
tools/agent-guidebook/bin/install-local.sh
"$HOME/.local/bin/guidebook"
```

실행 파일과 라이브러리는 `~/.local/share/agent-guidebook`에 설치됩니다. 서버는 포그라운드에서 실행합니다. 다른 터미널에서도 같은 사용자의 `~/.local/bin/guidebook post-tool-use`이 전용 소켓을 찾습니다. 종료할 때는 서버 터미널에서 Ctrl+C를 누릅니다. 업데이트할 때는 먼저 서버를 종료하고 빌드와 설치를 다시 실행합니다.

사용할 각 저장소에서 `guidebook hook`을 실행합니다. 현재 Git 루트의 `.codex/config.toml`에 Bash와 apply_patch용 PostToolUse 명령을 등록합니다. 이 저장소의 기존 명령은 교체하고 같은 명령은 한 번만 등록합니다. `~/.local/bin`이 PATH에 없으면 `"$HOME/.local/bin/guidebook" hook`을 사용합니다.

Codex에서 Hook을 신뢰한 뒤 각 저장소에서 사용합니다. 서버는 입력의 `cwd`에서 가장 가까운 Git 루트에서 `.agent`를 먼저 찾고 이 디렉터리가 없으면 `.agents/guides`를 읽습니다. 사용자 홈의 지침은 검색하지 않습니다. 상대 경로는 요청한 디렉터리 기준입니다. 각 저장소에 지침과 Git origin이 필요합니다. 같은 세션과 지침 ID는 저장소를 옮겨도 한 번만 제공합니다.

`~/.cache/agent-guidebook`은 현재 사용자만 접근할 수 있는 권한 700 디렉터리입니다. 중복 기동은 거부합니다. 강제 종료 뒤 다시 시작하면 잠금을 얻은 프로세스가 남은 소켓을 정리합니다. 서버가 없으면 Hook은 오류로 종료합니다.

## 임시 소켓으로 직접 실행

전용 소켓 경로를 직접 정하려면 SpringKit 루트에서 아래 명령을 사용합니다.

```bash
cd agent-guidebook
./gradlew --no-daemon nativeClient
cd ..
build="$PWD/tools/agent-guidebook/build"
export AGENT_GUIDEBOOK_APP_EXECUTABLE="$build/install/agent-guidebook/bin/agent-guidebook"
export GUIDEBOOK_CLIENT="$build/guidebook-client"
socket_dir=$(mktemp -d)
export GUIDEBOOK_SOCKET="$socket_dir/guide.sock"
"$AGENT_GUIDEBOOK_APP_EXECUTABLE" --serve "$GUIDEBOOK_SOCKET" &
server_pid=$!
```

소켓이 생성되면 같은 셸에서 Codex를 실행합니다. MasterServer에서는 설치본의 `hooks/post-tool-use.sh`를 PostToolUse 명령으로 지정하고 환경 변수를 전달합니다. 내부 계측이 필요하면 서버를 시작하기 전에 `GUIDEBOOK_TRACE`를 내보냅니다. 서버와 클라이언트가 같은 경로에 호출 ID를 기록합니다.

서버는 현재 사용자가 소유한 권한 700 디렉터리의 Unix 소켓에서 요청을 순서대로 처리합니다. 요청마다 입력의 cwd에서 지침을 다시 읽습니다. 소켓 연결이 실패하면 오류를 반환합니다. 클라이언트는 8초 뒤 종료 신호를 보내고 1초 더 지나면 강제 종료합니다. DB 기록 후 응답 전달이 실패하면 이력만 남을 수 있어 자동 재시도는 하지 않습니다. 연결 종료만으로 진행 중인 DB 작업이 취소되지는 않습니다.

세션을 마치면 서버를 종료합니다. 강제 종료로 소켓이 남으면 다음 시작 시 새 임시 디렉터리를 사용합니다.

```bash
kill "$server_pid"
wait "$server_pid" || true
unset GUIDEBOOK_SOCKET GUIDEBOOK_CLIENT
rmdir "$socket_dir"
```

서버 모드에서 `write`는 메모리 버퍼 쓰기, `transfer`는 소켓 응답 전송입니다. 서버 기동은 요청 전에 한 번 실행하므로 요청마다 `boot`를 기록하지 않습니다.

## SQLite 제공 이력 조회

Bash와 `-readonly`를 지원하는 sqlite3가 필요합니다. Guidebook 실행 후 SpringKit 루트에서 조회합니다. Java의 기본 사용자 디렉터리를 쓰면 DB는 `~/.adaptive-guidebook/adaptive-guidebook.db`에 있습니다. `-Duser.home`을 지정했다면 해당 디렉터리 아래의 DB를 선택합니다.

```bash
db="$HOME/.adaptive-guidebook/adaptive-guidebook.db"
tools/agent-guidebook/bin/inspect-db.sh recent "$db"
tools/agent-guidebook/bin/inspect-db.sh sessions "$db"
tools/agent-guidebook/bin/inspect-db.sh guidelines "$db"
tools/agent-guidebook/bin/inspect-db.sh schema "$db"
```

인자를 생략하면 기본 DB의 최근 30건을 표시합니다. sessions와 guidelines는 각각 세션별, 지침별 제공 횟수를 표시합니다. 파일이 없으면 오류로 종료합니다. provision의 기본 키는 session_id와 guideline_id이며 provided_at은 UTC 기준 제공 시각 문자열입니다. reviewed_source는 파일 내용 검증 이력입니다.

같은 스키마와 최근 30건을 직접 조회할 수 있습니다.

```bash
sqlite3 -init /dev/null -readonly "$db" '.schema provision'
sqlite3 -init /dev/null -readonly -header -column "$db" \
  'SELECT session_id, guideline_id, provided_at FROM provision
   ORDER BY julianday(provided_at) DESC, session_id, guideline_id LIMIT 30;'
```

## 지침의 맥락과 정규식 평가

조사할 작업 사본에서 `guidebook investigate`를 실행하면 `~/.adaptive-guidebook/research/run-*`에 조사 자료가 생깁니다. 출력된 경로를 사용합니다. 조사 명령은 세션의 제공 이력을 변경하지 않습니다.

```bash
run=$(guidebook investigate)
cat "$run/snapshot.json"
# labels.json의 각 relevant와 reason을 검토해 입력합니다.
guidebook score "$run"
```

snapshot.json에는 허용 목록에 포함된 변경 파일의 HEAD와 현재 전문, 지침별 본문과 정규식, 저장소·언어·이벤트 조건, 각 일치 문자열과 위치가 들어갑니다. 위치는 0부터 세는 UTF-16 단위이며 end는 포함하지 않습니다. 신규 파일의 before는 null입니다. 파일마다 모든 지침을 조사하므로 첫 일치 이후의 후보와 미일치도 확인할 수 있습니다. Git이 무시하지 않은 미추적 파일도 포함됩니다. 삭제된 파일과 심볼릭 링크는 제외합니다. 매번 별도 디렉터리에 저장합니다.

labels.json에서 파일 버전과 지침 한 쌍마다 지침의 설명과 적용 조건이 코드 맥락에 맞으면 true, 무관하면 false, 보류하면 null을 입력합니다. reason에 판단 근거를 남깁니다. 예를 들어 분기문 지침의 if가 기획 문장의 if에만 일치했다면 false입니다. 규칙을 잘 지킨 코드여도 지침이 관련되면 true입니다.

score의 total과 guides는 적용 범위와 정규식을 모두 반영합니다. regex_only는 범위 필터 전 정규식만의 결과입니다. cases에서 누락(FN)을 먼저 검토합니다. 보류(pending)는 지표 계산에서 제외합니다. 분모가 0이면 지표는 null입니다. 규칙 개선은 재현율을 먼저 비교하고 누락이 늘지 않는 후보 중 오탐(FP)이 적은 후보를 선택합니다. 동일한 입력의 반복 성능 시험은 정확도 표본으로 중복 집계하지 않습니다.

## 저장소별 로컬 HTTP 서버

설치한 CLI에서 HTTP를 사용할 때만 별도 프로세스를 실행합니다. `guidebook`의 기본 동작은 기존 Unix 소켓 서버입니다. HTTP 서버는 신뢰하는 일반 Git 저장소 한 곳을 시작 시 고정합니다. Git worktree처럼 루트의 `.git`이 파일인 경우에는 시작하지 않습니다.

```bash
export GUIDEBOOK_HTTP_TOKEN="$(openssl rand -hex 32)"
guidebook http 8787 &
server=$!
# 서버가 준비된 뒤 같은 터미널에서 실행합니다.
curl --fail-with-body http://127.0.0.1:8787/guidelines/search \
  -H "Authorization: Bearer $GUIDEBOOK_HTTP_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"files":["agent-guidebook/build.gradle.kts"]}'
kill "$server"
unset GUIDEBOOK_HTTP_TOKEN
```

- 서버는 127.0.0.1에서만 수신합니다. 기본 포트는 8787입니다. 공백 없는 32자 이상의 임의 토큰을 사용하고 외부로 포트를 전달하지 마세요.
- 두 경로는 POST 요청과 길이를 명시한 1~65,536바이트 JSON 본문을 받습니다. 응답은 `id`와 `content`를 가진 객체의 배열입니다.
- `/guidelines/search`는 제공 이력을 변경하지 않습니다. `/guidelines/provide`에는 같은 본문에 `sessionId`를 추가해 실제 Codex 세션 ID를 전달합니다. CLI와 동일한 SQLite 이력을 공유하며 커밋 후 응답합니다.
- `files`에는 저장소 기준 상대 경로만 지정합니다. 절대 경로, 상위 디렉터리 이동, Git 메타데이터, 심볼릭 링크 경로는 거부합니다. 지침 트리에도 링크를 두지 마세요. 파일 검사와 읽기 사이에 경로를 바꿀 수 있는 신뢰하지 않는 사용자가 쓰는 디렉터리에서 실행하지 마세요.
- 잘못된 요청은 400, 인증 오류는 401, 크기 제한 위반은 413, JSON 외 형식은 415, 내부 처리 실패는 500을 반환합니다.

## 기능 변경 시 확인할 설계 원칙

SpringKit에서 Kotlin 파일을 변경하면 각 지침의 정규식이 해당하는 코드에 다음 문서를 연결합니다.

| 변경 대상 | 가이드라인 |
| --- | --- |
| 검색과 제공의 요청, 실행, 전송 경계 | [기능별 진입점과 유스케이스](../.agents/guides/kt/가이드북_기능별_진입점과_유스케이스/content.md) |
| 지침 적용 조건과 세션 이력 | [도메인 행위와 함수 합성](../.agents/guides/kt/가이드북_도메인_행위와_함수_합성/content.md) |
| 제공 기록과 실패 처리 | [선언적 트랜잭션](../.agents/guides/kt/가이드북_선언적_트랜잭션/content.md) |
| 실행 환경별 동작 비교 | [행위 중심 인수 테스트](../.agents/guides/kt/가이드북_행위_중심_인수_테스트/content.md) |

## 편집 후 정규식 일치 증거 수집

기본 설정에서는 수집하지 않습니다. 개인이 관리하는 신뢰할 수 있는 저장소에서만 사용합니다. 각 파일과 지침의 **전문**을 검토하고 보존을 허용한 경우에만 다음 절차를 적용합니다. 예시는 설치한 CLI를 저장소 루트에서 실행합니다.

```bash
umask 077
state="$HOME/.adaptive-guidebook"
mkdir -p "$state"
chmod 700 "$state"
guidebook snapshot-plan src/Example.java > "$state/proposal.json"
```

제안 파일에는 저장소 루트와 파일명, 지침 ID, 지침 버전, 사례 해시가 들어 있습니다. 원치 않는 사례를 `cases`에서 제거하고 `transmit`은 비워 둡니다. 기존 승인 목록을 교체할 때는 이전 항목의 유지 여부도 확인합니다. 승인하면 다음 명령으로 적용합니다.

```bash
install -m 600 "$state/proposal.json" "$state/snapshot-approval.json"
```

- Hook과 서버는 JVM 사용자 홈의 같은 상태 디렉터리를 사용합니다. 심볼릭 링크, 소유자가 다르거나 권한이 다른 승인 파일은 적용하지 않습니다. 파일을 제거하면 신규 수집이 중단됩니다. 저장된 이력은 유지됩니다.
- 승인한 소스, 경로, 저장소 식별자, 정규식, 지침 조건과 본문이 매칭 당시와 같아야 합니다. 편집할 예정인 내용은 동일 경로에 검토한 버전을 준비하고 먼저 승인합니다. 이미 검증한 파일은 같은 세션에서 다시 검색하지 않습니다. 내용 변경 후에는 다시 승인해야 합니다.
- 일부 자격 증명 형식은 자동 제외합니다. 모든 비밀을 탐지할 수 없으므로 승인 전 소스와 지침 양쪽을 직접 확인하세요. 저장 파일은 암호화되지 않습니다.
- `guide_snapshot`은 실제 검색을 종료시킨 첫 일치 파일의 전문, 지침, 트리거와 UTF-16 기준 시작 및 끝 위치(끝 제외)를 담습니다. 같은 ID에서 더 뒤에 있는 후보는 평가하지 않습니다.
- `guide_observation`은 세션 해시, 관측 시각, 일치 여부와 신규 제공 결정 여부를 누적합니다. 캐시 재사용은 최초 관측이 있는 승인 사례에만 두 값 모두 거짓으로 남습니다. 제공은 트랜잭션에서 반환 대상으로 확정했다는 뜻입니다. 클라이언트 수신 여부나 규칙 위반 여부는 나타내지 않습니다.
- 평가는 커밋 이후 별도 프로세스에서 수행합니다. 일치가 없는 코드의 누락 여부는 이 자료만으로 판단할 수 없습니다.

## 승인된 증거를 별도 Codex 프로세스로 평가하기

`guidebook snapshot-plan`의 `cases`는 로컬 수집 범위입니다. 코드와 지침을 Codex에 전송할 권한이 있을 때만 같은 승인 파일의 `transmit` 배열에 해당 사례의 `id`를 추가합니다. 이 값은 64자리 SHA-256입니다. 세션 ID와 절대 경로는 보내지 않습니다. 원본 파일 전체와 지침 본문, 상대 경로, 저장소 이름, 정규식 및 최초 일치 위치는 전송합니다.

로그인한 Codex CLI와 Python 3.11 이상이 필요합니다. Linux에서 Hook과 독립적으로 다음 명령을 실행합니다.

```bash
guidebook evaluate --model "$MODEL_VERSION" --limit 10
guidebook evaluate --model "$MODEL_VERSION" --only "$SNAPSHOT_ID" --run-key review-2
```

- 첫 명령은 DB에 저장된 승인 사례 중 아직 완료되지 않은 작업을 최대 10개 실행합니다. 두 번째 명령은 한 건을 새 판정으로 추가합니다. 모델 식별자는 사용 가능한 고정 버전을 지정하세요. 별칭을 지정하면 별칭 문자열만 보존됩니다.
- 매 작업 직전에 전송 승인과 본문 해시를 확인합니다. 프로세스 잠금은 종료 시 해제됩니다. 같은 모델, 정책, 실행 키로 다시 실행하면 미완료 건만 재시도합니다. 외부 호출이 끝나고 DB에 기록하기 전에 강제 종료되면 해당 건은 다시 호출될 수 있습니다.
- Agent는 임시 디렉터리에서 읽기 전용으로 실행하고 셸, 앱, Hook, 하위 Agent, 웹 검색을 끕니다. 평가 중에는 SQLite 쓰기 트랜잭션을 유지하지 않습니다.
- `guide_evaluation`은 정책 원문, 출력 스키마, 해시, 모델, 실행 키, 시도 횟수와 판정을 저장합니다. TP는 지침과 문맥이 관련된 경우이고 FP는 문맥이 다른 경우입니다. 근거가 부족하면 UNKNOWN을 사용합니다. 위반 여부, 코드 구조, 근거, 개선 후보는 별도 필드입니다. 판정은 제안이며 자동으로 정규식을 수정하지 않습니다.
- 판정과 발송 대기 행은 함께 저장됩니다. 이 명령은 메일을 보내지 않습니다.

저장소 루트에서 `PYTHONPATH=tools/agent-guidebook/bin python3 -B -m unittest discover -s tools/agent-guidebook/tests`로 외부 호출 없이 Worker를 시험합니다.

## 평가 요약을 메일로 보내기

운영 발송은 기본적으로 꺼져 있습니다. `guidebook notify`는 현재 사용자의 중앙 DB에서 발송 대기 중인 모든 저장소의 판정을 한 번에 최대 100건씩 집계합니다. 재평가도 별도 판정으로 셉니다. 관련성 및 위반 여부별 건수만 보내며 파일명, 코드, 정규식과 Agent의 설명은 제외합니다.

운영자가 발송을 활성화할 때는 모든 대상 저장소의 통계를 받을 수 있는 수신자 한 명을 지정하세요. 발송 프로세스에만 다음 환경 변수를 주입합니다.

| 변수 | 값 |
| --- | --- |
| GUIDEBOOK_SMTP_HOST | TLS를 사용하는 SMTP 서버 주소(포트 465) |
| GUIDEBOOK_SMTP_FROM | 로그인 계정으로 사용할 발신 이메일 주소 |
| GUIDEBOOK_SMTP_PASSWORD | 비밀 저장소에서 읽은 앱 비밀번호 |
| GUIDEBOOK_SMTP_TO | 승인된 수신 이메일 주소 |

평가와 발송을 자동화하려면 운영 스케줄러에 `guidebook evaluate --model "$MODEL_VERSION"`과 `guidebook notify`를 독립 작업으로 등록합니다. 설치 시 예약 작업을 만들지 않습니다.

발송 실패 시 같은 명령으로 기존 묶음부터 재시도합니다. 판정은 바뀌지 않습니다. SMTP 서버가 메일을 받고 DB에 완료를 기록하기 전에 프로세스가 중단되면 같은 Message-ID로 중복 전달될 수 있습니다.
