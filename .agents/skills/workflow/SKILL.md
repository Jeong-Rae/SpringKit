---
name: workflow
description: >-
  Goal을 Change로 나누고 Change의 작업 공간, PR, 리뷰 및 병합을 관리하는
  Workflow 방법론입니다. Change ID를 받아 개발을 시작하거나, 작업 공간을 전환하거나,
  PR과 리뷰 의견을 관리하거나, 사용자의 승인에 따라 Change를 종료할 때 사용합니다.
---

# Workflow

Goal을 달성하기 위해 독립적으로 검토하고 병합할 수 있는 Change를 수행합니다.
사용자와 Agent는 동일한 Workflow 도구를 사용합니다. 이 스킬이 정의하는 명령
계약을 구현한 신규 CLI로 기존 Workflow 도구를 대체합니다.

## 공통 규칙

- 작업 전에 프로젝트의 빌드 및 검증 지침을 확인합니다.
- 텍스트를 작성·수정·검토하기 전에 `$writing-guide`를
  읽고 윤문 기준을 적용합니다. 문서, 커밋, PR, 댓글, 답글, 사용자 응답에 적용합니다.
- 사용자가 부여한 식별자와 작업 범위를 유지합니다. Goal 및 Change의 관계를 확인하고,
  병렬로 수행할 수 있는 작업에 선행 의존성을 부여하지 않습니다.
- 작업 공간 생성, PR 게시 및 병합에는 [CLI](references/cli.md)의 명령 계약을
  구현한 Workflow 도구를 사용합니다.

## 수행 절차

1. Change ID와 소속 Goal을 확인하고 필요한 경우 선행 Change를 연결합니다.
   새 Change의 ID를 지정받지 않았다면 에이전트마다 `workflow change id`로 ID를 발급받습니다.
2. 해당 Change의 작업 공간을 확보합니다. 구현 범위를 독립적으로 검증할 수 있는
   단계로 나누고, 각 단계를 검증한 뒤 다음 단계로 진행합니다.
3. [커밋 및 PR 규칙](references/commit-pr.md)에 따라 변경을 커밋하고 초안 PR을
   게시합니다. PR 제목과 본문을 작성·갱신할 때 해당 규칙이 참조하는 PR 작성 스킬을
   적용합니다.
4. PR의 상태, Diff, CI 결과 및 리뷰 의견을 조회하고 사용자에게 결과를 보고합니다.
   사용자가 반영을 요청한 범위에서 동일한 Change의 작업 공간을 수정·검증하고,
   커밋한 뒤 `review update`로 게시합니다. 게시 후 승인과 CI 통과 여부를 다시
   확인합니다. PR, 댓글, 답글은 사용자의 관점과 의도를 기준으로 관리합니다.
5. 준비, 유지, 폐기, 종료는 사용자가 결정합니다. Agent는 개별 행위에 대한
   사용자 승인을 받은 경우에만 `change ready`, `change keep`, `change drop`,
   `change finish`에 해당하는 작업을 대리 실행합니다.

사용자와 Agent의 책임 차이는 Agent 행동 지침으로 적용합니다. 기능 사용 권한을
구분하는 별도의 CLI 승인 모델을 요구하지 않습니다. 기존 저장소의 인증, 계정 및
접근 권한 규칙은 유지합니다.

## 참조 문서

| 작업 | 읽을 문서 |
| --- | --- |
| Goal, Change, Space, Review, Stack의 의미와 작업 분해 | [도메인](references/domain.md) |
| 명령 실행 및 설정·상태 관리 | [CLI](references/cli.md) |
| 커밋, PR 및 리뷰 대화 작성 | [커밋 및 PR 규칙](references/commit-pr.md) |
| 브랜치, Worktree, 커밋의 관계 | [Git 연동](references/integrations/git.md) |
| PR, 리뷰 의견, Stacked PR 및 병합 | [GitHub 연동](references/integrations/github.md) |

새 외부 시스템을 도입할 때는 `references/integrations/`에 해당 시스템의 연동
문서를 추가하고 참조 표를 갱신합니다. 연동 문서는 도메인 매핑, 식별자 관계,
생명주기 연동 및 시스템별 제약을 정의합니다.
