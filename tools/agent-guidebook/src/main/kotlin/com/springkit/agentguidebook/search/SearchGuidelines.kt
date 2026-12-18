package com.springkit.agentguidebook.search

import com.springkit.agentguidebook.domain.MatchedGuideline

fun interface SearchGuidelines {
  operator fun invoke(request: SearchRequest): List<MatchedGuideline>
}
