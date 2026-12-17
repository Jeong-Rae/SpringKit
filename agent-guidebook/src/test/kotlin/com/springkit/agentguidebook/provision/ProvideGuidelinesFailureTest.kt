package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.domain.Guideline
import com.springkit.agentguidebook.domain.GuidelineEvent
import com.springkit.agentguidebook.domain.GuidelineId
import com.springkit.agentguidebook.domain.Language
import com.springkit.agentguidebook.domain.MatchCondition
import com.springkit.agentguidebook.domain.RepositoryIdentity
import com.springkit.agentguidebook.domain.Scope
import com.springkit.agentguidebook.domain.SourceFile
import com.springkit.agentguidebook.search.InputReader
import com.springkit.agentguidebook.search.SearchGuidelinesUseCase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.matchers.shouldBe
import java.nio.file.Path
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ProvideGuidelinesFailureTest :
    FeatureSpec({
      feature("Provision 이력 조회 실패") {
        scenario("기존 이력 조회에서 저장소 오류가 나면, 원래 예외를 전달하고 이력을 보존합니다.") {
          val failure = IllegalArgumentException("Provision 이력을 읽을 수 없습니다.")
          val initialHistory = listOf(provision("session-a", "older-rule"))
          val persistence = memoryProvisionPersistence(initialHistory, failure)
          val fixture = fixture(persistence)
          val before = provisionValues(fixture.repository.allProvisions())

          val thrown =
              shouldThrow<IllegalArgumentException> {
                fixture.useCase(request("session-a"))
              }

          thrown shouldBe failure
          provisionValues(fixture.repository.allProvisions()) shouldBe before
        }
      }
    })

private data class ProvideGuidelinesFixture(
    val useCase: ProvideGuidelinesUseCase,
    val repository: FailureRepository,
)

private data class MemoryProvisionPersistence(
    val transaction: FailureProvisionTransaction,
    val repository: FailureRepository,
    val store: FailureProvisionStore,
)

private class FailureInputReader(
    private val requireSearchOutsideTransaction: () -> Unit,
) : InputReader {
  override fun validateWorkingDirectory(cwd: Path) {
    requireSearchOutsideTransaction()
  }

  override fun readSources(cwd: Path, filepaths: Collection<Path>): List<SourceFile> {
    requireSearchOutsideTransaction()
    return listOf(SOURCE).filter { source -> source.filepath in filepaths }
  }

  override fun readGuidelines(root: Path): List<Guideline> {
    requireSearchOutsideTransaction()
    return GUIDELINES
  }

  override fun readRepositoryIdentity(cwd: Path): RepositoryIdentity {
    requireSearchOutsideTransaction()
    return RepositoryIdentity("acme", "backend-order")
  }
}

private class FailureProvisionStore(
    initialHistory: Collection<Provision>,
    private val readFailure: RuntimeException,
) {
  private val committed = ArrayList(initialHistory)
  private var pending: MutableList<Provision>? = null

  fun begin() {
    check(pending == null) { "Fake Transaction transaction은 중첩할 수 없습니다." }
    pending = ArrayList(committed)
  }

  fun commit() {
    val transaction = activeProvisions()
    committed.clear()
    committed.addAll(transaction)
    pending = null
  }

  fun rollback() {
    pending = null
  }

  fun requireActive() {
    check(pending != null) { "Guideline 검색은 활성 Transaction 안에서 수행해야 합니다." }
  }

  fun activeProvisions(): MutableList<Provision> =
      checkNotNull(pending) { "Fake Repository는 활성 Transaction 안에서만 사용할 수 있습니다." }

  fun allProvisions(): List<Provision> = committed.toList()

  fun readFailure(): RuntimeException = readFailure
}

private class FailureProvisionTransaction(
    private val store: FailureProvisionStore,
) {
  fun bind(action: Provide): Provide = { request ->
    store.begin()

    try {
      val result = action(request)
      store.commit()
      result
    } catch (failure: Throwable) {
      store.rollback()
      throw failure
    }
  }
}

private class FailureRepository(
    private val store: FailureProvisionStore,
) : Repository {
  override fun recordIfNew(sessionId: SessionId, source: SourceFile): Boolean = true

  override fun provisions(sessionId: SessionId): List<Provision> {
    throw store.readFailure()
  }

  override fun record(provisions: Collection<Provision>) {
    store.activeProvisions().addAll(provisions)
  }

  fun allProvisions(): List<Provision> = store.allProvisions()
}

private fun fixture(persistence: MemoryProvisionPersistence): ProvideGuidelinesFixture {
  val reader = FailureInputReader(persistence.store::requireActive)
  val useCase =
      ProvideGuidelinesUseCase(
          guidelineSearchService = SearchGuidelinesUseCase(reader),
          bind = persistence.transaction::bind,
          provisionRepository = persistence.repository,
          clock = FIXED_CLOCK,
      )

  return ProvideGuidelinesFixture(useCase, persistence.repository)
}

private fun memoryProvisionPersistence(
    initialHistory: Collection<Provision>,
    readFailure: RuntimeException,
): MemoryProvisionPersistence {
  val store = FailureProvisionStore(initialHistory, readFailure)

  return MemoryProvisionPersistence(
      transaction = FailureProvisionTransaction(store),
      repository = FailureRepository(store),
      store = store,
  )
}

private fun request(sessionId: String): ProvisionRequest =
    ProvisionRequest(
        sessionId = SessionId(sessionId),
        cwd = Path.of("/virtual/project"),
        filepaths = listOf(SOURCE.filepath),
    )

private fun provision(
    sessionId: String,
    guidelineId: String,
): Provision =
    Provision(
        sessionId = SessionId(sessionId),
        guidelineId = GuidelineId(guidelineId),
        providedAt = PROVIDED_AT,
    )

private fun provisionValues(
    provisions: Collection<Provision>,
): List<Triple<SessionId, GuidelineId, Instant>> = provisions.map { provision ->
  Triple(provision.sessionId, provision.guidelineId, provision.providedAt)
}

private val PROVIDED_AT: Instant = Instant.parse("2026-10-18T12:00:00Z")
private val FIXED_CLOCK: Clock = Clock.fixed(PROVIDED_AT, ZoneOffset.UTC)
private val SOURCE =
    SourceFile(
        filepath = Path.of("/virtual/project/src/OrderService.kt"),
        content = "class OrderService",
        language = Language("kotlin"),
    )
private val GUIDELINES =
    listOf(
        Guideline(
            id = GuidelineId("first-rule"),
            scope = Scope(repositories = listOf("*"), languages = listOf("kotlin")),
            events = listOf(GuidelineEvent("file_changed")),
            match = MatchCondition(listOf("OrderService")),
            content = "서비스 규칙은 첫 번째 순서를 유지합니다.",
        ),
        Guideline(
            id = GuidelineId("second-rule"),
            scope = Scope(repositories = listOf("*"), languages = listOf("kotlin")),
            events = listOf(GuidelineEvent("file_changed")),
            match = MatchCondition(listOf("OrderService")),
            content = "저장 규칙은 두 번째 순서를 유지합니다.",
        ),
    )
