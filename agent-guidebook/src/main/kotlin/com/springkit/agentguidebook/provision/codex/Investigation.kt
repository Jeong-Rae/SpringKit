package com.springkit.agentguidebook.provision.codex

import com.springkit.agentguidebook.domain.ApplicabilityContext
import com.springkit.agentguidebook.domain.GuidelineEvent
import com.springkit.agentguidebook.search.filesystem.FileSystemInputReader
import com.springkit.agentguidebook.search.guidelineRoot
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import kotlinx.serialization.json.*
import org.eclipse.jgit.storage.file.FileRepositoryBuilder

/** 조사에서는 첫 일치에서 중단하지 않고 미일치한 파일과 지침 쌍까지 남깁니다. */
internal fun investigate(root: Path) {
  val reader = FileSystemInputReader()
  val identity = reader.readRepositoryIdentity(root)
  val guides = reader.readGuidelines(guidelineRoot(root))
  require(guides.isNotEmpty()) { "저장소에 조사할 지침이 없습니다." }
  val paths = GitChangedFileReader().read(root).filterNot(Files::isSymbolicLink)
  val sources = reader.readSources(root, paths)
  require(sources.isNotEmpty()) { "조사할 변경 파일이 없습니다." }
  val labels = buildJsonArray {
    for (source in sources) {
      for (guide in guides) {
        addJsonObject {
          put("file", root.relativize(source.filepath).toString())
          put("guide", guide.id.value)
          put("relevant", JsonNull)
          put("reason", "")
        }
      }
    }
  }
  val snapshot =
      FileRepositoryBuilder().findGitDir(root.toFile()).build().use { git ->
        val head = git.resolve("HEAD")
        buildJsonObject {
          put("time", Instant.now().toString())
          put("repository", identity.qualifiedName())
          put("root", root.toString())
          put("head", head?.name)
          putJsonObject("guides") {
            for (guide in guides) {
              putJsonObject(guide.id.value) {
                put("pattern", guide.match.patterns.singleOrNull())
                put("content", guide.content)
                put("repositories", JsonArray(guide.scope.repositories.map(::JsonPrimitive)))
                put("languages", JsonArray(guide.scope.languages.map(::JsonPrimitive)))
                put("events", JsonArray(guide.events.map { JsonPrimitive(it.value) }))
              }
            }
          }
          putJsonObject("files") {
            for (source in sources) {
              val path = root.relativize(source.filepath).toString()
              val context =
                  ApplicabilityContext(identity, source.language, GuidelineEvent("file_changed"))
              putJsonObject(path) {
                val original = head?.let { git.resolve("${it.name}:$path") }
                put("before", original?.let { git.open(it).bytes.toString(Charsets.UTF_8) })
                put("after", source.content)
                putJsonObject("rules") {
                  for (guide in guides) {
                    putJsonObject(guide.id.value) {
                      put("applicable", guide.isApplicable(context))
                      putJsonArray("matches") {
                        for (match in guide.match.occurrences(source.content)) {
                          addJsonObject {
                            put("start", match.range.first)
                            put("end", match.range.last + 1)
                            put("text", match.value)
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
  val parent = Path.of(System.getProperty("user.home"), ".adaptive-guidebook", "research")
  Files.createDirectories(parent)
  val directory = Files.createTempDirectory(parent, "run-")
  val json = Json { prettyPrint = true }
  Files.writeString(
      directory.resolve("snapshot.json"),
      json.encodeToString(JsonElement.serializer(), snapshot),
  )
  Files.writeString(
      directory.resolve("labels.json"),
      json.encodeToString(JsonElement.serializer(), labels),
  )
  println(directory)
}
