package com.springkit.agentguidebook.search

import com.springkit.agentguidebook.domain.MatchEvidence
import com.springkit.agentguidebook.domain.SourceFile
import java.nio.file.Path
import java.util.ArrayList
import java.util.Collections

class SearchRequest(
    val cwd: Path,
    filepaths: Collection<Path>,
    val includeSource: (SourceFile) -> Boolean = { true },
) {
  internal var onMatch: (MatchEvidence) -> Unit = {}
    private set

  internal constructor(
      cwd: Path,
      filepaths: Collection<Path>,
      includeSource: (SourceFile) -> Boolean,
      onMatch: (MatchEvidence) -> Unit,
  ) : this(cwd, filepaths, includeSource) {
    this.onMatch = onMatch
  }

  val filepaths: List<Path> = Collections.unmodifiableList(ArrayList(filepaths))
}
