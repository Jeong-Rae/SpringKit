package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.domain.SourceFile
import com.springkit.agentguidebook.search.Factory
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.matchers.shouldBe
import java.time.Clock

class ProvisionAcceptanceTest :
    FeatureSpec({
      for ((name, create) in drivers) {
        feature("$name 지침 제공") {
          scenario("같은 세션에는 변경 후 새로 적용되는 지침만 제공한다") {
            withProvisionProject { project ->
              val developer = Developer(project)
              developer.writes("service-rule", "OrderService")
              developer.writes("audit-rule", "Audit")
              val driver = create(project)
              val agent = CodingAgent(project, driver, "session-a")
              agent.review() shouldProvide listOf("service-rule")
              agent.review() shouldProvide emptyList()
              developer.changesService("class OrderService : Audit")
              agent.review() shouldProvide listOf("audit-rule")
              CodingAgent(project, driver, "session-b").review() shouldProvide
                  listOf("audit-rule", "service-rule")
            }
          }
        }
      }
    })

private class Developer(private val project: ProvisionProject) {
  fun writes(id: String, pattern: String) =
      writeGuideline(project.cwd, "$id/guideline.yaml", id, pattern)

  fun changesService(content: String) {
    writeSource(project.cwd, project.cwd.relativize(project.sourceFile).toString(), content)
  }
}

private class CodingAgent(
    private val project: ProvisionProject,
    private val driver: ProvisionDriver,
    private val session: String,
) {
  fun review() =
      driver.provide(ProvisionRequest(SessionId(session), project.cwd, listOf(project.sourceFile)))
}

private infix fun List<String>.shouldProvide(expected: List<String>) {
  this shouldBe expected
}

private fun interface ProvisionDriver {
  fun provide(request: ProvisionRequest): List<String>
}

private val drivers =
    mapOf<String, (ProvisionProject) -> ProvisionDriver>(
        "메모리" to
            {
              val service =
                  ProvideGuidelinesUseCase(
                      Factory.fileSystem(),
                      object : UnitOfWork {
                        override fun <T> execute(operation: () -> T) = operation()
                      },
                      MemoryHistory(),
                      Clock.systemUTC(),
                  )
              ProvisionDriver { request -> service.execute(request).map { it.id.value } }
            },
        "SQLite" to
            { project ->
              val service =
                  provideGuidelinesUseCase(project.cwd, project.cwd.resolve("history.sqlite"))
              ProvisionDriver { request -> service.execute(request).map { it.id.value } }
            },
    )

private class MemoryHistory : Repository {
  private val reviewed = mutableSetOf<Pair<SessionId, SourceFile>>()
  private val history = mutableListOf<Provision>()

  override fun recordIfNew(sessionId: SessionId, source: SourceFile) =
      reviewed.add(sessionId to source)

  override fun provisions(sessionId: SessionId) = history.filter { it.sessionId == sessionId }

  override fun record(provisions: Collection<Provision>) {
    history.addAll(provisions)
  }
}
