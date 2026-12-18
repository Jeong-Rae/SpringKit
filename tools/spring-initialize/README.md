# Spring Initialize

Bash 4 이상에서 다음 명령으로 Kotlin 프로젝트를 생성합니다. 생성 시 네트워크 연결은 필요하지 않습니다.

```bash
./springkit initialize single hello-app io.example
./springkit initialize multi order-service io.example ../orders
```

첫 번째 명령은 현재 디렉터리에 `hello-app`을 만듭니다. 패키지는 `io.example.helloapp`이고 진입 클래스는 `HelloAppApplication`입니다.
두 번째 명령은 `../orders`에 presentation, application, domain, infrastructure, batch, worker 모듈을 만듭니다.
출력 경로의 상위 디렉터리가 있어야 합니다. 기존 디렉터리는 덮어쓰지 않습니다.

프로젝트 이름에는 영문 소문자, 숫자와 하이픈을 씁니다. 첫 글자는 영문 소문자입니다.
그룹은 점으로 구분한 소문자 패키지 이름입니다.
공통 파일과 Wrapper는 `shared/gradle`에서 복사합니다. 생성 후에는 SpringKit에 의존하지 않습니다.

JDK 24를 준비하고 생성한 디렉터리에서 빌드합니다.

```bash
./gradlew spotlessApply
./gradlew test
./gradlew build
```

문서화가 필요하면 [REST Docs](../../libraries/rest-docs/README.md)를 별도로 연결합니다.
