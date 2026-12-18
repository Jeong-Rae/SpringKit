package com.springkit.agentguidebook.provision.sqlite

import com.springkit.agentguidebook.domain.GuidelineId
import com.springkit.agentguidebook.provision.Provision
import com.springkit.agentguidebook.provision.SessionId
import com.springkit.agentguidebook.provision.transactionProbe
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import java.sql.SQLException
import java.time.Instant
import java.util.Comparator

class TransactionInterceptorIntegrationTest :
    FeatureSpec({
      feature("Exposed가 관리하는 SQLite 트랜잭션") {
        scenario("어노테이션이 없는 함수는 DB를 열기 전에 거부합니다.") {
          withTemporaryDirectory { directory ->
            val config = SqliteConfig(directory.resolve("history.sqlite"))
            shouldThrow<IllegalArgumentException> {
              TransactionInterceptor(config).bind(::provision)
            }
            Files.exists(config.databasePath) shouldBe false
          }
        }

        scenario("활성 트랜잭션에서는 별도의 트랜잭션을 시작할 수 없습니다.") {
          withTemporaryDirectory { directory ->
            val config = SqliteConfig(directory.resolve("history.sqlite"))
            val transact = TransactionInterceptor(config).bind(::transactionProbe)
            transact {
              shouldThrow<IllegalStateException> { transact { throw AssertionError("중첩 실행") } }
            }
          }
        }

        scenario("새 스키마 준비 뒤 조회와 기록은 callback에서 원자적으로 동작합니다.") {
          withTemporaryDirectory { directory ->
            val databasePath = directory.resolve("nested/history.sqlite")
            val transact =
                TransactionInterceptor(SqliteConfig(databasePath)).bind(::transactionProbe)
            val repository = SqliteRepository()
            val sessionId = SessionId("session-a")
            val written = provision("fresh-schema-rule")

            shouldThrow<IllegalStateException> {
              transact {
                repository.provisions(sessionId) shouldBe emptyList()
                repository.record(listOf(written))
                repository.provisions(sessionId).map { it.guidelineId.value } shouldBe
                    listOf("fresh-schema-rule")
                error("callback을 실패시켜 기록을 rollback합니다.")
              }
            }

            Files.exists(databasePath) shouldBe true
            provisionCount(databasePath) shouldBe 0
            provisionColumns(databasePath) shouldContainExactly
                listOf("session_id", "guideline_id", "provided_at")
          }
        }

        scenario("callback SQL 실패는 다시 실행하지 않고 앞선 기록을 rollback합니다.") {
          withTemporaryDirectory { directory ->
            val databasePath = directory.resolve("history.sqlite")
            val transact =
                TransactionInterceptor(SqliteConfig(databasePath)).bind(::transactionProbe)
            val repository = SqliteRepository()
            var callbackAttempts = 0

            shouldThrow<SQLException> {
              transact {
                callbackAttempts += 1
                repository.record(listOf(provision("before-sql-failure")))
                throw SQLException("callback SQL 오류", "SQLITE_CONSTRAINT", 19)
              }
            }

            callbackAttempts shouldBe 1
            provisionCount(databasePath) shouldBe 0
          }
        }
      }
    })

private fun provision(guidelineId: String): Provision =
    Provision(
        sessionId = SessionId("session-a"),
        guidelineId = GuidelineId(guidelineId),
        providedAt = Instant.parse("2026-10-18T12:00:00Z"),
    )

private fun provisionCount(databasePath: Path): Int =
    DriverManager.getConnection("jdbc:sqlite:$databasePath").use { connection ->
      connection.createStatement().use { statement ->
        statement.executeQuery("SELECT COUNT(*) FROM provision").use { resultSet ->
          resultSet.next() shouldBe true
          resultSet.getInt(1)
        }
      }
    }

private fun provisionColumns(databasePath: Path): List<String> {
  val columns = ArrayList<String>()
  DriverManager.getConnection("jdbc:sqlite:$databasePath").use { connection ->
    connection.createStatement().use { statement ->
      statement.executeQuery("PRAGMA table_info(provision)").use { resultSet ->
        while (resultSet.next()) {
          columns.add(resultSet.getString("name"))
        }
      }
    }
  }
  return columns
}

private fun withTemporaryDirectory(action: (Path) -> Unit) {
  val directory = Files.createTempDirectory("guidebook-unit-of-work-")
  try {
    action(directory)
  } finally {
    Files.walk(directory).use { paths ->
      paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
    }
  }
}
