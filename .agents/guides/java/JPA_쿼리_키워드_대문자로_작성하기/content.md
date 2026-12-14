# JPA 쿼리 키워드 대문자로 작성하기

## 작성 지침

SQL/JPQL의 `SELECT`, `FROM`, `WHERE`, `JOIN`, `AND` 같은 키워드는 대문자로 씁니다.

## Do Not 예시

```java
@Query("select p from PlayerEntity p where p.id = :id")
```

## Do 예시

```java
@Query("SELECT p FROM PlayerEntity p WHERE p.id = :id")
```
