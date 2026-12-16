package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.Timing
import com.springkit.agentguidebook.domain.MatchedGuideline
import com.springkit.agentguidebook.domain.SourceFile
import com.springkit.agentguidebook.search.SearchGuidelines
import com.springkit.agentguidebook.search.SearchRequest
import com.springkit.agentguidebook.snapshot.Capture
import java.time.Clock
import kotlin.reflect.KFunction1

internal typealias Provide = (ProvisionRequest) -> List<MatchedGuideline>

class ProvideGuidelinesUseCase
internal constructor(
    private val guidelineSearchService: SearchGuidelines,
    bind: (KFunction1<ProvisionRequest, List<MatchedGuideline>>) -> Provide,
    private val provisionRepository: Repository,
    private val clock: Clock,
    private val capture: (ProvisionRequest) -> Capture? = { null },
) {
  private val provide = bind(::recordAndProvide)

  operator fun invoke(request: ProvisionRequest): List<MatchedGuideline> = provide(request)

  @Transactional
  private fun recordAndProvide(request: ProvisionRequest): List<MatchedGuideline> {
    val observation = Timing.measure("approval") { capture(request) }
    val searchRequest =
        SearchRequest(
            request.cwd,
            request.filepaths,
            recordReviewFor(request.sessionId, observation),
        ) { evidence ->
          if (observation != null) Timing.measure("snapshot") { observation.matched(evidence) }
        }
    val matchedGuidelines = guidelineSearchService(searchRequest)
    val provided = recordNew(request.sessionId, matchedGuidelines)
    if (observation != null) Timing.measure("observation") { observation.save(provided) }
    return provided
  }

  private fun recordNew(
      sessionId: SessionId,
      matchedGuidelines: List<MatchedGuideline>,
  ): List<MatchedGuideline> {
    if (matchedGuidelines.isEmpty()) {
      return emptyList()
    }

    val history = Timing.measure("history") { provisionRepository.provisions(sessionId) }
    val session = Session(sessionId, history)
    val newGuidelines = session.notProvided(matchedGuidelines)
    if (newGuidelines.isEmpty()) {
      return emptyList()
    }

    val providedAt = clock.instant()
    val provisions = newGuidelines.map { guideline ->
      Provision(sessionId, guideline.id, providedAt)
    }

    session.record(provisions)
    Timing.measure("record") { provisionRepository.record(provisions) }
    return newGuidelines
  }

  private fun recordReviewFor(
      sessionId: SessionId,
      observation: Capture?,
  ): (SourceFile) -> Boolean = { source ->
    Timing.measure("review") { provisionRepository.recordIfNew(sessionId, source) }
        .also { fresh -> if (!fresh) observation?.cached(source) }
  }
}
