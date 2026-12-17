# Recall 인수 테스트

1. `sources/` 아래에 UTF-8 코드 파일을 추가합니다. 파일 확장자로 검색 언어를 결정합니다.
2. `expectations/` 아래에 JSON을 추가하거나 기존 계약을 수정합니다. 여러 지침에서 같은 파일을 사용할 수 있습니다.

```json
{
  "guidelineId": "split-flag-selected-behavior-into-functions-java",
  "mustMatch": ["java/OrderSubmission.java"],
  "mustNotMatch": ["java/OrderId.java"]
}
```

두 배열에 `sources/` 기준 상대 경로를 씁니다. 한쪽은 빈 배열이어도 됩니다.
목록에 없는 파일은 판정하지 않습니다. 존재하지 않는 지침이나 파일, 양쪽에 등록한 경로, 잘못된 JSON은 설정 오류입니다.

각 파일에 대해 운영 지침의 정규식과 `file_changed` 검색 결과를 각각 검증합니다.
검색에는 언어와 저장소 범위도 적용합니다. 기본 저장소는 `Jeong-Rae/MasterServer`입니다.
다른 저장소를 검증하려면 JSON에 `"repository": "소유자/저장소"`를 추가합니다.
두 검사에서 기대하는 결과가 같은 사례를 등록합니다. 파일 안에서 일부 구문만 누락되는 문제는 구문별 파일로 분리해 검증합니다.

저장소 루트에서 다음 명령을 실행합니다.

```sh
cd agent-guidebook
./gradlew test --tests 'com.springkit.agentguidebook.search.Recall*'
```
