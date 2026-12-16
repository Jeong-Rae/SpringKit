# JPA 매핑 기본값 활용하기

## 작성 지침

기본값으로 같은 결과를 얻을 수 있는 어노테이션 속성은 생략합니다. 조회 동작과 DB 제약이 같은지 확인합니다.

## Do Not 예시

```java
@OneToMany(mappedBy = "order", fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
private List<OrderLine> lines = new ArrayList<>();
```

## Do 예시

```java
@OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
private List<OrderLine> lines = new ArrayList<>();
```
