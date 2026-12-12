# 상위 맥락을 이름에 반복하지 않기

주변 코드에서 알 수 있는 정보를 덜어 이름을 간결하게 유지합니다.

## 작성 지침

첫째, 패키지나 모듈에서 드러나는 맥락을 클래스 이름에 반복하지 않습니다. 클래스나 객체에서 드러나는 맥락도 속성이나 함수 이름에 반복하지 않습니다.

둘째, 중복 여부는 이름을 읽는 위치에서 판단합니다. 반복한 표현을 생략해도 상위 맥락과 함께 읽으면 의미가 분명해야 합니다.

## Do Not 예시

```java
class Account { long accountBalance; void closeAccount() {} }
```

## Do 예시

```java
class Account { long balance; void close() {} }
```
