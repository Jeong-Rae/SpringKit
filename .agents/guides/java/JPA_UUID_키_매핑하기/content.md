# JPA UUID 키 매핑하기

### 작성 지침

JPA 엔티티의 UUID 키는 `java.util.UUID`로 선언하고 Hibernate의 기본 매핑을 사용합니다. Hibernate는 MySQL에서 `BINARY(16)`, PostgreSQL에서 `uuid`를 사용합니다. [Hibernate UUID 매핑](https://docs.hibernate.org/orm/6.3/userguide/html_single/#basic-uuid)

UUID 키에는 `@JdbcTypeCode(SqlTypes.BINARY)`, `@Column(length = 16)`, `@Column(columnDefinition = "BINARY(16)")`을 생략합니다. 컬럼명이 필요하면 `@Column(name = "player_id")`처럼 이름만 지정합니다.


UUID와 같이 여러 엔티티에서 공통으로 사용하는 범용 타입의 매핑 정책은 Hibernate의 전역 설정을 우선합니다. UUID 저장 형식을 변경해야 하는 경우 `hibernate.type.preferred_uuid_jdbc_type`을 사용하여 일관되게 관리합니다. 이를 통해 개별 엔티티의 매핑 선언을 간결하게 유지하고 저장 정책의 중복과 불일치를 방지합니다. [Hibernate UUID 전역 설정](https://docs.hibernate.org/orm/6.3/javadocs/org/hibernate/cfg/MappingSettings.html#PREFERRED_UUID_JDBC_TYPE)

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
