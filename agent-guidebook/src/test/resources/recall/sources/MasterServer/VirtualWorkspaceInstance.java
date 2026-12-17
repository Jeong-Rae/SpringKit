/**
 * 접속 환경이 준비된 인스턴스를 활성 상태로 전환하고 준비 완료 이벤트를 반환합니다.
 *
 * <ul>
 *   <li>{@code throw IllegalStateException:} 인스턴스가 생성 중인 상태가 아님</li>
 * </ul>
 */
public InstanceEvent confirmReady(Instant confirmedAt) {
    if (status != InstanceStatus.CREATING) {
        throw new IllegalStateException("생성 중인 인스턴스의 준비만 완료할 수 있습니다: " + status);
    }

    advanceTo(InstanceStatus.ACTIVE, confirmedAt);
    provisionedAt = confirmedAt;
    return new InstanceEvent(id, InstanceEvent.Type.PROVISIONED, confirmedAt);
}
