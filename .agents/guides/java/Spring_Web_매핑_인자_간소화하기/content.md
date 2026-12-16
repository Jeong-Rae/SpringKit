# Spring Web 매핑 인자 간소화하기

## 작성 지침

어노테이션 인자를 생략해도 동작과 결과가 같다면 반드시 생략합니다. 기본값이 같거나 Spring이 선언 이름에서 같은 값을 알아낼 수 있는 경우에 적용합니다. 인자를 생략하면 적용 대상이나 동작이 달라지는 경우에는 값을 명시합니다.

## Do Not 예시

```java
@GetMapping(value = "/players", produces = {})
public List<Player> players() { return query.execute(); }
```

## Do 예시

```java
@GetMapping("/players")
public List<Player> players() { return query.execute(); }
```
