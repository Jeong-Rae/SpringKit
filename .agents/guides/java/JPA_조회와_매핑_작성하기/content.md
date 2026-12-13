# Java JPA 사용 규칙

기본값이나 자동 해석으로 같은 동작이 보장되면 선언을 간소화합니다. 조회/갱신 동작, 연관 엔티티의 생명주기, DB 제약이 같은지 확인합니다.

## 저장소 메서드와 쿼리

### 작성 지침

Spring Data JPA의 기본 메서드나 메서드 이름으로 같은 조회를 구현할 수 있으면 `@Query`를 생략합니다. 중첩 속성의 경로가 모호하지 않으면 이름에 `_`를 생략합니다. 예를 들어 `PlayerAuthenticationEntity`에 직접 선언한 `playerId` 속성이 없으면 `findByPlayerId`는 `player.id`로 해석됩니다. [Spring Data JPA 속성 경로 규칙](https://docs.spring.io/spring-data/jpa/reference/repositories/query-methods-details.html#repositories.query-methods.query-property-expressions)

SQL/JPQL의 `SELECT`, `FROM`, `WHERE`, `JOIN`, `AND` 같은 키워드는 대문자로 씁니다. 쿼리의 이름 있는 파라미터가 Java 파라미터 이름과 일치하고 컴파일 결과에 이름이 보존되면 `@Param`을 생략합니다. `@Modifying`은 `@Query`로 선언한 갱신/삭제 쿼리처럼 상태를 변경하는 쿼리에 붙입니다. [Spring Data JPA 쿼리 메서드](https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html)

### Do Not 예시

```java
// 메서드 이름으로 구현할 수 있는 조회에 JPQL을 직접 선언함
@Query("SELECT a FROM PlayerAuthenticationEntity a WHERE a.id = :id")
Optional<PlayerAuthenticationEntity> findById(Long id);

// 속성 경로가 모호하지 않은데도 밑줄로 구분함
Optional<PlayerAuthenticationEntity> findByPlayer_Id(UUID playerId);

// 파라미터 이름이 일치하는데도 @Param을 선언하고 JPQL 키워드를 소문자로 씀
@Modifying
@Query("update PlayerEntity p set p.name = :name where p.id = :id")
int updateName(@Param("id") UUID id, @Param("name") String name);
```

### Do 예시

```java
interface PlayerAuthenticationJpaRepository extends Repository<PlayerAuthenticationEntity, Long> {
    Optional<PlayerAuthenticationEntity> findById(Long id);

    Optional<PlayerAuthenticationEntity> findByPlayerId(UUID playerId);
}
```

```java
@Modifying
@Query("UPDATE PlayerEntity p SET p.name = :name WHERE p.id = :id")
int updateName(UUID id, String name);
```

## 트랜잭션

### 작성 지침

업무 작업의 트랜잭션 범위는 원칙적으로 애플리케이션/서비스 계층의 메서드에서 직접 제어합니다. 여러 저장소 호출을 하나의 작업으로 묶어야 하면 해당 서비스 메서드에 `@Transactional`을 붙입니다.

저장소 구현체에서 한 메서드가 서로 다른 쿼리를 2개 이상 실행하는 것이 보장되면 해당 메서드에 `@Transactional`을 붙입니다. 예를 들어 두 저장소를 각각 호출해 서로 다른 쿼리 결과를 조합하는 메서드가 해당합니다. 서비스에서 이미 트랜잭션을 시작했다면 그 트랜잭션에 참여하도록 합니다.

`findBy*`처럼 쿼리가 한 번만 실행되는 것이 보장되면 저장소 메서드에 별도로 `@Transactional`을 붙이지 않습니다.

### Do Not 예시

```java
// 서로 다른 조회 쿼리 두 개를 실행하는 저장소 구현 메서드에 트랜잭션이 빠짐
public CredentialCounts countCredentials(UUID playerId) {
    long localCount = localCredentialJpaRepository.countByPlayerId(playerId);
    long oauthCount = oauthCredentialJpaRepository.countByPlayerId(playerId);
    return new CredentialCounts(localCount, oauthCount);
}

// 조회 쿼리를 한 번만 실행하는 저장소 메서드에 별도 트랜잭션을 선언함
@Transactional(readOnly = true)
Optional<PlayerNameProjection> findNameById(UUID id);
```

### Do 예시

```java
// 저장소 구현체에서 두 조회를 한 트랜잭션으로 묶음
@Transactional(readOnly = true)
public CredentialCounts countCredentials(UUID playerId) {
    long localCount = localCredentialJpaRepository.countByPlayerId(playerId);
    long oauthCount = oauthCredentialJpaRepository.countByPlayerId(playerId);
    return new CredentialCounts(localCount, oauthCount);
}

// 한 번의 조회를 실행하는 JPA 저장소 메서드
Optional<PlayerNameProjection> findNameById(UUID id);
```

```java
// 애플리케이션 서비스가 이름 변경과 변경 기록 저장을 한 작업으로 묶음
@Transactional
public void renamePlayer(UUID playerId, String newName) {
    playerRepository.updateName(playerId, newName);
    playerNameHistoryRepository.recordChange(playerId, newName);
}
```

## 엔티티 매핑

### 작성 지침

기본값으로 같은 결과를 얻을 수 있는 어노테이션 속성은 생략합니다. `cascade`는 연관 엔티티에도 실행해야 하는 작업만 지정합니다. 예를 들어 주문을 처음 저장할 때 주문 항목을 함께 저장하는 동작만 필요하다면 `PERSIST`를 지정합니다.

### Do Not 예시

```java
// 기본 조회 방식을 반복하고, 저장만 필요한데도 모든 작업을 전파함
@OneToMany(mappedBy = "order", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
private List<OrderLine> lines = new ArrayList<>();
```

### Do 예시

```java
@OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
private List<OrderLine> lines = new ArrayList<>();
```

## Projection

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

## UUID 키 매핑

### 작성 지침

JPA 엔티티의 UUID 키는 `java.util.UUID`로 선언하고 Hibernate의 기본 매핑을 사용합니다. Hibernate는 MySQL에서 `BINARY(16)`, PostgreSQL에서 `uuid`를 사용합니다. [Hibernate UUID 매핑](https://docs.hibernate.org/orm/6.3/userguide/html_single/#basic-uuid)

UUID 키에는 `@JdbcTypeCode(SqlTypes.BINARY)`, `@Column(length = 16)`, `@Column(columnDefinition = "BINARY(16)")`을 생략합니다. 컬럼명이 필요하면 `@Column(name = "player_id")`처럼 이름만 지정합니다.

### Do Not 예시

```java
// Hibernate 매핑으로 정할 수 있는 UUID 저장 형식을 직접 고정함
@Id
@JdbcTypeCode(SqlTypes.BINARY)
@Column(name = "player_id", length = 16, columnDefinition = "BINARY(16)")
private UUID id;
```

### Do 예시

```java
@Id
@Column(name = "player_id")
private UUID id;
```
