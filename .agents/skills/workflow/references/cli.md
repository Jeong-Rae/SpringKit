# Workflow CLI

이 문서는 새 Workflow CLI의 명령 및 설정 계약을 정의합니다. 신규 CLI는 기존
Workflow 도구를 대체하며, 이 문서와 도메인 규칙을 기준으로 구현합니다.
기존 명령, 옵션 및 설정과의 하위 호환성은 요구하지 않습니다.

## Space

| 명령 | 동작 |
| --- | --- |
| `space open <change-id>` | Change에 대응하는 브랜치와 Worktree를 새로 생성하거나 기존 작업 공간으로 전환 |
| `space list` | 관리 중인 작업 공간 조회 |

새 작업 공간을 열 때 소속 Goal을 지정합니다. 기존 공간은 Change ID로 다시
접근할 수 있습니다.

| 옵션 | 의미 |
| --- | --- |
| `--goal <goal-id>` | 소속 Goal 지정 |
| `--after <change-id>` | 실제로 의존하는 선행 Change 지정 |
| `--stack <id>` | Goal ID 또는 대표 Change ID로 Stack 식별 |

작업 공간을 연 후에는 실제 작업 위치와 브랜치를 확인합니다. 셸 연동 방식에
따라 작업 디렉터리가 전환되거나 이동할 경로가 제공될 수 있습니다.

사용 예시:

```sh
workflow space open C-101 --goal G-10
workflow space open C-102 --goal G-10 --after C-101
workflow space open C-101
```

## Review

| 명령 | 동작 |
| --- | --- |
| `review open` | Change 게시 및 초안 PR 생성 |
| `review update` | 코드 변경 및 PR 내용 갱신 |
| `review show` | 해당 PR의 Diff, 상태, CI 결과, 승인 및 리뷰 의견 조회 |
| `review delete` | PR 게시 철회 |
| `review comment create`, `update`, `delete` | 리뷰 댓글 생성, 수정, 삭제 |
| `review reply create`, `update`, `delete` | 리뷰 답글 생성, 수정, 삭제 |

PR 게시 철회는 Change의 폐기와 구분합니다. 대상 식별자와 본문 전달 옵션의
구체적인 계약은 아래 SpringKit 실행 계약을 따릅니다.

## Change

| 명령 | 동작 |
| --- | --- |
| `change id` | 같은 저장소의 Worktree가 공유하는 접두사별 다음 ID를 발급하고 한 줄로 출력 |
| `change ready [change-id]` | PR을 리뷰 준비 상태로 전환 |
| `change keep [change-id]` | Change 유지 결정 |
| `change drop [change-id]` | Change 폐기 결정 |
| `change finish [change-id]` | Change 스쿼시 병합, 검증 및 작업 공간 정리. 이미 병합된 경우 후속 절차 재개 |

실행 권한과 사용자 의사결정은 [Workflow 지침](../SKILL.md)에 따릅니다.

## 설정 및 상태

설정에는 사용자가 변경할 수 있는 프로젝트 정책을 기록합니다. 상태에는 Workflow가
관리하는 작업 기록을 저장합니다. `.workflow` 계열 파일을 사용할 수 있습니다.

| 설정 항목 | 값 |
| --- | --- |
| 병합 대상 브랜치 | 기본값 `main`; 프로젝트에 따라 `develop` 등으로 변경 가능 |

프로젝트에 필요한 병합 대상 브랜치를 설정합니다. 파일명, 프로퍼티 이름,
저장 위치는 아래 SpringKit 실행 계약을 따릅니다.

상태에는 필요한 범위에서 다음 정보를 기록할 수 있습니다.

- Goal ID, Change ID
- 브랜치와 작업 공간의 연결 정보
- PR 등 외부 시스템의 식별자
- Stack의 식별자와 선행 의존관계

상태 변경은 Workflow 명령으로 수행합니다. 관리 중인 작업 기록을 현재 작업 공간
및 외부 시스템과 대조하여 정확한 Change를 선택합니다.

## SpringKit 실행 계약

