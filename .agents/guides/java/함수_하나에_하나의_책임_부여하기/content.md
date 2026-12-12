하나의 함수는 하나의 동작만 수행합니다

함수는 이름으로 표현한 하나의 작업을 수행해야 합니다.

함수 안에서는 그 작업보다 한 단계 아래에 있는 세부 작업만 다룹니다. 서로 다른 책임이나 지나치게 낮은 수준의 구현이 함께 나타나면 별도 함수로 분리합니다.

## Do Not 예시

```java
void createAndPublish() {}
```

## Do 예시

```java
void startRound() {
    prepareDeck();
    dealInitialCards();
    openPlayerTurn();
}
```
