# PR 작성 규칙 연구 기록

이 문서는 `pr-authoring` Skill에서 실행 지침과 연구 이력을 분리하여 보존한 문서입니다. 여기에 열거한 과거 PR은 규칙 개발 시 참고한 사례이며, 범용 Skill의 작성 기본값이나 자동 판정 근거는 아닙니다.

# 근거 자료와 적용 범위

## 공식 지침

- [Google Engineering Practices: Writing good CL descriptions](https://google.github.io/eng-practices/review/developer/cl-descriptions.html): 무엇을 변경하고 왜 변경하는지, 코드만 읽어도 알 수 없는 맥락을 남기도록 권장합니다.
- [GitHub Docs: Helping others review your changes](https://docs.github.com/en/pull-requests/concepts/helping-others-review-your-changes): 문제/접근 방식/결과, 집중 검토할 부분을 전달하도록 안내합니다.
- [GitHub Docs: Organizing information with tables](https://docs.github.com/en/get-started/writing-on-github/working-with-advanced-formatting/organizing-information-with-tables): PR 본문에서 Markdown 표를 사용할 수 있습니다.
- [GitHub Docs: Creating diagrams](https://docs.github.com/en/get-started/writing-on-github/working-with-advanced-formatting/creating-diagrams): PR Markdown에서 Mermaid 다이어그램을 렌더링할 수 있습니다.
- [GitHub Docs: Style guide, Tables](https://docs.github.com/en/contributing/style-guide-and-content-model/style-guide): 표는 비교하거나 여러 속성을 설명할 때 유리하며 단순 목록을 표로 만들지 말도록 안내합니다. 이는 GitHub Docs 자체의 스타일 가이드로, 모든 PR에 강제되는 규칙은 아닙니다.

## 한국어 문장 작성 참고

- [SpringKit Writing Guide](https://github.com/Jeong-Rae/SpringKit/tree/develop/.agents/skills/writing-guide): 주어와 서술어, 조사, 문장 순서, 용어 표기를 점검할 때 따릅니다.
- [im-not-ai](https://github.com/epoko77-ai/im-not-ai): 번역투, 긴 명사 나열, 중복 수식과 기계적인 표현을 줄일 때 참고합니다. 의미, 서법, 고유명사와 기술 용어는 보존합니다.

## 스킬 자체 판단 규칙

- 복잡한 책임/계약 변화가 하나의 문단에 섞이면 서브헤딩으로 분리합니다.
- 전후 비교는 표, 복잡한 협력/호출 흐름은 다이어그램을 우선 검토합니다.
- 중요한 호환성/데이터 영향은 상세 기술 설명 앞에서 알립니다.
- 자료의 정확성을 별도로 검사하고, 불확실한 내용을 시각 자료로 확정하지 않습니다.
- 중요한 정보나 위험을 빠뜨렸거나 검증을 잘못 설명했다면 점수가 높아도 수정해야 합니다.

이 규칙은 위 공식 자료와 SpringKit PR #18, #27, #38, #42의 검토 경험을 바탕으로 만든 **이 Skill의 작성 기준**입니다. 모든 프로젝트에 적용되는 공식 점수처럼 설명하지 않습니다.