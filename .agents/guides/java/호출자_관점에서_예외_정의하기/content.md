# 예외는 호출자의 시선에서

호출자가 예외를 받았을 때 어떻게 대응해야 하는지 판단할 수 있도록 예외를 구분합니다.

## 작성 지침

첫째, 피호출자가 던지는 예외는 호출자의 대응 방법을 기준으로 나눕니다. 호출자 기준이란 해당 예외를 받았을 때 무엇을 해야 하는지를 뜻합니다. 같은 요청을 다시 시도할 수 있는지, 입력이나 상태를 변경해야 하는지, 현재 작업을 중단해야 하는지를 구분합니다.

둘째, 예외 타입과 이름에는 호출자가 판단할 수 있는 실패의 의미를 드러냅니다. 발생한 기술이나 위치만으로 예외를 구분하지 않습니다. 대응이 다른 실패를 하나의 예외로 묶어 호출자가 메시지나 내부 원인을 해석하게 하지 않습니다. 호출자도 서로 다른 대응이 필요한 예외를 묶어 같은 방식으로 처리하지 않습니다.

셋째, 하위 계층의 예외가 호출자의 대응 방법을 설명하지 못한다면 공개하는 함수의 계약에 맞는 예외로 변환합니다. 호출자가 피호출자의 내부 구현이나 외부 라이브러리의 예외 규칙을 알아야만 대응할 수 없도록 합니다.

## Do Not 예시

```java
class HttpException extends RuntimeException { ... } // Do Not: 통신 기술만 표현하고 호출자의 대응 의미 누락

Quote currentQuote(String symbol) {
    try {
        return quoteClient.current(symbol);
    } catch (SocketTimeoutException exception) {
        throw new HttpException(exception); // Do Not: 시세 조회를 재시도할 수 있는지 드러나지 않음
    } catch (InvalidSymbolFormatException exception) {
        throw new HttpException(exception); // Do Not: 재입력이 필요한 실패도 같은 예외로 전달
    } catch (QuoteAccessDeniedException exception) {
        throw new HttpException(exception); // Do Not: 권한 확보가 필요한 실패도 같은 예외로 전달
    }
}
```

```java
class QuoteException extends RuntimeException { ... }

Quote currentQuote(String symbol) {
    try {
        return quoteClient.current(symbol);
    } catch (SocketTimeoutException exception) {
        throw new QuoteException("RETRY", exception); // Do Not: 재시도 여부를 문자열 규약으로 전달
    } catch (InvalidSymbolFormatException exception) {
        throw new QuoteException("INVALID_SYMBOL", exception);
    }
}

try {
    currentQuote(symbol);
} catch (QuoteException exception) {
    handleQuoteFailure(exception);
    if ("RETRY".equals(exception.getMessage())) { // Do Not: 호출자가 메시지 규약을 해석해야 대응 가능
        quoteRetryQueue.add(symbol);
    }
}
```

```java
try {
    currentQuote(symbol);
} catch (RetryableQuoteException | InvalidSymbolInputException | QuotePermissionRequiredException exception) { // Do Not: 서로 다른 대응이 필요한 예외를 묶음
    handleQuoteFailure(exception);
    quoteRetryQueue.add(symbol); // Do Not: 잘못된 입력과 권한 부족도 그대로 재시도
}
```

## Do 예시

```java
class RetryableQuoteException extends RuntimeException { ... } // Do: 재시도 가능성을 예외 타입으로 표현
class InvalidSymbolInputException extends RuntimeException { ... } // Do: 사용자 재입력이 필요한 실패 구분
class QuotePermissionRequiredException extends RuntimeException { ... } // Do: 조회 권한 확보가 필요한 실패 구분

Quote currentQuote(String symbol) {
    try {
        return quoteClient.current(symbol);
    } catch (SocketTimeoutException exception) {
        throw new RetryableQuoteException(exception); // Do: 재시도 가능한 실패로 전달
    } catch (InvalidSymbolFormatException exception) {
        throw new InvalidSymbolInputException(exception); // Do: 잘못 입력한 종목 코드의 재입력 필요
    } catch (QuoteAccessDeniedException exception) {
        throw new QuotePermissionRequiredException(exception); // Do: 권한 확보가 필요한 실패로 전달
    }
}
```

```java
try {
    currentQuote(symbol);
} catch (RetryableQuoteException exception) { // Do: 예외 타입만으로 재시도 가능 판단
    handleRetryableQuoteFailure(exception);
} catch (InvalidSymbolInputException exception) { // Do: 사용자 재입력 필요 판단
    handleInvalidSymbolInputFailure(exception);
} catch (QuotePermissionRequiredException exception) { // Do: 조회 권한 확보 필요 판단
    handleQuotePermissionRequiredFailure(exception);
}
```
