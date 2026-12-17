# GitHub 연동

## 연동 목적과 도메인 매핑

GitHub은 Change의 검토, 리뷰 대화 및 통합을 관리합니다.

| Workflow | GitHub |
| --- | --- |
| Change | PR 1개 |
| Goal | PR이 참조하는 소속 목표의 식별자 |
| Review | PR의 Diff 및 Review, Comment, Reply |
| Stack | PR 대상 브랜치를 통해 표현하는 선행 Change 의존관계 |
| 통합된 Change | Squash Merge된 PR |

## PR과 리뷰 대화

PR에서 Change ID와 소속 Goal ID를 확인할 수 있게 합니다. 사용자와 Agent는 같은 Workflow 도구를 통해 PR 및 리뷰 대화를 관리합니다.

PR과 리뷰 대화의 생성·수정·삭제는 지원되는 원격 동작으로 반영합니다.
PR의 게시 철회는 GitHub의 PR 닫기로 표현하며, Change 자체의 폐기는 별도의
Workflow 행위입니다. 사용자 결정이 필요한 상태 전환과 병합은
[Workflow 지침](../../SKILL.md)에 따릅니다.

## Stacked PR

Stack의 PR은 자신의 Change에 해당하는 Diff만 포함해야 합니다.

| PR | 최초 검토 대상 브랜치 |
| --- | --- |
| 첫 Change의 PR | 자체 변경이 없는 Stack 대표 브랜치 |
| 후속 Change의 PR | 해당 Change가 직접 의존하는 선행 Change 브랜치 |

첫 Change가 통합될 때는 PR의 대상을 설정된 병합 대상 브랜치로 맞춥니다.
선행 Change가 통합된 이후에는 [Git 연동](git.md)에 따라 후속 브랜치를 갱신하고
후속 PR의 대상을 새 기준 브랜치로 변경합니다. 각 PR의 Diff가 해당 Change만
포함하는지 다시 확인합니다.

## 통합 및 종료

- 선행 Change는 후속 Change의 완료를 기다리지 않고 통합할 수 있어야 합니다.
- 사용자가 병합을 승인하고 실패한 CI 검사가 없으면 실제 병합 대상 브랜치에
  Squash Merge를 요청합니다. GitHub는 저장소에 설정된 필수 검사 규칙을 적용합니다. Stack 대표 브랜치에 병합된 것만으로
  통합 완료로 판단하지 않습니다.
- 종료 요청 시 PR이 이미 병합된 경우 병합 후 동기화와 정리 절차를 재개합니다.
- 통합 대상 브랜치에서 Change별 스쿼시 커밋을 확인하고 [Git 연동](git.md)의
  종료 절차를 수행합니다. 커밋 제목은
  [커밋 및 PR 작성 규칙](../commit-pr.md)을 따릅니다.
