package com.springkit.agentguidebook.search

import com.springkit.agentguidebook.search.filesystem.GuidelineReader
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.datatest.withScenarios
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path

class JavaGuidelineMatchTest :
    FeatureSpec({
      val root =
          generateSequence(Path.of("").toAbsolutePath()) { it.parent }
              .map { it.resolve(".agents/guides") }
              .first { Files.isDirectory(it) }
      val javaGuidelines = GuidelineReader().read(root).filter { it.scope.languages == listOf("java") }
      val scenarios =
          mapOf(
              "make-missing-and-failure-states-explicit-java" to
                  listOf(
                      "return null;",
                      "OptionalInt.empty();",
                      "@Nullable String name()",
                      "return -1;",
                      "return \"\";",
                      "repository.find().orElseThrow();",
                  ),
              "preserve-object-responsibility-and-collaboration-boundaries-java" to
                  listOf(
                      "account.cashBalance().canReserve(amount);",
                      "var balance = account.cashBalance();",
                      "account.getBalance();",
                      "account.amount",
                      "class Account {}",
                      "@lombok.Getter",
                  ),
              "name-implementations-by-role-and-approach-java" to
                  listOf(
                      "class JpaRepository implements Repository {}",
                      "class Child extends Parent {}",
                      "interface IPaymentService {}",
                      "class PaymentRepositoryImpl {}",
                      "record AccountId(long value) {}",
                      "enum Status {}",
                  ),
              "maintain-consistent-abstraction-level-java" to
                  listOf(
                      "account.reserve(order.price() * order.quantity());",
                      "orders.stream().map(Order::amount).toList();",
                      "for (var order : orders) {}",
                      "void submit() {}",
                      "players.forEach(player -> player.receive(deck.draw()));",
                  ),
              "separate-commands-and-queries-java" to
                  listOf(
                      "public int increasePoint(int amount) { this.point += amount; return this.point; }",
                      "long cancelledQuantity() { cancel(); return quantity; }",
                      "this.point++;",
                      "account.reserve(amount);",
                      "public void cancel() {}",
                  ),
              "use-unchecked-exceptions-java" to
                  listOf(
                      "void load() throws CustomCheckedFailure {}",
                      "class CustomCheckedFailure extends Exception {}",
                      "throw new CustomCheckedFailure();",
                      "catch (CustomCheckedFailure e) {}",
                      "class LoadException extends RuntimeException {}",
                      "@lombok.SneakyThrows",
                  ),
              "avoid-repeating-context-in-names-java" to
                  listOf(
                      "package commission;",
                      "record Order(int orderQuantity) {}",
                      "class Account { long accountBalance; }",
                      "void closeAccount() {}",
                      "class Rate {}",
                  ),
              "order-code-from-high-level-flow-to-details-java" to
                  listOf(
                      "private void calculate() {}",
                      "public void submit() {}",
                      "@Override\npublic List<Order> openOrders(AccountId id) {}",
                      "private void calculate() {}\nprivate void debit() {}",
                      "interface Repository {}",
                  ),
              "separate-concepts-with-blank-lines-java" to
                  listOf(
                      "var commission = calculateCommission(trade);\n\nvar charge = new CommissionCharge(trade.id(), commission);",
                      "account.chargeCommission(charge);\neventPublisher.publish(event);",
                      "if (valid) {\n    prepare();\n}\nsubmit();",
                  ),
              "handle-failure-conditions-and-constraints-first-java" to
                  listOf(
                      "if (valid) { submit(); } else { throw new InvalidOrderException(); }",
                      "if (!market.isOpen()) { throw new MarketClosedException(); }",
                      "return Quantity.ZERO;",
                      "Objects.requireNonNull(input);",
                      "assert valid;",
                  ),
              "separate-exception-handling-functions-java" to
                  listOf(
                      "catch (IOException e) { retry(); save(); }",
                      "@ExceptionHandler",
                      "void reportCommissionCalculationFailure(Trade trade) {}",
                      "finally { close(); }",
                      "throw new CustomCheckedFailure();",
                  ),
              "abstract-dependency-boundaries-and-confirmed-extension-points-java" to
                  listOf(
                      "interface OrderRepository {}",
                      "abstract class Order {}",
                      "class JpaOrderRepository implements OrderRepository {}",
                      "class Child extends Parent {}",
                      "sealed interface Policy permits A, B {}",
                      "non-sealed class Child extends Parent {}",
                      "@Override",
                  ),
              "include-business-meaning-in-names-java" to
                  listOf(
                      "public void process(Order order) {}",
                      "buyOrder.process();",
                      "void hold(Account account) {}",
                      "public void cancelOrder(Order order) {}",
                      "record Order(int quantity) {}",
                      "class Account {}",
                  ),
              "limit-nested-conditionals-and-structure-branches-java" to
                  listOf(
                      "if (a) { if (b) { if (c) {} } }",
                      "if (a) {} else if (b) {} else if (c) {}",
                      "switch (status) { case OPEN -> submit(); }",
                      "var result = a ? b : c;",
                      "if\n(valid) {}",
                  ),
              "name-condition-intent-java" to
                  listOf(
                      "if (quantity > 0 && balance >= amount) {}",
                      "if (orders.stream().anyMatch(Order::isFilled)) {}",
                      "if (isValid && hasPermission) {}",
                      "while (ready) {}",
                      "var value = ready ? a : b;",
                      "orders.stream().filter(Order::isFilled);",
                  ),
              "split-flag-selected-behavior-into-functions-java" to
                  listOf(
                      "void submit(Order order, boolean market) {}",
                      "void submit(Boolean market) {}",
                      "submit(order, true);",
                      "submit(order, Boolean.FALSE);",
                      "record StatementConsent(boolean consented) {}",
                  ),
              "make-function-inputs-and-options-explicit-java" to
                  listOf(
                      "send(user.id(), user.email(), user.name());",
                      "send(user, notification);",
                      "new NotificationDelivery(sender, repository, tracker);",
                      "send(recipient, notification, false, null);",
                      "record Order(int quantity) {}",
                  ),
              "one-function-one-responsibility-java" to
                  listOf(
                      "void createAndPublish() {}",
                      "void startRound() {}",
                      "players.forEach(player -> player.receive(deck.draw()));",
                      "for (var player : players) {}",
                      "orders.stream().map(Order::amount).toList();",
                  ),
              "define-exceptions-from-callers-perspective-java" to
                  listOf(
                      "throw new QuoteException(\"RETRY\");",
                      "class RetryableQuoteException extends RuntimeException {}",
                      "catch (FirstException | SecondException e) {}",
                      "exception.getMessage();",
                      "void load() throws CustomCheckedFailure {}",
                  ),
          )

      feature("Java 지침 검색 재현율") {
        scenario("모든 Java 지침에 하나의 정규식과 관련 구문 검증 사례가 있습니다.") {
          javaGuidelines.map { it.id.value }.toSet() shouldBe scenarios.keys
          javaGuidelines.all { it.match.patterns.size == 1 } shouldBe true
        }

        withScenarios(nameFn = { it.key }, scenarios.entries.toList()) { (id, snippets) ->
          val guideline = javaGuidelines.single { it.id.value == id }

          snippets.forEach { snippet ->
            withClue("$id: $snippet") {
              guideline.matches(snippet) shouldBe true
            }
          }
        }

        scenario("모든 Java Do Not 예제는 해당 지침을 검색합니다.") {
          javaGuidelines.forEach { guideline ->
            val examples = doNotExamples(guideline.content)
            withClue(guideline.id.value) {
              examples.isNotEmpty() shouldBe true
            }
            examples.forEach { example ->
              withClue("${guideline.id.value}: $example") {
                guideline.matches(example) shouldBe true
              }
            }
          }
        }
      }
    })

private fun doNotExamples(markdown: String): List<String> {
  val examples = mutableListOf<String>()
  var isDoNotSection = false
  var inJavaBlock = false
  val code = StringBuilder()

  for (line in markdown.lines()) {
    if (inJavaBlock) {
      if (line.trim() == "```") {
        if (isDoNotSection) examples.add(code.toString())
        code.clear()
        inJavaBlock = false
      } else {
        code.appendLine(line)
      }
      continue
    }

    if (line.startsWith("#")) {
      isDoNotSection = line.contains("Do Not 예시")
    } else if (line.trim() == "```java") {
      inJavaBlock = true
    }
  }

  return examples
}
