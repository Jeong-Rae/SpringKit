# 플래그로 선택하는 동작을 함수로 분리하기

호출자가 함수 이름만으로 요청하는 동작을 알 수 있게 합니다.

## 작성 지침

인자 값으로 서로 다른 동작을 선택하지 않습니다. 동작마다 함수를 분리해 이름으로 의도를 드러내고, 필요한 입력과 검증을 각각 둡니다. 참/거짓인 데이터 자체를 전달하는 경우는 허용합니다.

## Do Not 예시

```java
void submit(Order order, boolean market) {}
```

## Do 예시

```java
void submitMarket(Order order) {}
void submitLimit(Order order) {}
```
