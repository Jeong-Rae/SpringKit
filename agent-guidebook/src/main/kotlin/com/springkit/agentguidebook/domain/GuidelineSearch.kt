package com.springkit.agentguidebook.domain

data class MatchEvidence(
    val repository: RepositoryIdentity,
    val event: GuidelineEvent,
    val guideline: Guideline,
    val source: SourceFile,
    val start: Int,
    val endExclusive: Int,
)

class GuidelineSearch {

  fun search(
      repository: RepositoryIdentity,
      event: GuidelineEvent,
      sources: Collection<SourceFile>,
      guidelines: Collection<Guideline>,
      onMatch: (MatchEvidence) -> Unit = {},
  ): List<MatchedGuideline> {
    val matchedIds = mutableSetOf<GuidelineId>()
    return buildList {
      for (guideline in guidelines) {
        if (guideline.id in matchedIds) continue
        guideline.firstMatch(repository, event, sources)?.let { evidence ->
          onMatch(evidence)
          matchedIds.add(guideline.id)
          add(guideline.matched())
        }
      }
    }
  }
}
