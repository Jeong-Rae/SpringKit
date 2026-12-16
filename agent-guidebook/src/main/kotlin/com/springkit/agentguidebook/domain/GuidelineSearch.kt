package com.springkit.agentguidebook.domain

class GuidelineSearch {

  fun search(
      repository: RepositoryIdentity,
      event: GuidelineEvent,
      sources: Collection<SourceFile>,
      guidelines: Collection<Guideline>,
  ): List<MatchedGuideline> {
    val matchedIds = mutableSetOf<GuidelineId>()
    return buildList {
      for (guideline in guidelines) {
        if (guideline.id in matchedIds) continue
        if (guideline.appliesTo(repository, event, sources)) {
          matchedIds.add(guideline.id)
          add(guideline.matched())
        }
      }
    }
  }
}
