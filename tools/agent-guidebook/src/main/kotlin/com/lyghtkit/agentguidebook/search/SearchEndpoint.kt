package com.lyghtkit.agentguidebook.search

import com.lyghtkit.agentguidebook.http.ProjectFiles
import kotlinx.serialization.Serializable

@Serializable internal data class SearchInput(val files: List<String>)

internal class SearchEndpoint(
    private val project: ProjectFiles,
    private val search: SearchGuidelines,
) {
  operator fun invoke(input: SearchInput) =
      search(SearchRequest(project.root, project.resolve(input.files)))
}
