# Javadoc 작성 기준

1. 첫 문장에 메서드의 정상 동작을 [글쓰기 기준](../../../skills/writing-guide/references/document-style.md)에 따라 간결하게 설명합니다. 정상 반환값의 의미는 기본 설명에 담습니다.
2. 호출자가 구분해야 하는 반환 조건이나 예외가 있으면 빈 줄 뒤에 제목 없이 `<ul>` 목록을 둡니다. 해당 조건이 없으면 기본 설명만 작성합니다.
3. 각 항목은 `{@code return 값:}` 또는 `{@code throw 예외타입:}`으로 시작합니다. 같은 값이나 예외라도 발생 조건마다 항목을 나눕니다.
4. 조건은 주체와 판단 기준을 알 수 있는 명사형 문장으로 적습니다. 해당 ID의 인스턴스 기록 없음, 저장된 상태가 기대 상태와 다름처럼 씁니다.

## Do Not 예시

```java
/**
 * 인스턴스를 찾습니다.
 *
 * 찾을 수 없으면 실패합니다.
 */
Optional<VirtualWorkspaceInstance> findById(UUID instanceId);
```

## Do 예시

```java
/**
 * 인스턴스와 생성 요청 이벤트를 한 트랜잭션에서 저장합니다.
 *
 * <ul>
 *   <li>{@code return false:} 해당 플레이어/스테이지에서 리소스를 점유 중인 인스턴스 있음</li>
 *   <li>{@code return false:} 같은 리소스 이름을 점유 중인 인스턴스 있음</li>
 * </ul>
 */
boolean tryReserve(VirtualWorkspaceInstance.Reservation reservation);

/**
 * 인스턴스를 ID로 조회합니다.
 *
 * <ul>
 *   <li>{@code return Optional.empty():} 해당 ID의 인스턴스 기록 없음</li>
 * </ul>
 */
Optional<VirtualWorkspaceInstance> findById(UUID instanceId);

/**
 * 인스턴스 제거를 확정합니다.
 *
 * <ul>
 *   <li>{@code throw IllegalStateException:} 인스턴스가 제거 중인 상태가 아님</li>
 *   <li>{@code throw IllegalStateException:} 인스턴스의 준비가 끝나지 않음</li>
 * </ul>
 */
void confirmRemoval(Instant confirmedAt);
```
