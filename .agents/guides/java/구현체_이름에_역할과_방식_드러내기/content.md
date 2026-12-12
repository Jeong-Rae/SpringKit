# 구현체 이름에 역할과 방식 드러내기

인터페이스와 구현체에 이름을 붙일 때는 각각의 역할과 실제 동작을 드러냅니다.

## 작성 지침

인터페이스에는 맡은 역할을, 구현체에는 실제 구현 방식이나 더 좁은 역할을 이름으로 표현합니다. 클래스를 상속할 때도 같은 기준을 적용합니다. 인터페이스임을 나타내는 `I`와 구현체임을 나타내는 `Impl`은 붙이지 않습니다.

## Do Not 예시

```java
interface IStockOrderRepository { ... } // Do Not: I는 인터페이스라는 사실만 표시

class StockOrderRepositoryImpl implements StockOrderRepository { ... } // Do Not: 저장 방식을 알 수 없음
class CommissionPolicyImpl implements CommissionPolicy { ... } // Do Not: 수수료 정책의 종류를 알 수 없음
class OrderNotificationSenderImpl implements OrderNotificationSender { ... } // Do Not: 전송 채널이 드러나지 않음
class BuyOrderHandlerImpl extends OrderHandler { ... } // Do Not: 상속한 역할만 반복
```

## Do 예시

```java
interface StockOrderRepository { ... } // Do: 주문 저장소라는 역할을 표시

class JpaStockOrderRepository implements StockOrderRepository { ... } // Do: JPA 저장 방식
class InMemoryStockOrderRepository implements StockOrderRepository { ... } // Do: 메모리 저장 방식

class DomesticStockCommissionPolicy implements CommissionPolicy { ... } // Do: 국내주식 수수료 정책
class OverseasStockCommissionPolicy implements CommissionPolicy { ... } // Do: 해외주식 수수료 정책

class EmailOrderNotificationSender implements OrderNotificationSender { ... } // Do: 이메일 전송 채널
class PushOrderNotificationSender implements OrderNotificationSender { ... } // Do: 푸시 전송 채널

class MarketBuyOrderHandler extends OrderHandler { ... } // Do: 시장가 매수 주문 처리 역할
```
