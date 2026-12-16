# Workflow

- [Must] Goal과 Change 단위의 개발, Git 작업 및 PR 관리는 `$workflow`를 사용해야 합니다.

# 빌드 명령

- [Must] 빌드와 배포에는 프로젝트에서 정한 CLI(Command line interface)와 명령만 사용해야 합니다.
- [Must] JVM 빌드에는 Gradle만 사용해야 합니다.
- [Must] `build`는 `clean` 없이 증분 방식으로 실행해야 합니다.
- [Must] `spotlessApply`, `test`, `build` 순으로 실행해야 합니다. `check`는 별도로 실행하지 않습니다.

```sh
./gradlew spotlessApply # HEAD 이후 변경된 파일에 기계적 포맷을 적용합니다.
./gradlew test --tests "com.example.mypackage.*" # Change 범위의 패키지 테스트를 실행합니다.
./gradlew build # clean 없이 증분 빌드를 실행합니다.
```

Spotless의 기준 Git ref는 `-PspotlessRatchetFrom` 또는 `SPOTLESS_RATCHET_FROM`으로 지정합니다. 둘 다 지정하지 않으면 `HEAD`를 사용합니다. PR CI에서는 병합 대상 브랜치의 base SHA를 `SPOTLESS_RATCHET_FROM`으로 전달해 `spotlessCheck`를 실행합니다.

# Declarative REST Docs 작성 규칙

- [Must] `sample`에는 `null`을 사용하지 않아야 합니다. `null` 전달이 API 의미에 필요하면 `sample`로 표현하지 않고 해당 의미를 나타내는 다른 API 메서드 또는 엔드포인트로 설계해야 합니다.
- [Must] 필드 또는 키가 생략될 수 있는 계약은 `optional = true`로 표현해야 합니다.
- [Must] `optional = true`인 요소도 `sample`에는 정상 처리되는 대표 값을 명시해야 합니다. `optional`은 값의 부재 가능성만 나타내며 `null` sample을 허용하는 의미로 사용하지 않습니다.

# 주요 디렉터리

아직 작성하지 않았습니다.

# 전문 스킬

- `$writing-guide`를 사용해야 합니다. 텍스트 기반 콘텐츠와 대화 응답을 작성, 수정, 검토할 때 스킬이 정한 글쓰기 기준을 적용해야 합니다.
