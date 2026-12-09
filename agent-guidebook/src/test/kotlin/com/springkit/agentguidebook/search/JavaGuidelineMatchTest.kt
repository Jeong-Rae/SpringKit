package com.springkit.agentguidebook.search

import com.springkit.agentguidebook.search.filesystem.GuidelineReader
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.datatest.withScenarios
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path

class JavaGuidelineMatchTest :
    FeatureSpec({
      val root =
          generateSequence(Path.of("").toAbsolutePath()) { it.parent }
              .map { it.resolve(".agents/guides") }
              .first { Files.isDirectory(it) }
      val guidelines = GuidelineReader().read(root)
      val javaGuidelines = guidelines.filter { it.scope.languages == listOf("java") }
      val scenarios =
          listOf(
                RegexScenario(
                    "make-missing-and-failure-states-explicit-java",
                    "Optional<Order> find() { return Optional.empty(); }",
                    "Order find() { return order; }",
                ),
                RegexScenario(
                    "preserve-object-responsibility-and-collaboration-boundaries-java",
                    "if (account.balance().amount() >= amount) {}",
                    "account.reserveForBuyOrder(amount);",
                ),
                RegexScenario(
                    "name-implementations-by-role-and-approach-java",
                    "class PaymentRepositoryImpl implements PaymentRepository {}",
                    "class Payment {}",
                ),
                RegexScenario(
                    "maintain-consistent-abstraction-level-java",
                    "account.reserve(price * quantity);",
                    "submitOrder(order);",
                ),
                RegexScenario(
                    "separate-commands-and-queries-java",
                    "public int increasePoint(int amount) { this.point += amount; return this.point; }",
                    "public int point() { return point; }",
                ),
                RegexScenario(
                    "use-unchecked-exceptions-java",
                    "void load() throws IOException {}",
                    "class LoadException extends RuntimeException {}",
                ),
                RegexScenario(
                    "avoid-repeating-context-in-names-java",
                    "class Account { long accountBalance; void closeAccount() {} }",
                    "class Account { long balance; void close() {} }",
                ),
                RegexScenario(
                    "order-code-from-high-level-flow-to-details-java",
                    "private void calculate() {}\npublic void submit() {}",
                    "public void submit() {}\nprivate void calculate() {}",
                ),
                RegexScenario(
                    "separate-concepts-with-blank-lines-java",
                    "if (valid) {\n    prepare();\n}\nsubmit();",
                    "if (valid) {\n    prepare();\n}\n\nsubmit();",
                ),
                RegexScenario(
                    "handle-failure-conditions-and-constraints-first-java",
                    "if (valid) { submit(); } else { throw new InvalidOrderException(); }",
                    "if (!valid) { throw new InvalidOrderException(); }\nsubmit();",
                ),
                RegexScenario(
                    "separate-exception-handling-functions-java",
                    "catch (IOException e) { retry(); save(); }",
                    "void submit() {}",
                ),
                RegexScenario(
                    "abstract-dependency-boundaries-and-confirmed-extension-points-java",
                    "interface OrderRepository {}",
                    "class Order {}",
                ),
                RegexScenario(
                    "include-business-meaning-in-names-java",
                    "public void process(Order order) {}",
                    "public void cancelOrder(Order order) {}",
                ),
                RegexScenario(
                    "limit-nested-conditionals-and-structure-branches-java",
                    "if (a) { if (b) { if (c) {} } }",
                    "if (a) { if (b) {} }",
                ),
                RegexScenario(
                    "name-condition-intent-java",
                    "if (quantity > 0 && balance >= amount) {}",
                    "if (isValid && hasPermission) {}",
                ),
                RegexScenario(
                    "split-flag-selected-behavior-into-functions-java",
                    "void submit(Order order, boolean market) {}",
                    "void submitMarket(Order order) {}",
                ),
                RegexScenario(
                    "make-function-inputs-and-options-explicit-java",
                    "send(user.id(), user.email(), user.name());",
                    "send(user, notification);",
                ),
                RegexScenario(
                    "one-function-one-responsibility-java",
                    "void createAndPublish() {}",
                    "void prepareDeck() {}",
                ),
                RegexScenario(
                    "define-exceptions-from-callers-perspective-java",
                    "throw new QuoteException(\"RETRY\");",
                    "return quote;",
                ),
          )

      feature("Java 지침 정규식") {
        scenario("모든 Java 지침에 정규식과 양성·음성 검증 사례가 있습니다.") {
          javaGuidelines.map { it.id.value }.toSet() shouldBe scenarios.map { it.id }.toSet()
          javaGuidelines.all { it.match.patterns.size == 1 } shouldBe true
        }

        withScenarios(nameFn = { it.id }, scenarios) { scenario ->
          val guideline = javaGuidelines.single { it.id.value == scenario.id }
          guideline.matches(scenario.positive) shouldBe true
          guideline.matches(scenario.negative) shouldBe false
        }
      }
    })

private data class RegexScenario(
    val id: String,
    val positive: String,
    val negative: String,
)
