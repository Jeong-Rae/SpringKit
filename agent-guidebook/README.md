# Agent Guidebook

## 목적 및 설명

Agent Guidebook은 Codex가 코드를 변경할 때 작업에 필요한 개발 지침을 자동으로 제공합니다. 프로젝트의 개발 규칙, 설계 원칙, 코딩 관례 등을 지침으로 작성해 사용할 수 있습니다.

변경된 파일의 저장소, 언어, 코드 내용에 따라 관련 지침을 선택합니다. 같은 세션에서는 각 지침을 한 번만 제공하므로 에이전트가 작업과 무관한 지침을 읽거나 같은 지침을 반복해서 읽는 일을 줄일 수 있습니다.

## 사용법

### 설치법

[GitHub Releases](https://github.com/Jeong-Rae/SpringKit/releases)에서 `agent-guidebook-linux-x64.tar.gz`를 내려받아 설치합니다.

```bash
tar -xzf agent-guidebook-linux-x64.tar.gz
agent-guidebook/bin/install-local.sh
```

### 실행법

터미널에서 Guidebook을 실행합니다.

```bash
~/.local/bin/guidebook
```

다른 터미널에서 사용할 Git 저장소의 루트로 이동해 Codex Hook을 등록하고 Codex를 실행합니다.

```bash
~/.local/bin/guidebook hook
codex
```

최초 실행 시 Codex의 `/hooks`에서 Guidebook Hook을 신뢰합니다. 프로젝트에 지침을 작성하면 Codex가 파일을 변경할 때 관련 지침을 제공받습니다.

여러 프로젝트에서 사용하려면 각 저장소에서 Hook을 등록합니다. Guidebook 서버는 하나만 실행하면 됩니다. 서버를 종료하려면 Ctrl+C를 누릅니다.

### 의존성

| 용도 | 요구 사항 |
| --- | --- |
| 실행 환경 | Linux x86-64 |
| 필수 도구 | Java 25, Python 3.11 이상, Git, Bash 5 이상, GNU coreutils, `flock`, Codex CLI |
| 로그 조회 | `sqlite3` (`-readonly` 지원) |

### 지침 작성 방법

Git `origin`이 설정된 저장소의 `.agents/guides`에 지침별 디렉터리를 생성합니다. 저장소 루트에 `.agent`가 있으면 해당 디렉터리를 사용합니다.

```text
.agents/guides/interface-java/
  guideline.yaml
  content.md
```

`guideline.yaml`에는 지침을 제공할 조건을 작성합니다. 아래 예시는 Java 파일에 `interface`가 포함되었을 때 제공할 지침입니다.

```yaml
id: interface-java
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

| 필드 | 설명 |
| --- | --- |
| `id` | 지침의 고유 식별자 |
| `scope.repositories` | 적용할 저장소 (`"*"`: 전체 저장소) |
| `scope.languages` | 적용할 언어 (`java`, `kotlin`, `"*"` 등) |
| `when` | 지침을 검색할 이벤트 (`file_changed`: 파일 변경) |
| `match.any` | 변경된 파일에 하나 이상 일치해야 하는 정규식 목록 |
| `content` | 지침 본문 (`content.md`) |

`content.md`에는 에이전트가 따라야 할 지침을 Markdown으로 작성합니다. 예:

```markdown
# 인터페이스 설계

인터페이스는 호출자가 필요로 하는 행위를 정의합니다.
구현체의 내부 상태와 구현 방식은 노출하지 않습니다.
```

정규식은 관련 지침을 검색하는 조건입니다. 지침의 적용 여부는 에이전트가 코드의 맥락을 검토해 판단합니다.

### 명령어별 기능

| 명령어 | 기능 |
| --- | --- |
| `guidebook` | Guidebook 서버 실행 |
| `guidebook hook` | 현재 프로젝트에 Codex Hook 등록 |
| `guidebook investigate` | 변경된 파일과 지침의 일치 여부 조사 |
| `guidebook score DIR` | 조사 결과를 바탕으로 지침 검색 정확도 평가 |

`~/.local/bin`이 `PATH`에 없으면 `~/.local/bin/guidebook`으로 실행합니다.

작성한 지침이 필요한 상황에서 제공되는지 평가하려면 프로젝트에서 다음 명령을 실행합니다.

```bash
run=$(~/.local/bin/guidebook investigate)
```

`$run/snapshot.json`에서 검색 결과를 확인하고 `$run/labels.json`에 실제 관련 여부(`relevant`: `true`, `false`, 보류 시 `null`)와 판단 근거(`reason`)를 작성합니다.

```bash
~/.local/bin/guidebook score "$run"
```

관련 지침이 누락되거나 무관한 지침이 선택되는지 확인할 수 있습니다.

### 로그 조회

어떤 지침이 에이전트에 제공되었는지 확인하려면 릴리스 압축을 푼 위치에서 다음 명령을 실행합니다.

```bash
agent-guidebook/bin/inspect-db.sh
```

| 조회 인자 | 기능 |
| --- | --- |
| `recent` (기본값) | 최근 제공 이력 30건 |
| `sessions` | 세션별 지침 제공 횟수 |
| `guidelines` | 지침별 제공 횟수 |

## JPA와 Spring Java 지침

JPA, 트랜잭션, Spring 지침 13개는 `scope.repositories: ["*"]`로 모든 저장소의 Java 파일 변경에 적용합니다. 지침을 사용하려면 대상 저장소에서 Guidebook이 탐색하는 디렉터리에 지침을 배치하고 Codex Hook을 연결합니다. 기존 통합 JPA 및 Spring Boot 지침 디렉터리 두 개는 제거합니다. 지침 ID가 변경되므로 기존 세션에서도 관련 파일을 다시 검색하면 새 지침이 제공될 수 있습니다.

Javadoc 반환 및 예외 조건 지침은 기존과 같이 `Jeong-Rae/MasterServer`에만 적용합니다. 기존 인라인 YAML 지침이 있다면 Guidebook이 탐색하는 디렉터리 밖으로 옮깁니다.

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
