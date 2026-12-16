package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.provision.sqlite.SqliteConfig
import com.springkit.agentguidebook.snapshot.*
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.sql.DriverManager
import kotlinx.serialization.json.Json

class SnapshotTest :
    FeatureSpec({
      feature("실제 검색의 증거와 제공 결과") {
        scenario("원본 삭제 뒤에도 최초 일치, 캐시 재사용, 세션별 제공을 구분한다") {
          withProvisionProject { p ->
            writeGuideline(p.cwd, "rule/guideline.yaml", "test-rule", "OrderService")
            val config = SqliteConfig(p.cwd.resolve("state/history.sqlite"))
            val service = Factory.fileSystem(config)
            val request = ProvisionRequest(SessionId("first"), p.cwd, listOf(p.sourceFile))
            fun approve() {
              val plan = approval(p.cwd, listOf("src/OrderService.kt"))
              Files.createDirectories(config.databasePath.parent)
              Files.setPosixFilePermissions(
                  config.databasePath.parent,
                  PosixFilePermissions.fromString("rwx------"),
              )
              val file =
                  Files.writeString(
                      config.databasePath.resolveSibling("snapshot-approval.json"),
                      Json.encodeToString(plan),
                  )
              Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"))
            }
            val original = "/*😀*/ class OrderService { val x = OrderService() }"
            Files.writeString(p.sourceFile, original)
            approve()
            service(request).size shouldBe 1
            service(request).size shouldBe 0
            Files.writeString(p.sourceFile, original + "\n")
            approve()
            service(request).size shouldBe 0
            service(ProvisionRequest(SessionId("second"), p.cwd, listOf(p.sourceFile)))
                .size shouldBe 1
            Files.writeString(p.sourceFile, "class OrderService // unapproved")
            service(ProvisionRequest(SessionId("third"), p.cwd, listOf(p.sourceFile))).size shouldBe
                1
            Files.writeString(p.sourceFile, "class OrderService // api_key=example")
            approval(p.cwd, listOf("src/OrderService.kt")).cases.size shouldBe 0
            Files.delete(p.sourceFile)
            Files.delete(p.cwd.resolve(".agents/guides/rule/content.md"))
            Files.delete(p.cwd.resolve(".agents/guides/rule/guideline.yaml"))
            DriverManager.getConnection("jdbc:sqlite:${config.databasePath}").use { db ->
              db.createStatement().use { s ->
                s.executeQuery("SELECT * FROM guide_snapshot").use { rows ->
                  val stored = mutableSetOf<String>()
                  while (rows.next()) {
                    val payload = rows.getString("payload")
                    digest(payload) shouldBe rows.getString("snapshot_id")
                    val snapshot = Json.decodeFromString<Snapshot>(payload)
                    stored.add(snapshot.source)
                    snapshot.source.substring(snapshot.start, snapshot.endExclusive) shouldBe
                        "OrderService"
                    snapshot.start shouldBe snapshot.source.indexOf("OrderService")
                    snapshot.rule.pattern shouldBe "OrderService"
                    snapshot.repository shouldBe "acme/backend-order"
                    snapshot.rule.content.trim() shouldBe "서비스 규칙입니다."
                  }
                  stored shouldBe setOf(original, original + "\n")
                }
                s.executeQuery("SELECT * FROM guide_observation ORDER BY sequence").use { rows ->
                  val events = mutableListOf<Pair<Boolean, Boolean>>()
                  while (rows.next()) events.add(
                      rows.getBoolean("matched") to rows.getBoolean("provided")
                  )
                  events shouldBe listOf(true to true, false to false, true to false, true to true)
                }
              }
            }
          }
        }
        scenario("관측 저장 실패 후 같은 파일을 다시 처리할 수 있다") {
          withProvisionProject { p ->
            writeGuideline(p.cwd, "rule/guideline.yaml", "test-rule", "OrderService")
            val config = SqliteConfig(p.cwd.resolve("history.sqlite"))
            Files.setPosixFilePermissions(p.cwd, PosixFilePermissions.fromString("rwx------"))
            val policy =
                Files.writeString(
                    p.cwd.resolve("snapshot-approval.json"),
                    Json.encodeToString(approval(p.cwd, listOf("src/OrderService.kt"))),
                )
            Files.setPosixFilePermissions(policy, PosixFilePermissions.fromString("rw-------"))
            val service = Factory.fileSystem(config)
            fun request(id: String) = ProvisionRequest(SessionId(id), p.cwd, listOf(p.sourceFile))
            service(request("init"))
            fun sql(statement: String) =
                DriverManager.getConnection("jdbc:sqlite:${config.databasePath}").use { db ->
                  db.createStatement().use { it.execute(statement) }
                }
            sql(
                "CREATE TRIGGER stop_event BEFORE INSERT ON guide_observation BEGIN SELECT RAISE(ABORT,'fail'); END"
            )
            shouldThrow<Exception> { service(request("retry")) }
            sql("DROP TRIGGER stop_event")
            service(request("retry")).size shouldBe 1
          }
        }
      }
    })
