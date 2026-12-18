package com.lyghtkit.agentguidebook.search

import com.lyghtkit.agentguidebook.domain.MatchedGuideline

fun interface SearchGuidelines {
  operator fun invoke(request: SearchRequest): List<MatchedGuideline>
}
