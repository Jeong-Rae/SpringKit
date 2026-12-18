# Declarative REST Docs

`core`는 Kotlin 문서 모델과 DSL을 제공합니다. HTTP 메서드는 문자열로 받고 DSL에서 대문자로 변환합니다.
`spring`은 이 모델을 Spring REST Docs와 MockMvc 요청으로 변환합니다. Spring 테스트와 OpenAPI 검증도 이 모듈에서 실행합니다.

## 로컬 프로젝트에서 사용

Gradle의 복합 빌드로 연결합니다. 예를 들어 SpringKit과 같은 상위 디렉터리에 있는 프로젝트라면
`settings.gradle.kts`에 다음 줄을 추가합니다.

```kotlin
includeBuild("../SpringKit/libraries/rest-docs")
```

모델과 DSL만 쓰는 모듈의 `build.gradle.kts`에서는 다음 의존성을 사용합니다.

```kotlin
dependencies {
  implementation("io.springkit.restdocs:core:0.0.1-SNAPSHOT")
}
```

Spring MVC 테스트에서 `DeclarativeRestDocsTest`를 사용하려면 다음 의존성을 선택합니다.
`spring`은 `core`를 함께 제공합니다.

```kotlin
dependencies {
  testImplementation("io.springkit.restdocs:spring:0.0.1-SNAPSHOT")
}
```

두 모듈의 공개 타입은 `io.springkit.restdocs` 패키지에 있습니다.
필드나 키가 생략될 수 있으면 `optional = true`를 지정하고 `sample`에는 정상 처리되는 대표 값을 씁니다.

## 검증

JDK 24를 준비하고 이 디렉터리에서 실행합니다. 전체 빌드에 Spring 통합 테스트와 OpenAPI 기준선 검증이 포함됩니다.

```bash
./gradlew spotlessApply
./gradlew test
./gradlew build
```
