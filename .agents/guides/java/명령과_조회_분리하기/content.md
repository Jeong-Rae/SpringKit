# 명령과 조회 분리하기

호출자가 객체의 공개 함수만 보고 상태를 변경하는 동작과 조회하는 동작을 구분할 수 있게 합니다.

## 작성 지침

첫째, 객체의 공개 함수는 상태를 변경하는 명령과 상태를 조회하는 함수로 분리합니다. 상태 변경과 조회를 하나의 공개 함수에 결합하지 않습니다.

둘째, 조회 함수는 호출자가 관찰할 수 있는 상태를 변경하지 않습니다. 조회를 위해 호출한 함수가 객체나 협력 객체의 상태를 바꾸지 않도록 합니다.

셋째, 명령 함수의 이름에는 상태를 변경하는 동작을 드러냅니다. 호출자가 내부 구현을 읽지 않아도 어떤 변경을 요청하는지 알 수 있어야 합니다.

## Do Not 예시

```java
public int increasePoint(int amount) { this.point += amount; return this.point; }
```

## Do 예시

```java
public void increasePoint(int amount) { this.point += amount; }
public int point() { return point; }
```
