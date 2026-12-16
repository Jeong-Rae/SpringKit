# JPA 복합키를 엔티티 내부에 선언하기

## 작성 지침

여러 속성에 `@Id`를 선언하는 JPA 엔티티의 복합 기본키 타입은 해당 엔티티 내부에 `public static` 중첩 클래스로 선언하고 `@IdClass(EntityType.Key.class)`로 지정합니다. 복합키 타입은 해당 엔티티의 영속성 매핑 책임에 속합니다.

기본키 속성의 이름과 타입은 JPA의 `@IdClass` 매핑 규칙에 맞춥니다. 일반 클래스에는 기본 생성자와 DB 기본키의 값 동등성에 부합하는 `equals`, `hashCode`를 구현합니다. 사용 중인 JPA 버전과 구현체에서 지원하면 암묵적으로 static인 중첩 record를 사용할 수 있습니다.

참고: [Jakarta Persistence IdClass](https://jakarta.ee/specifications/persistence/3.2/apidocs/jakarta.persistence/jakarta/persistence/IdClass.html)

## Do Not 예시

다음 예시는 record 기본키를 지원하는 Jakarta Persistence 3.2 환경을 기준으로 합니다.

```java
@Entity
@IdClass(MembershipKey.class)
public class MembershipEntity {
    @Id
    private UUID teamId;

    @Id
    private UUID playerId;
}

// MembershipKey.java
public record MembershipKey(UUID teamId, UUID playerId) implements Serializable {}
```

## Do 예시

```java
@Entity
@IdClass(MembershipEntity.Key.class)
public class MembershipEntity {
    @Id
    private UUID teamId;

    @Id
    private UUID playerId;

    public record Key(UUID teamId, UUID playerId) implements Serializable {}
}
```

record 기본키를 지원하지 않는 환경에서는 일반 static 중첩 클래스를 사용합니다.

```java
@Entity
@IdClass(MembershipEntity.Key.class)
public class MembershipEntity {
    @Id
    private UUID teamId;

    @Id
    private UUID playerId;

    public static class Key implements Serializable {
        private UUID teamId;
        private UUID playerId;

        public Key() {}

        public Key(UUID teamId, UUID playerId) {
            this.teamId = teamId;
            this.playerId = playerId;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key
                && Objects.equals(teamId, key.teamId)
                && Objects.equals(playerId, key.playerId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(teamId, playerId);
        }
    }
}
```
