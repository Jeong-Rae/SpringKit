package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.domain.GuidelineId
import com.springkit.agentguidebook.provision.sqlite.SqliteConfig
import com.springkit.agentguidebook.provision.sqlite.SqliteRepository
import com.springkit.agentguidebook.provision.sqlite.TransactionInterceptor
import com.springkit.agentguidebook.search.GuidelineLoadException
import com.springkit.agentguidebook.search.InvalidSearchRequestException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.datatest.withScenarios
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.nio.charset.StandardCharsets
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardWatchEventKinds
import java.sql.Connection
import java.sql.DriverManager
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Comparator
import java.util.concurrent.TimeUnit

class GuidelineProvisionIntegrationTest :
    FeatureSpec({
      feature("실제 SQLite에 Provision 이력 저장") {
        scenario("처음 검색한 지침을 경로 순서로 반환하고 UTC 시각과 기본 키를 저장합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "zeta/guideline.yaml",
                id = "zeta-rule",
                pattern = "OrderService",
                content = "뒤쪽 경로의 지침입니다.",
            )
            writeGuideline(
                project.cwd,
                "alpha/guideline.yaml",
                id = "alpha-rule",
                pattern = "OrderService",
                content = "앞쪽 경로의 지침입니다.",
            )
            val databasePath = project.cwd.resolve("history.sqlite")

            val result =
                provideGuidelinesUseCase(project.cwd, databasePath)
                    .invoke(request(project, "session-a"))

            result.map { it.id.value } shouldContainExactly listOf("alpha-rule", "zeta-rule")
            result.map { it.content } shouldContainExactly
                listOf("앞쪽 경로의 지침입니다.\n", "뒤쪽 경로의 지침입니다.\n")
            rows(databasePath, "session-a") shouldBe
                listOf(
                    StoredProvision("session-a", "alpha-rule", FIXED_TIMESTAMP),
                    StoredProvision("session-a", "zeta-rule", FIXED_TIMESTAMP),
                )
            provisionSchema(databasePath) shouldBe
                listOf(
                    SchemaColumn("session_id", 1),
                    SchemaColumn("guideline_id", 2),
                    SchemaColumn("provided_at", 0),
                )
          }
        }

        scenario("서비스를 다시 생성해 같은 Session을 검색하면 이전 ID를 제외합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            val firstUseCase = provideGuidelinesUseCase(project.cwd, databasePath)
            val firstResult = firstUseCase(request(project, "session-a"))
            val restartedUseCase = provideGuidelinesUseCase(project.cwd, databasePath)

            val afterRestart = restartedUseCase(request(project, "session-a"))

            firstResult.map { it.id.value } shouldBe listOf("service-rule")
            afterRestart shouldBe emptyList()
            rows(databasePath, "session-a") shouldHaveSize 1
          }
        }

        scenario("기존 일부 이력은 과거 시각을 보존하고 새 Session에는 독립적으로 제공합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "alpha/guideline.yaml",
                id = "alpha-rule",
                pattern = "OrderService",
            )
            writeGuideline(
                project.cwd,
                "zeta/guideline.yaml",
                id = "zeta-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            insertProvision(databasePath, "session-a", "alpha-rule", OLD_TIMESTAMP)
            val useCase = provideGuidelinesUseCase(project.cwd, databasePath)

            val additionalForFirst = useCase(request(project, "session-a"))
            val firstForSecond = useCase(request(project, "session-b"))

            additionalForFirst.map { it.id.value } shouldBe listOf("zeta-rule")
            firstForSecond.map { it.id.value } shouldBe listOf("alpha-rule", "zeta-rule")
            rows(databasePath, "session-a") shouldBe
                listOf(
                    StoredProvision("session-a", "alpha-rule", OLD_TIMESTAMP),
                    StoredProvision("session-a", "zeta-rule", FIXED_TIMESTAMP),
                )
            rows(databasePath, "session-b") shouldBe
                listOf(
                    StoredProvision("session-b", "alpha-rule", FIXED_TIMESTAMP),
                    StoredProvision("session-b", "zeta-rule", FIXED_TIMESTAMP),
                )
          }
        }

        scenario("본문이 바뀐 기존 Guideline ID는 다시 제공하지 않습니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "stable-rule",
                pattern = "OrderService",
                content = "처음 본문입니다.",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            val useCase = provideGuidelinesUseCase(project.cwd, databasePath)
            useCase(request(project, "session-a"))
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "stable-rule",
                pattern = "OrderService",
                content = "수정된 본문입니다.",
            )

            val repeated = useCase(request(project, "session-a"))

            repeated shouldBe emptyList()
            rows(databasePath, "session-a") shouldBe
                listOf(StoredProvision("session-a", "stable-rule", FIXED_TIMESTAMP))
          }
        }

        scenario("같은 파일을 수정한 뒤 다시 검색하면 현재 코드에 맞는 새 Guideline을 제공합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "service/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            writeGuideline(
                project.cwd,
                "repository/guideline.yaml",
                id = "repository-rule",
                pattern = "OrderRepository",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            val useCase = provideGuidelinesUseCase(project.cwd, databasePath)
            val first = useCase(request(project, "session-a"))
            Files.writeString(project.sourceFile, "class OrderRepository")

            val afterFileChange = useCase(request(project, "session-a"))

            first.map { it.id.value } shouldBe listOf("service-rule")
            afterFileChange.map { it.id.value } shouldBe listOf("repository-rule")
            rows(databasePath, "session-a").map { it.guidelineId } shouldBe
                listOf("repository-rule", "service-rule")
          }
        }

        scenario("같은 내용은 검색을 건너뛰고 수정본은 검색 실패 후 다시 시도합니다.") {
          withProvisionProject { project ->
            val guidelinePath = "rules/guideline.yaml"
            val databasePath = project.cwd.resolve("history.sqlite")
            val useCase = provideGuidelinesUseCase(project.cwd, databasePath)
            val request = request(project, "session-a")

            useCase(request) shouldBe emptyList()
            writeRawGuideline(project.cwd, guidelinePath, "id: [\n")
            useCase(request) shouldBe emptyList()

            Files.writeString(project.sourceFile, "class OrderRepository")
            shouldThrow<GuidelineLoadException> { useCase(request) }

            writeGuideline(
                project.cwd,
                guidelinePath,
                id = "repository-rule",
                pattern = "OrderRepository",
            )
            useCase(request).map { it.id.value } shouldBe listOf("repository-rule")
          }
        }

        scenario("무시 확장자 파일만 요청하면 빈 결과를 반환하고 제공 이력을 남기지 않습니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("unused/history.sqlite")
            val useCase = provideGuidelinesUseCase(project.cwd, databasePath)
            val ignoredSourceRequest =
                ProvisionRequest(
                    sessionId = SessionId("session-a"),
                    cwd = project.cwd,
                    filepaths = listOf(project.cwd.resolve("src/OrderService.png")),
                )

            val result = useCase(ignoredSourceRequest)

            result shouldBe emptyList()
            rows(databasePath, "session-a") shouldBe emptyList()
          }
        }
      }

      feature("SQLite Provision 오류와 원자성") {
        scenario("잘못된 검색 경로는 기존 이력과 원래 검색 예외를 보존합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            insertProvision(databasePath, "session-a", "older-rule", OLD_TIMESTAMP)
            val before = rows(databasePath)
            val invalidRequest =
                ProvisionRequest(
                    sessionId = SessionId("session-a"),
                    cwd = project.cwd,
                    filepaths = listOf(Path.of("relative/OrderService.kt")),
                )

            val failure =
                shouldThrow<InvalidSearchRequestException> {
                  provideGuidelinesUseCase(project.cwd, databasePath).invoke(invalidRequest)
                }

            failure.message.orEmpty() shouldContain "파일 경로"
            rows(databasePath) shouldBe before
          }
        }

        scenario("검색 중 YAML 오류가 나면 기존 이력은 기록하거나 변경하지 않습니다.") {
          withProvisionProject { project ->
            writeRawGuideline(project.cwd, "rules/guideline.yaml", "id: [\n")
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            insertProvision(databasePath, "session-a", "older-rule", OLD_TIMESTAMP)
            val before = rows(databasePath)

            shouldThrow<GuidelineLoadException> {
              provideGuidelinesUseCase(project.cwd, databasePath)
                  .invoke(request(project, "session-a"))
            }

            rows(databasePath) shouldBe before
          }
        }

        scenario("SQLite가 아닌 파일이면 요청을 실패시키고 파일 내용을 보존합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            Files.writeString(databasePath, "SQLite 데이터베이스가 아닙니다.")

            shouldThrow<Exception> {
              provideGuidelinesUseCase(project.cwd, databasePath)
                  .invoke(request(project, "session-a"))
            }
            Files.readString(databasePath) shouldBe "SQLite 데이터베이스가 아닙니다."
          }
        }

        scenario("SQLite schema가 손상되면 요청을 실패시키고 파일을 변경하지 않습니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            corruptProvisionSchema(databasePath)

            val before = Files.readAllBytes(databasePath)

            shouldThrow<Exception> {
              provideGuidelinesUseCase(project.cwd, databasePath)
                  .invoke(request(project, "session-a"))
            }
            Files.readAllBytes(databasePath).toList() shouldBe before.toList()
          }
        }

        withScenarios(
            nameFn = { it.name },
            listOf(
                CorruptProvisionRowScenario(
                    name = "저장 시각이 올바르지 않으면 조회를 실패시키고 기존 이력을 보존합니다.",
                    guidelineId = "service-rule",
                    providedAt = "어제 오후",
                ),
                CorruptProvisionRowScenario(
                    name = "저장 Guideline ID가 올바르지 않으면 조회를 실패시키고 기존 이력을 보존합니다.",
                    guidelineId = "",
                    providedAt = OLD_TIMESTAMP,
                ),
            ),
        ) { scenario ->
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            insertProvision(
                databasePath,
                "session-a",
                scenario.guidelineId,
                scenario.providedAt,
            )
            val before = rows(databasePath)

            shouldThrow<Exception> {
              provideGuidelinesUseCase(project.cwd, databasePath)
                  .invoke(request(project, "session-a"))
            }
            rows(databasePath) shouldBe before
          }
        }

        scenario("DB 상위 경로가 파일이면 요청을 실패시키고 기존 파일을 보존합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val parentFile = project.cwd.resolve("not-a-directory")
            Files.writeString(parentFile, "파일입니다.")
            val databasePath = parentFile.resolve("history.sqlite")

            shouldThrow<Exception> {
              provideGuidelinesUseCase(project.cwd, databasePath)
                  .invoke(request(project, "session-a"))
            }
            Files.readString(parentFile) shouldBe "파일입니다."
          }
        }

        scenario("두 번째 INSERT가 trigger에서 실패하면 앞선 기록까지 모두 rollback합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "alpha/guideline.yaml",
                id = "alpha-rule",
                pattern = "OrderService",
            )
            writeGuideline(
                project.cwd,
                "zeta/guideline.yaml",
                id = "zeta-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            createSecondInsertAbortTrigger(databasePath, "zeta-rule")

            shouldThrow<Exception> {
              provideGuidelinesUseCase(project.cwd, databasePath)
                  .invoke(request(project, "session-a"))
            }
            rows(databasePath) shouldBe emptyList()
            DriverManager.getConnection("jdbc:sqlite:$databasePath").use { connection ->
              connection.createStatement().use { it.execute("DROP TRIGGER fail_second_provision") }
            }
            val retry = Factory.fileSystem(SqliteConfig(databasePath))
            retry(request(project, "session-a")).map { it.id.value } shouldContainExactly
                listOf("alpha-rule", "zeta-rule")
          }
        }

        scenario("trigger가 전체 rollback하면 성공 목록을 반환하지 않고 이력을 비웁니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "alpha/guideline.yaml",
                id = "alpha-rule",
                pattern = "OrderService",
            )
            writeGuideline(
                project.cwd,
                "zeta/guideline.yaml",
                id = "zeta-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            createSecondInsertRollbackTrigger(databasePath, "zeta-rule")

            shouldThrow<Exception> {
              provideGuidelinesUseCase(project.cwd, databasePath)
                  .invoke(request(project, "session-a"))
            }
            rows(databasePath) shouldBe emptyList()
          }
        }

        scenario("다른 연결의 write lock이 timeout까지 남으면 요청을 실패시키고 이력을 보존합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            val lockConnection = openDatabase(databasePath)
            lockConnection.createStatement().use { statement ->
              statement.execute("BEGIN IMMEDIATE")
            }

            try {
              shouldThrow<Exception> {
                provideGuidelinesUseCase(project.cwd, databasePath)
                    .invoke(request(project, "session-a"))
              }
            } finally {
              lockConnection.createStatement().use { statement ->
                statement.execute("ROLLBACK")
              }
              lockConnection.close()
            }
            rows(databasePath) shouldBe emptyList()
          }
        }

        scenario("commit 시 다른 연결의 shared read lock이 남아 있으면 기록을 rollback합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            val reader = openDatabase(databasePath)
            reader.createStatement().use { statement ->
              statement.execute("BEGIN")
              statement.executeQuery("SELECT COUNT(*) FROM provision").use { resultSet ->
                resultSet.next() shouldBe true
                resultSet.getInt(1) shouldBe 0
              }
            }

            try {
              shouldThrow<Exception> {
                provideGuidelinesUseCase(project.cwd, databasePath)
                    .invoke(request(project, "session-a"))
              }
            } finally {
              reader.createStatement().use { statement ->
                statement.execute("ROLLBACK")
              }
              reader.close()
            }
            rows(databasePath) shouldBe emptyList()
          }
        }

        scenario("저장 callback 예외는 기존 이력을 보존하고 새 행을 rollback합니다.") {
          withProvisionProject { project ->
            val databasePath = project.cwd.resolve("history.sqlite")
            createProvisionTable(databasePath)
            insertProvision(databasePath, "session-a", "older-rule", OLD_TIMESTAMP)
            val before = rows(databasePath)
            val failure = IllegalArgumentException("callback 오류")
            val newProvision =
                Provision(
                    SessionId("session-a"),
                    GuidelineId("new-rule"),
                    FIXED_INSTANT,
                )
            val transact =
                TransactionInterceptor(SqliteConfig(databasePath)).bind(::transactionProbe)
            val repository = SqliteRepository()

            shouldThrow<IllegalArgumentException> {
              transact {
                repository.record(listOf(newProvision))
                throw failure
              }
            }
            rows(databasePath) shouldBe before
          }
        }
      }

      feature("독립 JVM의 Provision 저장소") {
        scenario("임시 user.home의 기본 경로에 기록하고 재시작 뒤 같은 Session을 제외합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "service-rule",
                pattern = "OrderService",
            )
            val temporaryHome = Files.createTempDirectory("guidebook-user-home-")
            try {
              val firstOutput =
                  runProbe(
                      temporaryHome,
                      listOf(
                          "present",
                          project.cwd.toString(),
                          project.sourceFile.toString(),
                          "session-a",
                      ),
                  )
              val secondOutput =
                  runProbe(
                      temporaryHome,
                      listOf(
                          "present",
                          project.cwd.toString(),
                          project.sourceFile.toString(),
                          "session-a",
                      ),
                  )
              val databasePath = temporaryHome.resolve(".adaptive-guidebook/adaptive-guidebook.db")

              firstOutput shouldBe "RESULT|service-rule"
              secondOutput shouldBe "RESULT|"
              rows(databasePath, "session-a") shouldHaveSize 1
            } finally {
              deleteTree(temporaryHome)
            }
          }
        }

        scenario("두 독립 JVM 요청을 READY/GO로 함께 시작하면 Guideline을 최대 한 번 반환합니다.") {
          withProvisionProject { project ->
            writeGuideline(
                project.cwd,
                "rules/guideline.yaml",
                id = "single-rule",
                pattern = "OrderService",
            )
            val temporaryHome = Files.createTempDirectory("guidebook-concurrent-home-")
            val coordinationDirectory = Files.createDirectory(temporaryHome.resolve("coordination"))
            val readyFiles =
                listOf(
                    coordinationDirectory.resolve("one.ready"),
                    coordinationDirectory.resolve("two.ready"),
                )
            val goFile = coordinationDirectory.resolve("GO")
            val outputFiles =
                listOf(
                    coordinationDirectory.resolve("one.out"),
                    coordinationDirectory.resolve("two.out"),
                )
            val processes = ArrayList<Process>()
            try {
              readyFiles.indices.forEach { index ->
                processes.add(
                    startProbe(
                        temporaryHome,
                        listOf(
                            "concurrent",
                            project.cwd.toString(),
                            project.sourceFile.toString(),
                            "session-a",
                            readyFiles[index].toString(),
                            goFile.toString(),
                        ),
                        outputFiles[index],
                    )
                )
              }
              awaitFiles(coordinationDirectory, readyFiles)
              Files.writeString(goFile, "GO", StandardCharsets.UTF_8)
              processes.forEach { process ->
                waitForProbe(process)
              }
              val outcomes = processes.mapIndexed { index, process ->
                process.exitValue() to Files.readString(outputFiles[index])
              }
              outcomes.all { (exitCode, _) -> exitCode in 0..1 } shouldBe true
              val successfulResults =
                  outcomes
                      .filter { it.first == 0 }
                      .map { (_, output) ->
                        output.lineSequence().lastOrNull { it.startsWith("RESULT|") }
                            ?: error("성공한 독립 JVM이 결과를 출력하지 않았습니다: $output")
                      }
              val nonEmptyResults = successfulResults.filter { it == "RESULT|single-rule" }
              val failures = outcomes.filter { it.first == 1 }

              nonEmptyResults shouldHaveSize 1
              failures.all { (_, output) ->
                isSqliteLockFailure(output) && "RESULT|" !in output
              } shouldBe true
              successfulResults.count { it == "RESULT|" } + failures.size shouldBe 1
              rows(
                  temporaryHome.resolve(".adaptive-guidebook/adaptive-guidebook.db"),
                  "session-a",
              ) shouldHaveSize 1
            } finally {
              processes.forEach(::stopProbe)
              deleteTree(temporaryHome)
            }
          }
        }
      }
    })

