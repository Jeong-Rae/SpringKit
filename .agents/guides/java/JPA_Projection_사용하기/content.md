# JPA Projection 사용하기

### 작성 지침

호출자가 엔티티의 일부 속성만 사용하면 Projection으로 필요한 열을 조회합니다. 고정된 조건으로 조회하는 단순 Projection에는 JPQL 생성자 표현식(`SELECT NEW`)을 사용합니다. Projection 타입은 별도 Java 파일에 최상위 타입으로 선언합니다.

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

```java
@Query("""
        SELECT NEW org.codequistify.master.player.adapter.out.persistence.projection.PlayerNameProjection(p.name)
        FROM PlayerEntity p
        WHERE p.id = :id
        """)
Optional<PlayerNameProjection> findNameById(UUID id);
```
