# Workflow CLI

## Linux x64 바이너리 설치

Git과 GitHub CLI(`gh`)가 필요합니다. CLI 자체는 JVM 없이 실행됩니다.
`change finish`에서 프로젝트의 Gradle 빌드를 실행하려면 해당 프로젝트의 JDK가 필요합니다.
GitHub 계정과 저장소는 `gh auth status`, `git remote -v`로 확인합니다.
저장소의 기본 Worktree는 병합 대상 브랜치에 둡니다.

공개된 릴리즈 태그를 지정하고 빈 디렉터리에서 실행합니다.
아래 태그는 예시입니다.

```sh
tag=workflow-v1.0.0
archive=workflow-linux-x64.tar.gz
gh release download "$tag" --repo Jeong-Rae/SpringKit --pattern "$archive*"
sha256sum -c "$archive.sha256" &&
  tar -xzf "$archive" &&
  install -Dm755 workflow/workflow "$HOME/.local/bin/workflow"
export PATH="$HOME/.local/bin:$PATH"
workflow --help
```

## 네이티브 빌드와 릴리즈

Linux x64에서 GraalVM 25의 `native-image`, GCC, glibc 및 zlib 개발 파일을 준비합니다.
저장소 루트에서 다음 명령을 실행합니다.

```sh
cd tools/workflow
./gradlew spotlessApply
./gradlew test
./gradlew build nativeTest
```

`nativeCompile`은 `build/native/workflow`를 만듭니다. `releaseTar`는 실행 파일과
README를 `build/distributions/workflow-linux-x64.tar.gz`에 묶습니다.
`nativeTest`는 두 작업을 순서대로 실행하고 압축을 푼 바이너리로 JVM 배포본과 같은 인수 시나리오를 실행합니다.

GitHub Actions는 `workflow-v1.0.0`처럼 `workflow-v*` 태그를 푸시할 때만 실행됩니다.
빌드와 테스트가 통과하면 압축 파일과 SHA-256 체크섬을 GitHub 초안 릴리즈에
첨부합니다. 같은 태그를 재실행하면 초안의 첨부 파일만 교체합니다.
공개된 릴리즈는 변경하지 않습니다.

## JVM 설치

Java 25로 개발하거나 네이티브 빌드 도구가 없는 환경에서 사용합니다.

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

[명령과 옵션](https://github.com/Jeong-Rae/SpringKit/blob/develop/.agents/skills/workflow/references/cli.md),
[작업 절차](https://github.com/Jeong-Rae/SpringKit/blob/develop/.agents/skills/workflow/SKILL.md)를 참고하세요.

## 구현 구조

picocli가 인자 검증과 명령별 도움말을 담당합니다. `Main`은 검증한 명령을 해당 Usecase에 전달합니다. `space`, `review`, `change`는
각 명령의 실행 순서를 관리합니다. `domain/Change`가 브랜치 관계와 상태를 관리하고
`infra`가 Git, GitHub 및 로컬 기록에 접근합니다.

GitHub PR 응답은 Gson으로 `PullRequest` 레코드에 매핑합니다. JSON으로 읽는
레코드를 변경할 때는 GraalVM의 `reachability-metadata.json`도 확인합니다.

## 인수 테스트

`test`는 Gradle이 설치한 JVM 실행 파일을, `nativeTest`는 배포 압축 파일에서
추출한 바이너리를 별도 프로세스로 실행합니다. 두 작업 모두 같은 시나리오를 사용합니다.

개발자는 작업 공간을 열고 PR을 게시합니다. 리뷰어는 댓글을 작성하고 관리자는
승인과 CI 상태를 확인한 뒤 Change를 종료합니다. 각 Actor는 작업 디렉터리에서
CLI를 실행하고 종료 코드, 출력, 파일과 Git 이력으로 결과를 확인합니다.

Git 저장소와 원격 저장소는 임시 디렉터리에 만듭니다. GitHub의 응답과 병합은
테스트용 `gh`가 모사합니다. 실제 GitHub 계정 권한과 네트워크는 검증하지 않습니다.
