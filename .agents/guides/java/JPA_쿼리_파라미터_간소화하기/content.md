# JPA 쿼리 파라미터 간소화하기

## 작성 지침

쿼리의 이름 있는 파라미터가 Java 파라미터 이름과 일치하고 컴파일 결과에 이름이 보존되면 `@Param`을 생략합니다. [Spring Data JPA 쿼리 메서드](https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html)

## Do Not 예시

```java
@Query("SELECT p FROM PlayerEntity p WHERE p.id = :id")
Optional<PlayerEntity> findPlayer(@Param("id") UUID id);
```

## Do 예시

```java
@Query("SELECT p FROM PlayerEntity p WHERE p.id = :id")
Optional<PlayerEntity> findPlayer(UUID id);
```
