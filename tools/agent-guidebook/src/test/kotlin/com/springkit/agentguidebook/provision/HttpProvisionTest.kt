package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.http.GuidelineOutput
import com.springkit.agentguidebook.http.localHttp
import com.springkit.agentguidebook.provision.sqlite.SqliteConfig
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.matchers.shouldBe
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.time.Duration
import java.util.UUID
import java.util.concurrent.Executors
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

internal class HttpDriver(private val project: ProvisionProject) : ProvisionDriver {
  private val token = UUID.randomUUID().toString()
  val config = SqliteConfig(project.cwd.resolve("history.sqlite"))
  private val server = localHttp(project.cwd, 0, token, config).start()
  private val port = runBlocking { server.engine.resolvedConnectors().single().port }
  private val client = HttpClient.newHttpClient()

  fun post(command: String, body: String, credential: String = token): HttpResponse<String> {
    val request =
        HttpRequest.newBuilder(URI("http://127.0.0.1:$port/guidelines/$command"))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer $credential")
            .timeout(Duration.ofSeconds(10))
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()
    return client.send(request, HttpResponse.BodyHandlers.ofString())
  }

  override fun provide(request: ProvisionRequest): List<String> {
    val body =
        ProvisionInput(
            request.sessionId.value,
            request.filepaths.map { project.cwd.relativize(it).toString() },
        )
    val response = post("provide", Json.encodeToString(body))
    response.statusCode() shouldBe 200
    return Json.decodeFromString<List<GuidelineOutput>>(response.body()).map { it.id }
  }

  override fun close() {
    server.stop(0, 1000)
  }
}

class HttpProvisionTest :
    FeatureSpec({
      feature("루프백 HTTP 실행 계약") {
        scenario("검색 오류를 고치면 같은 세션과 파일로 다시 제공할 수 있다") {
          withProvisionProject { project ->
            val rule = "rule/guideline.yaml"
            writeGuideline(project.cwd, rule, "service-rule", "OrderService")
            Files.writeString(project.cwd.resolve(".agents/guides/$rule"), "invalid: [")
            HttpDriver(project).use { http ->
              val input = ProvisionInput("retry", listOf("src/OrderService.kt"))
              val response = http.post("provide", Json.encodeToString(input))
              response.statusCode() shouldBe 500
              response.body().contains(project.cwd.toString()) shouldBe false
              writeGuideline(project.cwd, rule, "service-rule", "OrderService")
              val request =
                  ProvisionRequest(SessionId("retry"), project.cwd, listOf(project.sourceFile))
              http.provide(request) shouldBe listOf("service-rule")
            }
          }
        }
        scenario("검색은 이력을 남기지 않고 같은 세션에 동시 제공 요청이 오면 한 번만 반환한다") {
          withProvisionProject { project ->
            writeGuideline(project.cwd, "rule/guideline.yaml", "service-rule", "OrderService")
            HttpDriver(project).use { http ->
              val response = http.post("search", """{"files":["src/OrderService.kt"]}""")
              response.statusCode() shouldBe 200
              Json.decodeFromString<List<GuidelineOutput>>(response.body()).single().id shouldBe
                  "service-rule"
              Files.exists(http.config.databasePath) shouldBe false
              val request =
                  ProvisionRequest(SessionId("session-a"), project.cwd, listOf(project.sourceFile))
              val pool = Executors.newFixedThreadPool(2)
              try {
                val calls = List(2) { pool.submit<List<String>> { http.provide(request) } }
                calls.flatMap { it.get() } shouldBe listOf("service-rule")
              } finally {
                pool.shutdownNow()
              }
              Factory.fileSystem(http.config)(request) shouldBe emptyList()
            }
          }
        }
        scenario("인증 실패, 잘못된 JSON, 외부 경로와 심볼릭 링크를 거부한다") {
          withProvisionProject { project ->
            HttpDriver(project).use { http ->
              http.post("search", "{}", "wrong").statusCode() shouldBe 401
              http.post("search", "{").statusCode() shouldBe 400
              Files.createSymbolicLink(project.cwd.resolve("alias.kt"), project.sourceFile)
              for (file in
                  listOf("/etc/hosts", "../file.kt", ".git/config", "alias.kt", "missing.kt")) {
                http
                    .post("provide", Json.encodeToString(ProvisionInput("a", listOf(file))))
                    .statusCode() shouldBe 400
              }
              Files.createSymbolicLink(project.cwd.resolve(".agent"), project.cwd.parent)
              http.post("search", """{"files":["src/OrderService.kt"]}""").statusCode() shouldBe 400
              Files.exists(http.config.databasePath) shouldBe false
            }
          }
        }
      }
    })