internal data class ProvisionProject(
    val cwd: Path,
    val sourceFile: Path,
)

private data class StoredProvision(
    val sessionId: String,
    val guidelineId: String,
    val providedAt: String,
)

private data class SchemaColumn(
    val name: String,
    val primaryKeyPosition: Int,
)

private data class CorruptProvisionRowScenario(
    val name: String,
    val guidelineId: String,
    val providedAt: String,
)

object ProvisionIntegrationJvmProbe {
  @JvmStatic
  fun main(arguments: Array<String>) {
    val mode = arguments[0]
    val cwd = Path.of(arguments[1])
    val sourceFile = Path.of(arguments[2])
    val sessionId = arguments[3]

    if (mode == "concurrent") {
      awaitGo(Path.of(arguments[4]), Path.of(arguments[5]))
    }

    val result =
        com.springkit.agentguidebook.provision.Factory.fileSystem()
            .invoke(
                ProvisionRequest(
                    sessionId = SessionId(sessionId),
                    cwd = cwd,
                    filepaths = listOf(sourceFile),
                )
            )

    println("RESULT|${result.joinToString(",") { it.id.value }}")
  }

  private fun awaitGo(readyFile: Path, goFile: Path) {
    val directory = goFile.parent
    Files.createDirectories(directory)
    FileSystems.getDefault().newWatchService().use { watcher ->
      directory.register(watcher, StandardWatchEventKinds.ENTRY_CREATE)
      Files.writeString(readyFile, "READY", StandardCharsets.UTF_8)
      while (!Files.exists(goFile)) {
        val key = watcher.poll(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        checkNotNull(key) { "GO 신호를 기다리는 시간이 초과되었습니다." }
        key.pollEvents()
        check(key.reset()) { "GO 신호 감시를 계속할 수 없습니다." }
      }
    }
  }
}

internal fun provideGuidelinesUseCase(
    cwd: Path,
    databasePath: Path,
    clock: Clock = FIXED_CLOCK,
): ProvideGuidelinesUseCase {
  return Factory.fileSystem(SqliteConfig(databasePath), clock)
}

private fun request(
    project: ProvisionProject,
    sessionId: String,
): ProvisionRequest =
    ProvisionRequest(
        sessionId = SessionId(sessionId),
        cwd = project.cwd,
        filepaths = listOf(project.sourceFile),
    )

internal fun withProvisionProject(action: (ProvisionProject) -> Unit) {
  val cwd = Files.createTempDirectory("guidebook-provision-")

  try {
    runGit(cwd, "init", "--quiet")
    runGit(cwd, "remote", "add", "origin", "https://host/acme/backend-order.git")
    val sourceFile = writeSource(cwd, "src/OrderService.kt", "class OrderService")
    action(ProvisionProject(cwd, sourceFile))
  } finally {
    deleteTree(cwd)
  }
}

private fun runGit(cwd: Path, vararg arguments: String) {
  val process =
      ProcessBuilder(listOf("git", "-C", cwd.toString()) + arguments)
          .redirectErrorStream(true)
          .start()
  val output = process.inputStream.bufferedReader().use { it.readText() }
  val exitCode = process.waitFor()

  check(exitCode == 0) { "테스트용 Git 명령이 실패했습니다: $output" }
}

internal fun writeSource(cwd: Path, relativePath: String, content: String): Path {
  val filepath = cwd.resolve(relativePath)
  Files.createDirectories(filepath.parent)
  Files.writeString(filepath, content, StandardCharsets.UTF_8)
  return filepath
}

internal fun writeGuideline(
    cwd: Path,
    relativePath: String,
    id: String,
    pattern: String,
    content: String = "서비스 규칙입니다.",
) {
  val guidelinePath =
      writeSource(cwd, ".agents/guides/$relativePath", guidelineYaml(id = id, pattern = pattern))
  Files.writeString(
      guidelinePath.resolveSibling("content.md"),
      content.trimEnd('\n') + "\n",
      StandardCharsets.UTF_8,
  )
}

private fun writeRawGuideline(cwd: Path, relativePath: String, content: String) {
  writeSource(cwd, ".agents/guides/$relativePath", content)
}

private fun guidelineYaml(id: String, pattern: String): String = buildString {
  append("id: '${yamlSingleQuoted(id)}'\n")
  append("scope:\n")
  append("  repositories:\n")
  append("    - '*'\n")
  append("  languages:\n")
  append("    - 'kotlin'\n")
  append("when:\n")
  append("  - 'file_changed'\n")
  append("match:\n")
  append("  any:\n")
  append("    - regex:\n")
  append("        pattern: '${yamlSingleQuoted(pattern)}'\n")
  append("content: content.md\n")
}

private fun yamlSingleQuoted(value: String): String = value.replace("'", "''")

private fun createProvisionTable(databasePath: Path) {
  Files.createDirectories(databasePath.parent)
  openDatabase(databasePath).use { connection ->
    connection.createStatement().use { statement ->
      statement.executeQuery("PRAGMA journal_mode = DELETE").use { resultSet ->
        resultSet.next() shouldBe true
        resultSet.getString(1) shouldBe "delete"
      }
      statement.execute(
          """
          CREATE TABLE IF NOT EXISTS provision (
              session_id TEXT NOT NULL,
              guideline_id TEXT NOT NULL,
              provided_at TEXT NOT NULL,
              PRIMARY KEY (session_id, guideline_id)
          )
          """
              .trimIndent()
      )
    }
  }
}

private fun insertProvision(
    databasePath: Path,
    sessionId: String,
    guidelineId: String,
    providedAt: String,
) {
  openDatabase(databasePath).use { connection ->
    insertProvision(connection, sessionId, guidelineId, providedAt)
  }
}

private fun insertProvision(
    connection: Connection,
    sessionId: String,
    guidelineId: String,
    providedAt: String,
) {
  connection
      .prepareStatement(
          "INSERT INTO provision(session_id, guideline_id, provided_at) VALUES (?, ?, ?)"
      )
      .use { statement ->
        statement.setString(1, sessionId)
        statement.setString(2, guidelineId)
        statement.setString(3, providedAt)
        statement.executeUpdate() shouldBe 1
      }
}

private fun createSecondInsertAbortTrigger(
    databasePath: Path,
    guidelineId: String,
) {
  val statementSql =
      """
      CREATE TRIGGER fail_second_provision
      BEFORE INSERT ON provision
      WHEN NEW.guideline_id = '${yamlSingleQuoted(guidelineId)}'
      BEGIN
          SELECT RAISE(ABORT, 'second provision insert failed');
      END
      """
          .trimIndent()

  createTrigger(databasePath, statementSql)
}

private fun createSecondInsertRollbackTrigger(
    databasePath: Path,
    guidelineId: String,
) {
  val statementSql =
      """
      CREATE TRIGGER fail_second_provision
      BEFORE INSERT ON provision
      WHEN NEW.guideline_id = '${yamlSingleQuoted(guidelineId)}'
      BEGIN
          SELECT RAISE(ROLLBACK, 'second provision insert failed');
      END
      """
          .trimIndent()

  createTrigger(databasePath, statementSql)
}

private fun createTrigger(databasePath: Path, statementSql: String) {
  openDatabase(databasePath).use { connection ->
    connection.createStatement().use { statement ->
      statement.execute(statementSql)
    }
  }
}

private fun corruptProvisionSchema(databasePath: Path) {
  openDatabase(databasePath).use { connection ->
    connection.createStatement().use { statement ->
      statement.execute("PRAGMA writable_schema = ON")
      statement.executeUpdate(
          "UPDATE sqlite_master SET sql = 'CREATE TABLE provision (malformed' WHERE name = 'provision'"
      ) shouldBe 1
      statement.execute("PRAGMA writable_schema = OFF")
    }
  }
}

private fun rows(databasePath: Path, sessionId: String? = null): List<StoredProvision> {
  val query =
      if (sessionId == null) {
        "SELECT session_id, guideline_id, provided_at FROM provision ORDER BY session_id, guideline_id"
      } else {
        "SELECT session_id, guideline_id, provided_at FROM provision WHERE session_id = ? ORDER BY guideline_id"
      }
  val storedRows = ArrayList<StoredProvision>()

  openDatabase(databasePath).use { connection ->
    connection.prepareStatement(query).use { statement ->
      if (sessionId != null) {
        statement.setString(1, sessionId)
      }
      statement.executeQuery().use { resultSet ->
        while (resultSet.next()) {
          storedRows.add(
              StoredProvision(
                  sessionId = resultSet.getString("session_id"),
                  guidelineId = resultSet.getString("guideline_id"),
                  providedAt = resultSet.getString("provided_at"),
              )
          )
        }
      }
    }
  }

  return storedRows
}

private fun provisionSchema(databasePath: Path): List<SchemaColumn> {
  val columns = ArrayList<SchemaColumn>()

  openDatabase(databasePath).use { connection ->
    connection.createStatement().use { statement ->
      statement.executeQuery("PRAGMA table_info(provision)").use { resultSet ->
        while (resultSet.next()) {
          columns.add(
              SchemaColumn(
                  name = resultSet.getString("name"),
                  primaryKeyPosition = resultSet.getInt("pk"),
              )
          )
        }
      }
    }
  }

  return columns
}

private fun openDatabase(databasePath: Path): Connection =
    DriverManager.getConnection("jdbc:sqlite:$databasePath")

private fun startProbe(
    userHome: Path,
    arguments: List<String>,
    outputFile: Path,
): Process {
  val runtimeClasspath =
      checkNotNull(System.getProperty("agentGuidebook.testRuntimeClasspath")) {
        "독립 JVM의 test runtime classpath가 전달되지 않았습니다."
      }
  val javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java").toString()
  val command =
      listOf(
          javaExecutable,
          "-Duser.home=$userHome",
          "-cp",
          runtimeClasspath,
          ProvisionIntegrationJvmProbe::class.java.name,
      ) + arguments

  return ProcessBuilder(command)
      .redirectErrorStream(true)
      .redirectOutput(outputFile.toFile())
      .start()
}

private fun runProbe(userHome: Path, arguments: List<String>): String {
  val outputFile = Files.createTempFile("guidebook-jvm-probe-", ".out")
  var process: Process? = null

  try {
    val startedProcess = startProbe(userHome, arguments, outputFile)
    process = startedProcess
    waitForProbe(startedProcess)
    startedProcess.exitValue() shouldBe 0
    return probeResult(outputFile)
  } finally {
    process?.let(::stopProbe)
    Files.deleteIfExists(outputFile)
  }
}

private fun waitForProbe(process: Process) {
  if (!process.waitFor(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
    process.destroyForcibly()
    process.waitFor(PROBE_TERMINATION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    error("독립 JVM 테스트 프로세스가 제한 시간 안에 끝나지 않았습니다.")
  }
}

private fun stopProbe(process: Process) {
  if (process.isAlive) {
    process.destroyForcibly()
  }
  process.waitFor(PROBE_TERMINATION_TIMEOUT_SECONDS, TimeUnit.SECONDS)
}

private fun probeResult(outputFile: Path): String =
    Files.readAllLines(outputFile, StandardCharsets.UTF_8).lastOrNull { line ->
      line.startsWith("RESULT|")
    } ?: error("독립 JVM 테스트 프로세스가 결과를 출력하지 않았습니다: ${Files.readString(outputFile)}")

private fun isSqliteLockFailure(output: String): Boolean {
  val lowercaseOutput = output.lowercase()
  return listOf("sqlite_busy", "sqlite_locked", "database is locked", "database table is locked")
      .any(lowercaseOutput::contains)
}

private fun awaitFiles(directory: Path, expectedFiles: Collection<Path>) {
  FileSystems.getDefault().newWatchService().use { watcher ->
    directory.register(watcher, StandardWatchEventKinds.ENTRY_CREATE)
    while (expectedFiles.any { filepath -> !Files.exists(filepath) }) {
      val key = watcher.poll(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
      checkNotNull(key) { "독립 JVM READY 신호를 기다리는 시간이 초과되었습니다." }
      key.pollEvents()
      check(key.reset()) { "독립 JVM READY 신호 감시를 계속할 수 없습니다." }
    }
  }
}

private fun deleteTree(root: Path) {
  if (!Files.exists(root)) {
    return
  }

  Files.walk(root).use { paths ->
    paths.sorted(Comparator.reverseOrder()).forEach(Files::deleteIfExists)
  }
}

private val FIXED_INSTANT: Instant = Instant.parse("2026-10-18T12:00:00.123Z")
private val FIXED_TIMESTAMP: String = "2026-10-18T12:00:00.123Z"
private val FIXED_CLOCK: Clock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC)
private val OLD_TIMESTAMP: String = "2026-10-17T08:30:00Z"
private const val PROBE_TIMEOUT_SECONDS = 45L
private const val PROBE_TERMINATION_TIMEOUT_SECONDS = 5L

@Transactional internal fun transactionProbe(action: () -> Unit) = action()
