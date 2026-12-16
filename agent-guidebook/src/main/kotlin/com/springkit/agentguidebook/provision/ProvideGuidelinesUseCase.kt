package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.Timing
import com.springkit.agentguidebook.domain.MatchedGuideline
import com.springkit.agentguidebook.domain.SourceFile
import com.springkit.agentguidebook.search.SearchGuidelines
import com.springkit.agentguidebook.search.SearchRequest
import java.time.Clock

class ProvideGuidelinesUseCase(
    private val guidelineSearchService: SearchGuidelines,
    private val unitOfWork: UnitOfWork,
    private val provisionRepository: Repository,
    private val clock: Clock,
) {
  operator fun invoke(request: ProvisionRequest): List<MatchedGuideline> {
    return unitOfWork.execute {
      val searchRequest =
          SearchRequest(request.cwd, request.filepaths, recordReviewFor(request.sessionId))
      val matchedGuidelines = guidelineSearchService(searchRequest)
      if (matchedGuidelines.isEmpty()) {
        return@execute emptyList()
      }

      val history = Timing.measure("history") { provisionRepository.provisions(request.sessionId) }
      val session = Session(request.sessionId, history)
      val newGuidelines = session.notProvided(matchedGuidelines)
      if (newGuidelines.isEmpty()) {
        return@execute emptyList()
      }

      val providedAt = clock.instant()
      val provisions = newGuidelines.map { guideline ->
        Provision(request.sessionId, guideline.id, providedAt)
      }

      session.record(provisions)
      Timing.measure("record") { provisionRepository.record(provisions) }
      newGuidelines
    }
  }

  private fun recordReviewFor(sessionId: SessionId): (SourceFile) -> Boolean = { source ->
    Timing.measure("review") { provisionRepository.recordIfNew(sessionId, source) }
  }
}
