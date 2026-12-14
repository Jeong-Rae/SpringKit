# JPA Projection 사용하기

### 작성 지침

호출자가 엔티티의 일부 속성만 사용하면 Projection으로 필요한 열을 조회합니다. 클래스 기반 Projection은 메서드 이름으로 조회 조건을 표현할 수 있으면 Derived Query를 사용합니다. JPQL을 직접 작성해야 하면 Spring Data JPA의 DTO Query Rewriting으로 생성자 표현식을 생략합니다. 사용 중인 버전이나 쿼리에서 자동 재작성을 지원하지 않으면 JPQL 생성자 표현식(`SELECT NEW`)을 명시합니다.

Derived Query에서는 DTO 생성자 파라미터 이름을 엔티티 속성 이름과 일치시킵니다. DTO Query Rewriting에서는 조회 항목의 순서와 타입을 DTO 생성자와 일치시키고 SELECT 항목에 별칭을 사용하지 않습니다. [Spring Data JPA Projection](https://docs.spring.io/spring-data/jpa/reference/repositories/projections.html#projections.dtos.query-rewriting)

Projection 타입은 별도 Java 파일에 최상위 타입으로 선언합니다.

### Do Not 예시

```java
// 호출자가 이름만 쓰는 전용 조회에서 엔티티 전체를 가져옴
@Query("SELECT p FROM PlayerEntity p WHERE p.id = :id")
Optional<PlayerEntity> findPlayerForNameById(UUID id);
```

### Do 예시

```java
package org.codequistify.master.player.adapter.out.persistence.projection;

public record PlayerNameProjection(String name) {}
```

메서드 이름으로 조회 조건을 표현할 수 있으면 Derived Query를 사용합니다.

```java
Optional<PlayerNameProjection> findNameById(UUID id);
```

JPQL을 직접 선언하는 경우에는 DTO Query Rewriting을 활용합니다.

```java
@Query("""
        SELECT p.name
        FROM PlayerEntity p
        WHERE p.id = :id
        """)
Optional<PlayerNameProjection> findNameById(UUID id);
```

자동 재작성을 지원하지 않는 경우에는 생성자 표현식을 명시합니다.

```java
@Query("""
        SELECT NEW org.codequistify.master.player.adapter.out.persistence.projection.PlayerNameProjection(p.name)
        FROM PlayerEntity p
        WHERE p.id = :id
        """)
Optional<PlayerNameProjection> findNameById(UUID id);
```
