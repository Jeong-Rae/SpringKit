# 상위 맥락을 이름에 반복하지 않기

주변 코드에서 알 수 있는 정보를 덜어 이름을 간결하게 유지합니다.

## 작성 지침

첫째, 패키지나 모듈에서 드러나는 맥락을 클래스 이름에 반복하지 않습니다. 클래스나 객체에서 드러나는 맥락도 속성이나 함수 이름에 반복하지 않습니다.

둘째, 중복 여부는 이름을 읽는 위치에서 판단합니다. 반복한 표현을 생략해도 상위 맥락과 함께 읽으면 의미가 분명해야 합니다.

## Do Not 예시

```java
package commission;

class CommissionRate { ... } // Do Not: 패키지의 수수료 맥락 반복
class CommissionPolicy { ... } // Do Not: 패키지의 수수료 맥락 반복
```

```java
record Order(
    int orderQuantity, // Do Not: Order의 주문 맥락 반복
    long orderPrice // Do Not: Order의 주문 맥락 반복
) {}

order.orderQuantity();
order.orderPrice();
```

```java
class Account {
    long accountBalance() { ... } // Do Not: Account의 계좌 맥락 반복
    void closeAccount() { ... }
}

account.accountBalance();
account.closeAccount();
```

## Do 예시

```java
package commission;

class Rate { ... } // Do: 패키지에 있는 수수료 표현 생략
class Policy { ... }
```

```java
record Order(
    int quantity, // Do: Order에 있는 주문 표현 생략
    long price
) {}

order.quantity(); // Do: order로 주문 수량의 의미 전달
order.price();
```

```java
class Account {
    long balance() { ... } // Do: Account에 있는 계좌 표현 생략
    void close() { ... }
}

account.balance(); // Do: account로 계좌 잔액의 의미 전달
account.close();
```
