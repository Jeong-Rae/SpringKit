# Git 연동

## 연동 목적과 도메인 매핑

Git은 Change별 코드의 이력과 로컬 작업 공간을 관리합니다.

| Workflow | Git |
| --- | --- |
| Change | 변경을 기록하는 브랜치 |
| Space | 해당 브랜치의 Worktree |
| Stack | Stack 대표 브랜치와 선행 Change 브랜치의 관계 |
| 통합된 Change | 병합 대상 브랜치의 Squash Commit |

## 식별자 및 작업 공간

Change ID로 브랜치와 Worktree의 연결을 식별합니다. Goal ID와 관련 Task ID는
브랜치 description, tag 또는 Workflow의 관리 메타데이터에 기록할 수 있습니다.
Change 브랜치 이름은 `<type>/<change-id>` 형식을 사용합니다. 예:
`feature/C-101`.

작업을 시작하거나 재개할 때 대상 브랜치와 Worktree를 확인합니다. 독립적인
Change는 `.worktree` 아래의 별도 Worktree에서 서로의 변경을 포함하지 않도록
수행합니다.

## Stack 및 병합

Stack을 구성할 때 Goal ID 또는 대표 Change ID를 기반으로 통합 대상 브랜치에서
자체 코드 변경이 없는 대표 브랜치를 만듭니다. 첫 Change는 대표 브랜치에서
분기하고, 실제 코드 의존성이 있는 후속 Change만 직전 Change에서 분기합니다.
대표 Change ID를 사용하는 경우에도 대표 브랜치와 변경을 수행하는 브랜치의
식별을 구분합니다.

예:

```text
main
└─ G-10 (Stack 대표 브랜치, 자체 변경 없음)
   └─ C-101
      └─ C-102
```

독립적으로 작업할 수 있는 Change는 통합 대상 브랜치에서 별도로 분기합니다.

선행 Change가 Squash Merge로 통합되면 후속 브랜치의 기준을 통합 결과로
갱신하여 이미 통합된 코드가 후속 Change에 다시 포함되지 않도록 합니다.
후속 Change의 고유 변경과 의존성을 보존하고, 충돌이 있으면 해결하기 전까지
다음 병합을 진행하지 않습니다. PR의 대상 변경은
[GitHub 연동](github.md)을 따릅니다.

원격 PR의 Squash Merge 커밋을 병합 대상 브랜치의 기준으로 사용합니다.
병합 후 로컬 대상 브랜치를 원격과 fast-forward로 동기화하고, 프로젝트가 정한
빌드 및 검증을 통과한 뒤 해당 Change의 로컬·원격 브랜치와 Worktree를 정리합니다.
후속 Change에 필요한 브랜치와 변경 사항은 보존합니다.
