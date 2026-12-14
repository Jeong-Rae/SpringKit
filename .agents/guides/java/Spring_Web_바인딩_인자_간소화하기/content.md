# Spring Web 바인딩 인자 간소화하기

기본값이나 선언 이름으로 같은 동작이 보장되면 어노테이션 선언을 간소화합니다.

## 어노테이션 인자 생략

### 작성 지침

어노테이션 인자를 생략해도 동작과 결과가 같다면 반드시 생략합니다. 기본값이 같거나 Spring이 선언 이름에서 같은 값을 알아낼 수 있는 경우에 적용합니다. 인자를 생략하면 적용 대상이나 동작이 달라지는 경우에는 값을 명시합니다.

아래 예시는 Java 파라미터 이름이 컴파일 결과에 보존되는 경우를 기준으로 합니다.

### Do Not 예시

```java
// 경로 변수와 Java 파라미터 이름이 같은데도 이름을 반복함
@GetMapping("/auth/{provider}/url")
public ResponseEntity<String> loginUrl(@PathVariable("provider") Provider provider) {
    return ResponseEntity.ok(loginUrlQuery.execute(provider));
}
```

### Do 예시

```java
// Spring이 Java 파라미터 이름에서 경로 변수 이름을 확인함
@GetMapping("/auth/{provider}/url")
public ResponseEntity<String> loginUrl(@PathVariable Provider provider) {
    return ResponseEntity.ok(loginUrlQuery.execute(provider));
}

// 경로 변수와 Java 파라미터 이름이 다르면 경로 변수 이름을 지정함
@GetMapping("/auth/{provider}/url")
public ResponseEntity<String> loginUrl(@PathVariable("provider") Provider oauthProvider) {
    return ResponseEntity.ok(loginUrlQuery.execute(oauthProvider));
}
```
