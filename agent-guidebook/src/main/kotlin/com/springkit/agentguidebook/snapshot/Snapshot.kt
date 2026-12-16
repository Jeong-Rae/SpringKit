package com.springkit.agentguidebook.snapshot

import com.springkit.agentguidebook.domain.*
import com.springkit.agentguidebook.search.Factory
import com.springkit.agentguidebook.search.SearchRequest
import java.nio.file.Path
import java.security.MessageDigest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal fun digest(value: String) =
    MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).toHexString()

@Serializable
internal data class Rule(
    val id: String,
    val content: String,
    val pattern: String,
    val repositories: List<String>,
    val languages: List<String>,
    val events: List<String>,
)

@Serializable
internal data class Snapshot(
    val repository: String,
    val file: String,
    val language: String,
    val source: String,
    val event: String,
    val rule: Rule,
    val version: String,
    val start: Int,
    val endExclusive: Int,
    val trigger: String,
) {
  fun payload() = Json.encodeToString(this)

  companion object {
    fun from(root: Path, evidence: MatchEvidence): Snapshot? {
      val source = evidence.source
      val path = source.filepath.normalize()
      if (!path.startsWith(root) || path.toRealPath() != path) return null
      val guide = evidence.guideline
      val rule =
          Rule(
              guide.id.value,
              guide.content,
              guide.match.patterns.single(),
              guide.scope.repositories,
              guide.scope.languages,
              guide.events.map { it.value },
          )
      val result =
          Snapshot(
              evidence.repository.qualifiedName(),
              root.relativize(path).toString(),
              source.language.value,
              source.content,
              evidence.event.value,
              rule,
              digest(Json.encodeToString(rule)),
              evidence.start,
              evidence.endExclusive,
              source.content.substring(evidence.start, evidence.endExclusive),
          )
      if (
          listOf(result.file, result.source, Json.encodeToString(rule), result.repository).any {
            secret.containsMatchIn(it)
          }
      )
          return null
      return result
    }

    private val secret =
        Regex(
            """(?i)-----BEGIN [^\r\n]*PRIVATE KEY|\b(?:AKIA[A-Z0-9]{16}|gh[pousr]_[\w-]{20,}|sk-[\w-]{18,}|eyJ[\w-]+\.eyJ[\w-]+\.|bearer\s+[\w.-]{12,})|(?:password|passwd|secret|api[_-]?key|token|authorization)["']?\s*[:=]\s*["']?[^\s"']+|://[^\s/:]+:[^\s/]+@"""
        )
  }
}

@Serializable
internal data class Approval(
    val root: String,
    val cases: List<Case>,
    val transmit: Set<String> = emptySet(),
)

@Serializable
internal data class Case(val id: String, val file: String, val rule: String, val version: String)

internal fun approval(directory: Path, files: List<String>): Approval {
  val root = directory.toRealPath()
  val paths = files.map { name ->
    val path = root.resolve(name).normalize()
    require(
        path.startsWith(root) &&
            path.toRealPath() == path &&
            ".git" !in root.relativize(path).map(Path::toString)
    )
    path
  }
  val cases = mutableListOf<Case>()
  val search = Factory.fileSystem()
  for (path in paths.distinct()) {
    search(
        SearchRequest(root, listOf(path), { true }) { evidence ->
          Snapshot.from(root, evidence)?.let {
            cases.add(Case(digest(it.payload()), it.file, it.rule.id, it.version))
          }
        }
    )
  }
  return Approval(root.toString(), cases.distinct())
}

private val planFormat = Json {
  encodeDefaults = true
  prettyPrint = true
}

internal fun plan(directory: Path, files: List<String>) {
  println(planFormat.encodeToString(approval(directory, files)))
}
