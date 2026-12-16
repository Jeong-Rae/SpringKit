package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.Timing
import com.springkit.agentguidebook.domain.MatchedGuideline
import com.springkit.agentguidebook.domain.SourceFile
import com.springkit.agentguidebook.search.SearchGuidelines
import com.springkit.agentguidebook.search.SearchRequest
import java.time.Clock
import kotlin.reflect.KFunction1

internal typealias Provide = (ProvisionRequest) -> List<MatchedGuideline>

class ProvideGuidelinesUseCase
internal constructor(
    private val guidelineSearchService: SearchGuidelines,
    bind: (KFunction1<ProvisionRequest, List<MatchedGuideline>>) -> Provide,
    private val provisionRepository: Repository,
    private val clock: Clock,
) {
  private val provide = bind(::recordAndProvide)

  operator fun invoke(request: ProvisionRequest): List<MatchedGuideline> = provide(request)

  @Transactional
  private fun recordAndProvide(request: ProvisionRequest): List<MatchedGuideline> {
    val searchRequest =
        SearchRequest(request.cwd, request.filepaths, recordReviewFor(request.sessionId))
    val matchedGuidelines = guidelineSearchService(searchRequest)
    if (matchedGuidelines.isEmpty()) {
      return emptyList()
    }

    val history = Timing.measure("history") { provisionRepository.provisions(request.sessionId) }
    val session = Session(request.sessionId, history)
    val newGuidelines = session.notProvided(matchedGuidelines)
    if (newGuidelines.isEmpty()) {
      return emptyList()
    }

    val providedAt = clock.instant()
    val provisions = newGuidelines.map { guideline ->
      Provision(request.sessionId, guideline.id, providedAt)
    }

    session.record(provisions)
    Timing.measure("record") { provisionRepository.record(provisions) }
    return newGuidelines
  }

  private fun recordReviewFor(sessionId: SessionId): (SourceFile) -> Boolean = { source ->
    Timing.measure("review") { provisionRepository.recordIfNew(sessionId, source) }
  }
}
