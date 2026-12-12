# 구현체 이름에 역할과 방식 드러내기

인터페이스와 구현체에 이름을 붙일 때는 각각의 역할과 실제 동작을 드러냅니다.

## 작성 지침

인터페이스에는 맡은 역할을, 구현체에는 실제 구현 방식이나 더 좁은 역할을 이름으로 표현합니다. 클래스를 상속할 때도 같은 기준을 적용합니다. 인터페이스임을 나타내는 `I`와 구현체임을 나타내는 `Impl`은 붙이지 않습니다.

## Do Not 예시

```java
class PaymentRepositoryImpl implements PaymentRepository {}
```

## Do 예시

```java
class JpaPaymentRepository implements PaymentRepository {}
```
