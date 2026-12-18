# Recall 인수 테스트

[실제 코드 발췌와 출처](SOURCES.md)를 기준으로 지침이 필요한 파일을 검색 결과에 포함하는지 확인합니다. 코드가 지침을 위반하는지는 판정하지 않습니다. 원본의 다른 구문이나 라이선스 주석이 매칭을 대신하지 않도록 검증할 선언이나 메서드 단위로 분리했습니다.

| 검증 대상 | 필수 매칭 | 금지 매칭 |
| --- | --- | --- |
| UUID 키 매핑 | MasterServer의 UUID 엔티티와 Spring Data JPA의 직접 할당 키 | UUID 필드만 있는 코드와 UUID가 없는 복합 키 |
| JPA 변경 쿼리 | MasterServer의 upsert와 Spring Data의 보안 컨텍스트 갱신 | 선언된 쿼리 없이 메서드 이름으로 조회하는 저장소 |
| Spring 웹 인자 바인딩 | 스테이지 경로 변수와 PetClinic의 소유자 조회 | URL 매핑만 있는 선언 |
| Guidebook 트랜잭션 | 트랜잭션 인터셉터와 지침 제공 유스케이스 | 시간 측정 함수와 검색 엔드포인트 |

정규식이 있는 운영 지침마다 필수 매칭과 금지 매칭을 각각 한 건 이상 등록합니다. 정규식이 없는 `match.any: []` 지침은 검색 대상에서 빠지며, 정규식을 추가하면 해당 지침의 계약도 필요합니다. 등록한 사례가 모두 통과해도 미등록 코드의 검색 품질까지 보장하지 않습니다.

## 개발자와 코딩 에이전트의 시나리오

`Developer`가 독립된 임시 프로젝트에 예제 파일을 복사하면 `CodingAgent`가 해당 파일을 검토합니다. 예를 들어 UUID 키 지침의 필수 매칭 사례는 다음과 같습니다.

```kotlin
val change = developer.changes(path)
val received = agent.review(change)
received shouldContain "map-jpa-uuid-keys-java"
```

금지 매칭은 `shouldNotContain`으로 검사합니다. 다른 지침이 함께 검색되어도 판정에 영향을 주지 않습니다.

같은 시나리오를 두 가지 `RecallDriver`로 실행합니다. 정규식은 코드 내용만 검사하고, 파일 변경 검색은 운영 검색 유스케이스에 한 파일씩 전달합니다. 운영 지침은 한 번 읽어 공유하고 저장소 식별자는 JSON에서 가져옵니다. 각 시나리오가 끝나면 임시 프로젝트를 삭제합니다.

## 사례 추가

1. `sources/` 아래에 UTF-8 코드 파일을 추가합니다. 파일 확장자로 검색 언어를 결정합니다.
2. [출처 목록](SOURCES.md)에 원본 커밋, 파일, 행 범위와 필요한 저작권 고지를 기록합니다.
3. `expectations/` 아래에 JSON을 추가하거나 기존 계약을 수정합니다. 여러 지침에서 같은 파일을 사용할 수 있습니다.

```json
{
  "guidelineId": "split-flag-selected-behavior-into-functions-java",
  "mustMatch": ["MasterServer/BusinessException.java"],
  "mustNotMatch": ["MasterServer/InstanceIdAccessor.java"]
}
```

두 배열에 `sources/` 기준 상대 경로를 씁니다. 한쪽은 빈 배열이어도 됩니다.
목록에 없는 파일은 판정하지 않습니다. 존재하지 않는 지침이나 파일, 양쪽에 등록한 경로, 잘못된 JSON은 설정 오류입니다.

각 파일에 대해 운영 지침의 정규식과 `file_changed` 검색 결과를 각각 검증합니다.
검색에는 언어와 저장소 범위도 적용합니다. JSON의 `repository`는 코드를 검색할 대상 저장소입니다. 예를 들어 PetClinic 코드를 MasterServer에서 작성한 경우로 검사합니다. 기본 저장소는 `Jeong-Rae/MasterServer`입니다.
다른 저장소를 검증하려면 JSON에 `"repository": "소유자/저장소"`를 추가합니다.
두 검사에서 기대하는 결과가 같은 사례를 등록합니다. 파일 안에서 일부 구문만 누락되는 문제는 구문별 파일로 분리해 검증합니다.

저장소 루트에서 다음 명령을 실행합니다.

```sh
cd tools/agent-guidebook
./gradlew test --tests 'com.springkit.agentguidebook.search.Recall*'
```
