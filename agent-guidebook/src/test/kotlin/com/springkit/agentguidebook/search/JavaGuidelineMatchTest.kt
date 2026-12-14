package com.springkit.agentguidebook.search

import com.springkit.agentguidebook.domain.ApplicabilityContext
import com.springkit.agentguidebook.domain.GuidelineEvent
import com.springkit.agentguidebook.domain.Language
import com.springkit.agentguidebook.domain.RepositoryIdentity
import com.springkit.agentguidebook.search.filesystem.GuidelineReader
import io.kotest.assertions.withClue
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
      val javaGuidelines =
          GuidelineReader().read(root).filter { it.scope.languages == listOf("java") }
      val scenarios =
          mapOf(
              "document-return-and-exception-conditions-in-javadoc-java" to
                  listOf(
                      "/** Returns the current instance. */",
                      "/**\n * Confirms removal.\n */\nvoid confirmRemoval() {}",
                  ),
              "use-jpa-derived-queries-java" to
                  listOf(
                      "interface PlayerRepository extends JpaRepository<Player, UUID> {}",
                      "interface PlayerRepository extends Repository<Player, UUID> {}",
                      "Optional<Player> findByPlayer_Id(UUID id);",
                  ),
              "uppercase-jpa-query-keywords-java" to
                  listOf(
                      "@Query(\"SELECT p FROM Player p\")",
                  ),
              "omit-redundant-jpa-query-parameters-java" to
                  listOf(
                      "@Param(\"id\") UUID id",
                      "@Query(\"SELECT p FROM Player p WHERE p.id = :id\")",
                  ),
              "declare-jpa-modifying-queries-java" to
                  listOf(
                      "@Modifying",
                      "@Query(\"DELETE FROM Player p\")",
                  ),
              "define-transaction-boundaries-java" to
                  listOf(
                      "@Transactional(readOnly = true)",
                      "localCredentialJpaRepository.countByPlayerId(playerId);",
                      "playerRepository.updateName(id, name);",
                      "@Service",
                  ),
              "use-jpa-mapping-defaults-java" to
                  listOf(
                      "@Entity",
                      "@Column",
                      "@jakarta.persistence.ManyToOne",
                  ),
              "limit-jpa-cascade-operations-java" to
                  listOf(
                      "@jakarta.persistence.ManyToOne",
                      "@OneToMany",
                  ),
              "use-jpa-projections-java" to
                  listOf(
                      "@Query(\"SELECT p FROM Player p\")",
                      "record PlayerNameProjection(String name) {}",
                      "Optional<Player> findById(UUID id);",
                  ),
              "nest-jpa-composite-key-types-java" to
                  listOf(
                      "@IdClass(MembershipKey.class)",
                      "@jakarta.persistence.IdClass(MembershipEntity.Key.class)",
                      "@Id\nprivate UUID teamId;\n@Id\nprivate UUID playerId;",
                  ),
              "map-jpa-uuid-keys-java" to
                  listOf(
                      "@JdbcTypeCode(SqlTypes.BINARY)",
                      "@Id\nprivate UUID id;",
                  ),
              "omit-redundant-spring-web-binding-arguments-java" to
                  listOf(
                      "@PathVariable(\"id\") UUID id",
                      "import org.springframework.web.bind.annotation.RequestPart;",
                  ),
              "omit-redundant-spring-web-mapping-arguments-java" to
                  listOf(
                      "@GetMapping(\"/players/{id}\")",
                      "@ResponseStatus",
                  ),
              "omit-redundant-spring-bean-configuration-arguments-java" to
                  listOf(
                      "@org.springframework.context.annotation.Bean",
                      "@Autowired",
                      "@ConfigurationProperties",
                  ),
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

        scenario("Javadoc 지침은 MasterServer Java 파일 변경에만 적용합니다.") {
          val guideline =
              javaGuidelines.single {
                it.id.value == "document-return-and-exception-conditions-in-javadoc-java"
              }
          val context =
              ApplicabilityContext(
                  RepositoryIdentity("Jeong-Rae", "MasterServer"),
                  Language("java"),
                  GuidelineEvent("file_changed"),
              )

          guideline.isApplicable(context) shouldBe true
          guideline.isApplicable(
              context.copy(repository = RepositoryIdentity("Jeong-Rae", "SpringKit"))
          ) shouldBe false
          guideline.isApplicable(context.copy(language = Language("kotlin"))) shouldBe false
        }

        scenario("JPA와 Spring 지침은 모든 저장소의 Java 파일 변경에 적용합니다.") {
          val ids =
              setOf(
                  "limit-jpa-cascade-operations-java",
                  "use-jpa-projections-java",
                  "nest-jpa-composite-key-types-java",
                  "map-jpa-uuid-keys-java",
                  "use-jpa-mapping-defaults-java",
                  "declare-jpa-modifying-queries-java",
                  "uppercase-jpa-query-keywords-java",
                  "omit-redundant-jpa-query-parameters-java",
                  "use-jpa-derived-queries-java",
                  "omit-redundant-spring-bean-configuration-arguments-java",
                  "omit-redundant-spring-web-mapping-arguments-java",
                  "omit-redundant-spring-web-binding-arguments-java",
                  "define-transaction-boundaries-java",
              )
          val guidelines = javaGuidelines.filter { it.id.value in ids }
          guidelines.map { it.id.value }.toSet() shouldBe ids
          val repositories =
              listOf(
                  RepositoryIdentity("Jeong-Rae", "MasterServer"),
                  RepositoryIdentity("Jeong-Rae", "SpringKit"),
                  RepositoryIdentity("other-owner", "other-repository"),
              )

          guidelines.forEach { guideline ->
            guideline.scope.repositories shouldBe listOf("*")
            repositories.forEach { repository ->
              val context =
                  ApplicabilityContext(repository, Language("java"), GuidelineEvent("file_changed"))
              withClue("${guideline.id.value}: $repository") {
                guideline.isApplicable(context) shouldBe true
                guideline.isApplicable(context.copy(language = Language("kotlin"))) shouldBe false
                guideline.isApplicable(context.copy(event = GuidelineEvent("other_event"))) shouldBe
                    false
              }
            }
          }
        }

        scenario("세분화한 지침은 관련 없는 기술 구문에 일치하지 않습니다.") {
          val unrelated =
              mapOf(
                  "use-jpa-derived-queries-java" to "@Entity class Player {}",
                  "uppercase-jpa-query-keywords-java" to "@Id private UUID id;",
                  "omit-redundant-jpa-query-parameters-java" to "@OneToMany",
                  "declare-jpa-modifying-queries-java" to "@Entity",
                  "define-transaction-boundaries-java" to "@Entity class Player {}",
                  "use-jpa-mapping-defaults-java" to "@Query(\"SELECT p FROM Player p\")",
                  "limit-jpa-cascade-operations-java" to "@Column",
                  "use-jpa-projections-java" to "@Entity class Player {}",
                  "nest-jpa-composite-key-types-java" to "@Id private UUID id;",
                  "map-jpa-uuid-keys-java" to "UUID requestId;",
                  "omit-redundant-spring-web-binding-arguments-java" to "@Bean",
                  "omit-redundant-spring-web-mapping-arguments-java" to "@PathVariable",
                  "omit-redundant-spring-bean-configuration-arguments-java" to "@GetMapping",
              )
          unrelated.forEach { (id, snippet) ->
            val guideline = javaGuidelines.single { it.id.value == id }
            withClue("$id: $snippet") {
              guideline.matches(snippet) shouldBe false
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
