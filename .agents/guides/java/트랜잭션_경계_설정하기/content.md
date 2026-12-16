# 트랜잭션 경계 설정하기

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
