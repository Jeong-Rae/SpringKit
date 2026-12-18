package com.springkit.agentguidebook.search

import com.springkit.agentguidebook.domain.Guideline
import com.springkit.agentguidebook.domain.RepositoryIdentity
import com.springkit.agentguidebook.search.filesystem.FileSystemInputReader
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText

internal fun withRecallProject(scenario: (Path) -> Unit) {
  val project = Files.createTempDirectory("guidebook-recall-")
  try {
    scenario(project)
  } finally {
    Files.list(project).use { files -> files.forEach(Files::delete) }
    Files.delete(project)
  }
}

internal class Developer(private val project: Path) {
  fun changes(source: Path): Path = Files.copy(source, project.resolve(source.fileName))
}

internal class CodingAgent(private val project: Path, private val driver: RecallDriver) {
  fun review(change: Path): List<String> = driver.review(project, change)
}

internal fun interface RecallDriver {
  fun review(project: Path, change: Path): List<String>
}

internal fun recallDrivers(
    repository: String,
    guidelines: List<Guideline>,
): Map<String, RecallDriver> {
  val identity =
      RepositoryIdentity(repository.substringBefore('/'), repository.substringAfter('/', ""))
  val search =
      SearchGuidelinesUseCase(
          object : InputReader by FileSystemInputReader() {
            override fun readRepositoryIdentity(cwd: Path) = identity

            override fun readGuidelines(root: Path) = guidelines
          }
      )
  return mapOf(
      "정규식" to
          RecallDriver { _, change ->
            val content = change.readText()
            guidelines.filter { it.matches(content) }.map { it.id.value }
          },
      "파일 변경 검색" to
          RecallDriver { project, change ->
            search(SearchRequest(project, listOf(change))).map { it.id.value }
          },
  )
}
