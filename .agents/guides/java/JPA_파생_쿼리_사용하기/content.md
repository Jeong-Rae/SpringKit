# JPA 파생 쿼리 사용하기

## 작성 지침

Spring Data JPA의 기본 메서드나 메서드 이름으로 같은 조회를 구현할 수 있으면 `@Query`를 생략합니다. 중첩 속성의 경로가 모호하지 않으면 이름에 `_`를 생략합니다. 예를 들어 `PlayerAuthenticationEntity`에 직접 선언한 `playerId` 속성이 없으면 `findByPlayerId`는 `player.id`로 해석됩니다. [Spring Data JPA 속성 경로 규칙](https://docs.spring.io/spring-data/jpa/reference/repositories/query-methods-details.html#repositories.query-methods.query-property-expressions)

## Do Not 예시

```java
@Query("SELECT a FROM PlayerAuthenticationEntity a WHERE a.id = :id")
Optional<PlayerAuthenticationEntity> findById(Long id);

Optional<PlayerAuthenticationEntity> findByPlayer_Id(UUID playerId);
```

## Do 예시

```java
interface PlayerAuthenticationJpaRepository extends Repository<PlayerAuthenticationEntity, Long> {
    Optional<PlayerAuthenticationEntity> findById(Long id);
    Optional<PlayerAuthenticationEntity> findByPlayerId(UUID playerId);
}
```