[Java 25 CLI 설치 안내](../../../../tools/workflow/README.md)를 따릅니다.
기본 Worktree 루트의 `.workflow.toml`에서 `target = "develop"`을 읽습니다.
설정 파일이 없으면 현재 Worktree의 파일을 확인합니다. 두 곳 모두 파일이 없으면
저장소 로컬 Git 설정 `workflow.target`을 사용하며 기본값은 `main`입니다.
파일이 있으면 문자열 `target`이 필수입니다. 선택 항목인 `[change]`의 `prefix`는
식별자 규칙을 따릅니다. 기본값은 `C-`이며 SpringKit은 `sk-`를 사용합니다.
`workflow change id`는 작업 공간을 만들지 않습니다. 별도 클론은 번호를 공유하지 않습니다.
관리 기록은 Git 공통 디렉터리의 `workflow/`에 둡니다. 직접 편집하지 않습니다.

- `space open`은 이동할 절대 경로를 출력합니다. `cd "$(workflow space open C-101)"`으로 이동합니다.
- 식별자는 영문자나 숫자로 시작하고 영문자, 숫자, 밑줄, 하이픈을 사용합니다.
  브랜치는 `feature/<change-id>`, Worktree는 `.worktree/<change-id>`입니다.
- 첫 Change에 `--stack`을 생략하고 나중에 `--after`로 연결하면 첫 Change ID가 Stack ID가 됩니다.
  대표 브랜치는 `stack/<id>`입니다.
- `review open --title TEXT --body-file FILE`은 제목에 `[ChangeId]`, 본문에 `Goal: GoalId`를
  붙입니다. 철회한 PR은 다시 열어 초안으로 돌립니다.
- `review update`는 커밋을 게시하고 지정한 `--title`과 `--body-file`만 교체합니다.
- `review comment create`는 PR 일반 댓글을 작성합니다. `review reply create --id ID`는
  코드 리뷰의 최상위 댓글에 답합니다. 두 명령 모두 `--body-file FILE`로 본문을 받습니다.
  수정과 삭제에는 대상 댓글이나 답글의 숫자 ID를 `--id`로 지정합니다. 수정 시 본문 파일도 지정합니다.
- `change drop`은 폐기를 기록하고 Worktree와 커밋을 보존합니다. 후속 Change가 있으면 중단합니다.
  유지하려면 `change keep`을 사용합니다. PR 철회는 별도 명령입니다.

## 종료 및 복구

`change ready`, `keep`, `drop`, `finish`에서 ID를 생략하면 현재 Space를 사용합니다.
기본 Worktree나 다른 Space에서도 `workflow change ready C-101`처럼 ID를 지정할 수 있습니다.
`ready`와 `finish`는 `--id C-101`도 지원합니다. 위치 인자와 함께 사용할 수 없습니다.
`ready`와 `finish`는 브랜치명과 PR 번호도 받습니다. 예를 들어
`workflow change ready feature/legacy` 또는 `workflow change finish 101`로 지정합니다.
숫자로만 된 Change ID와 PR 번호가 같으면 `workflow change finish '#101'`처럼 지정합니다.
PR 제목의 Change ID와 본문의 Goal이 로컬 기록과 일치해야 합니다.
PR 브랜치가 로컬 작업 브랜치와 다르면 두 브랜치의 파일 내용과 병합 대상과의
공통 조상을 `finish`에서 확인합니다. 연결한 PR 번호는 Change 기록에 저장하므로
이후 `ready`와 `finish`에서 Change ID로 같은 PR을 조회합니다.
기본 Worktree와 대상 Space의 미커밋 변경을 먼저 정리합니다.

Stack 첫 PR의 대상이 대표 브랜치이면 병합 대상으로 변경한 뒤 멈춥니다.
Diff와 리뷰 상태를 확인한 뒤 종료를 다시 요청합니다.
인증된 계정이 저장소 소유자이자 PR 작성자이고 GitHub의 리뷰 결정이 비어 있으면,
리뷰 준비 상태에서 별도 리뷰 승인 없이 `finish`로 병합할 수 있습니다.
`finish`의 CI 검사는 GitHub가 `fail`로 분류한 검사에서 중단합니다.
검사가 없거나 대기, 생략 또는 취소 상태여도 병합 요청을 보냅니다.
GitHub에 필수 검사가 설정되어 있으면 GitHub가 병합 시 해당 규칙을 적용합니다.
이미 병합된 경우에는 병합 결과를 확인하고 동기화와 Gradle 검증부터 재개합니다.
검증 실패 시 원인을 해결한 뒤 같은 명령을 실행합니다.

후속 브랜치의 rebase가 충돌하면 해당 Space에서 충돌을 해결하고
`git rebase --continue`를 실행합니다. 선행 Change에서 종료를 다시 요청하면
기록한 분기점으로 나머지 후속 Change를 갱신하고 PR 대상을 확인합니다.
