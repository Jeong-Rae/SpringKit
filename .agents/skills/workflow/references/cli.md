# Workflow CLI

이 문서는 Workflow의 목표 명령 계약을 정의합니다. 현재 저장소에서 사용할 수 있는
명령과 옵션은 해당 버전의 매뉴얼 및 `--help`로 확인합니다. SpringKit의 현행
[매뉴얼](../../../../tools/workflow/MANUAL.md)과 명령이 다르면 `AGENTS.md`에
따라 지원되는 명령을 사용하고, 지원되지 않는 기능은 사용자에게 알립니다.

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
| `--task <task-id>` | 관련 Task 지정 |
| `--after <change-id>` | 실제로 의존하는 선행 Change 지정 |
| `--stack <id>` | Goal ID 또는 대표 Change ID로 Stack 식별 |

작업 공간을 연 후에는 실제 작업 위치와 브랜치를 확인합니다. 셸 연동 방식에
따라 작업 디렉터리가 전환되거나 이동할 경로가 제공될 수 있습니다.

목표 명령 예시:

```sh
workflow space open C-101 --goal G-10 --task SK-30
workflow space open C-102 --goal G-10 --after C-101
workflow space open C-101
```

## Review

| 명령 | 동작 |
| --- | --- |
| `review open` | Change 게시 및 초안 PR 생성 |
| `review update` | 코드 변경 및 PR 내용 갱신 |
| `review show` | 해당 PR의 Diff, 상태 및 리뷰 의견 조회 |
| `review delete` | PR 게시 철회 |
| `review comment create`, `update`, `delete` | 리뷰 댓글 생성, 수정, 삭제 |
| `review reply create`, `update`, `delete` | 리뷰 답글 생성, 수정, 삭제 |

PR 게시 철회는 Change의 폐기와 구분합니다. 대상 식별자와 본문 전달 옵션은
사용 중인 CLI 버전의 계약을 따릅니다.

## Change

| 명령 | 동작 |
| --- | --- |
| `change ready` | PR을 리뷰 준비 상태로 전환 |
| `change keep` | Change 유지 결정 |
| `change drop` | Change 폐기 결정 |
| `change finish` | Change 병합 및 작업 공간 정리 |

실행 권한과 사용자 의사결정은 [Workflow 지침](../SKILL.md)에 따릅니다.

## 설정 및 상태

설정에는 사용자가 변경할 수 있는 프로젝트 정책을 기록합니다. 상태에는 Workflow가
관리하는 작업 기록을 저장합니다. `.workflow` 계열 파일을 사용할 수 있으며,
실제 경로, 프로퍼티 이름 및 형식은 CLI의 설정 계약을 확인합니다.

| 설정 항목 | 값 |
| --- | --- |
| 병합 대상 브랜치 | 기본값 `main`; 프로젝트에 따라 `develop` 등으로 변경 가능 |

설정 파일을 작성할 때 적용 중인 프로젝트 설정과 CLI에서 지원하는 스키마를 먼저
확인하고, 기본값과 달라야 하는 항목을 지정합니다. SpringKit의 현행
`AGENTS.md`는 `develop`을 병합 대상으로 지정합니다. 목표 설정의 구체적인
파일명·프로퍼티 키·직렬화 형식은 아직 확정하지 않았으므로 임의의 설정 파일을
실행 계약으로 사용하지 않습니다.

상태에는 필요한 범위에서 다음 정보를 기록할 수 있습니다.

- Goal ID, Change ID, 관련 Task ID
- 브랜치와 작업 공간의 연결 정보
- PR 등 외부 시스템의 식별자
- Stack의 식별자와 선행 의존관계

상태 변경은 지원되는 Workflow 동작으로 수행합니다. 기존 기록이 있으면 현재
작업 공간 및 외부 시스템과 대조하여 정확한 Change를 선택합니다.
