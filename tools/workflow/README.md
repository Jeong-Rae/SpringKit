# Workflow CLI

Java 25, Git, GitHub CLI(`gh`)가 필요합니다. GitHub에서 PR을 관리할 계정으로
로그인하고 `gh auth status`와 `git remote -v`로 계정과 원격 저장소를 확인하세요.
저장소의 기본 Worktree는 병합 대상 브랜치에 둡니다.

## 설치

저장소 루트에서 실행합니다. Gradle Wrapper가 실행 파일과 의존성을 만듭니다.
종료할 때 작업 공간을 삭제하므로 설치본은 Worktree 밖에 둡니다.

```sh
cd tools/workflow
./gradlew spotlessApply
./gradlew test
./gradlew build installDist
mkdir -p "$HOME/.local/opt"
cp -R build/install/workflow "$HOME/.local/opt/"
export PATH="$HOME/.local/opt/workflow/bin:$PATH"
workflow --help
```

## 첫 Change

```sh
cd "$(workflow space open C-101 --goal G-10)"
workflow space list
```

코드를 작성하고 검증한 뒤 커밋합니다. PR 설명을 파일에 작성하고 다음 명령을 실행합니다.

```sh
workflow review open --title '검색 결과 캐싱 추가' --body-file /tmp/pr.md
workflow review show
```

[명령과 옵션](../../.agents/skills/workflow/references/cli.md),
[작업 절차](../../.agents/skills/workflow/SKILL.md)를 참고하세요.

## 구현 구조

`Main`은 인자를 파싱하고 명령별 진입점을 호출합니다. `space`, `review`, `change`는
각 명령의 실행 순서를 관리합니다. `domain/Change`가 브랜치 관계와 상태를 관리하고
`infra`가 Git, GitHub 및 로컬 기록에 접근합니다.

테스트는 임시 Git 저장소와 모의 `gh`를 사용합니다. 실제 GitHub에 게시하지 않습니다.
