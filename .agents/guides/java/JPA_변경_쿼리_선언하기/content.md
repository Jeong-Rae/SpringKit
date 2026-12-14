# JPA 변경 쿼리 선언하기

## 작성 지침

`@Modifying`은 `@Query`로 선언한 갱신/삭제 쿼리처럼 상태를 변경하는 쿼리에 붙입니다. [Spring Data JPA 쿼리 메서드](https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html)

## Do Not 예시

```java
@Query("UPDATE PlayerEntity p SET p.name = :name WHERE p.id = :id")
int updateName(UUID id, String name);
```

## Do 예시

```java
@Modifying
@Query("UPDATE PlayerEntity p SET p.name = :name WHERE p.id = :id")
int updateName(UUID id, String name);
```
