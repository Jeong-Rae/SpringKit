# JPA Cascade 범위 제한하기

## 작성 지침

`cascade`는 연관 엔티티에도 실행해야 하는 작업만 지정합니다. 예를 들어 주문을 처음 저장할 때 주문 항목을 함께 저장하는 동작만 필요하다면 `PERSIST`를 지정합니다. 연관 엔티티의 생명주기가 같은지 확인합니다.

## Do Not 예시

```java
@OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
private List<OrderLine> lines = new ArrayList<>();
```

## Do 예시

```java
@OneToMany(mappedBy = "order", cascade = CascadeType.PERSIST)
private List<OrderLine> lines = new ArrayList<>();
```
