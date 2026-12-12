# Unchecked 예외 사용하기

예외 선언을 중간 계층에 반복하지 않고, 필요한 계층에서 실패를 처리합니다.

## 작성 지침

첫째, 애플리케이션에서 정의하는 예외는 `RuntimeException`을 상속합니다. Java에서는 checked 예외의 처리 또는 선언이 강제되므로 애플리케이션 경계에서 unchecked 예외로 변환합니다.

둘째, 외부 라이브러리의 checked 예외는 필요한 경계에서 애플리케이션의 unchecked 예외로 변환합니다. 원인은 내부에서 해석하거나 기록하고, 호출자에게는 자체 예외만 전달합니다. 이미 계약에 맞는 예외를 다시 감싸지 않습니다.

셋째, unchecked 예외도 대응이 필요한 계층에서 처리합니다. 처리나 선언이 강제되지 않는다는 이유로 실패를 무시하지 않습니다.

## Do Not 예시

```java
class CommissionUnavailableException extends Exception { ... } // Do Not: checked 예외 계층 사용
```

```java
Commission loadCommission(TradeId tradeId) throws IOException {
    return commissionFile.read(tradeId); // Do Not: 외부 라이브러리의 IOException을 그대로 전파
}
```

## Do 예시

```java
class CommissionUnavailableException extends RuntimeException { ... } // Do: unchecked 예외 계층 사용
```

```java
Commission loadCommission(TradeId tradeId) {
    try {
        return commissionFile.read(tradeId);
    } catch (IOException exception) {
        logger.warn("수수료 조회 실패: 거래 {}", tradeId, exception);
        throw new CommissionUnavailableException(exception); // Do: 자체 unchecked 예외로 변환
    }
}
```
