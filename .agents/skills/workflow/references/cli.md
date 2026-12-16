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
| `--task <task-id>` | 관련 Task 지정 |
| `--after <change-id>` | 실제로 의존하는 선행 Change 지정 |
| `--stack <id>` | Goal ID 또는 대표 Change ID로 Stack 식별 |

작업 공간을 연 후에는 실제 작업 위치와 브랜치를 확인합니다. 셸 연동 방식에
따라 작업 디렉터리가 전환되거나 이동할 경로가 제공될 수 있습니다.

사용 예시:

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
| `review show` | 해당 PR의 Diff, 상태, CI 결과, 승인 및 리뷰 의견 조회 |
| `review delete` | PR 게시 철회 |
| `review comment create`, `update`, `delete` | 리뷰 댓글 생성, 수정, 삭제 |
| `review reply create`, `update`, `delete` | 리뷰 답글 생성, 수정, 삭제 |

PR 게시 철회는 Change의 폐기와 구분합니다. 대상 식별자와 본문 전달 옵션의
구체적인 계약은 신규 CLI 구현 시 정의합니다.

## Change

| 명령 | 동작 |
| --- | --- |
| `change ready` | PR을 리뷰 준비 상태로 전환 |
| `change keep` | Change 유지 결정 |
| `change drop` | Change 폐기 결정 |
| `change finish` | Change 스쿼시 병합, 검증 및 작업 공간 정리. 이미 병합된 경우 후속 절차 재개 |

실행 권한과 사용자 의사결정은 [Workflow 지침](../SKILL.md)에 따릅니다.

## 설정 및 상태

설정에는 사용자가 변경할 수 있는 프로젝트 정책을 기록합니다. 상태에는 Workflow가
관리하는 작업 기록을 저장합니다. `.workflow` 계열 파일을 사용할 수 있습니다.

| 설정 항목 | 값 |
| --- | --- |
| 병합 대상 브랜치 | 기본값 `main`; 프로젝트에 따라 `develop` 등으로 변경 가능 |

프로젝트에 필요한 병합 대상 브랜치를 설정합니다. 구체적인 파일명, 프로퍼티 이름,
직렬화 형식은 신규 CLI의 설정 계약으로 정의합니다.

상태에는 필요한 범위에서 다음 정보를 기록할 수 있습니다.

- Goal ID, Change ID, 관련 Task ID
- 브랜치와 작업 공간의 연결 정보
- PR 등 외부 시스템의 식별자
- Stack의 식별자와 선행 의존관계

상태 변경은 Workflow 명령으로 수행합니다. 관리 중인 작업 기록을 현재 작업 공간
및 외부 시스템과 대조하여 정확한 Change를 선택합니다.
