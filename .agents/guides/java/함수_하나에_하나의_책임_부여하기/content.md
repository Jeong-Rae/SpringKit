# 하나의 함수는 하나의 동작만 수행합니다

함수는 이름으로 표현한 하나의 작업을 수행해야 합니다.

함수 안에서는 그 작업보다 한 단계 아래에 있는 세부 작업만 다룹니다. 서로 다른 책임이나 지나치게 낮은 수준의 구현이 함께 나타나면 별도 함수로 분리합니다.

## Do Not 예시

```java
void placeBuyOrder(BuyOrder order) {
    if (order.quantity() <= 0) { ... }
    if (!market.isOpen()) { ... }

    long amount = order.price() * order.quantity();
    account.reserve(amount); // Do Not: 주문 흐름에서 금액 계산과 예약의 세부 구현까지 수행

    var request = new OrderRequest(order.symbol(), order.quantity(), order.price());
    orderGateway.submit(request); // Do Not: 전송 요청 구성까지 같은 메서드에서 처리
}
```

## Do 예시

```java
void placeBuyOrder(BuyOrder order) {
    validateOrder(order); // Do: 주문 실행보다 한 단계 아래의 작업만 배치
    reserveOrderAmount(order);
    submitOrder(order); // Do: 요청 구성과 전송의 세부 구현은 해당 메서드에서 담당
}
```
