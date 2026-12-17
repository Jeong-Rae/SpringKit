package com.springkit.agentguidebook.search

import com.springkit.agentguidebook.domain.RepositoryIdentity
import com.springkit.agentguidebook.search.filesystem.FileSystemInputReader
import com.springkit.agentguidebook.search.filesystem.GuidelineReader
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class RecallExpectation(
    val guidelineId: String,
    val mustMatch: Set<String>,
    val mustNotMatch: Set<String>,
    val repository: String = "Jeong-Rae/MasterServer",
) {
  fun cases(sources: Path, guidelineIds: Set<String>): Map<Path, Boolean> {
    require(guidelineId in guidelineIds) { "존재하지 않는 지침: $guidelineId" }
    val conflicts = mustMatch intersect mustNotMatch
    require(conflicts.isEmpty()) { "$guidelineId 중복된 매칭 조건: $conflicts" }
    val paths = mustMatch + mustNotMatch
    require(paths.isNotEmpty()) { "$guidelineId 검증 대상이 없습니다." }
    return paths.associate { name ->
      val path = sources.resolve(name)
      require(
          name.isNotBlank() &&
              !Path.of(name).isAbsolute &&
              Path.of(name).toString() == name &&
              path.normalize() == path &&
              Files.isRegularFile(path) &&
              path.toRealPath().startsWith(sources.toRealPath())
      ) {
        "$guidelineId 잘못된 소스 경로: $name"
      }
      path to (name in mustMatch)
    }
  }
}

internal fun readExpectation(file: Path): RecallExpectation =
    try {
      Json.decodeFromString<RecallExpectation>(file.readText())
    } catch (error: IllegalArgumentException) {
      throw IllegalArgumentException("잘못된 Recall 계약: $file", error)
    }

class RecallTest :
    FeatureSpec({
      val root = Path.of("..").toAbsolutePath().normalize()
      val corpus = root.resolve("agent-guidebook/src/test/resources/recall")
      val sources = corpus.resolve("sources")
      val guidelines = GuidelineReader().read(root.resolve(".agents/guides"))
      val byId = guidelines.associateBy { it.id.value }
      val contracts =
          Files.walk(corpus.resolve("expectations")).use { files ->
            files
                .filter { Files.isRegularFile(it) && it.toString().endsWith(".json") }
                .sorted()
                .toList()
          }
      require(contracts.isNotEmpty()) { "Recall 계약이 없습니다: $corpus" }
      val expectations = contracts.associateWith(::readExpectation)
      feature("운영 지침별 계약") {
        scenario("검색 정규식이 있는 모든 운영 지침에 필수 매칭과 금지 매칭 사례가 있습니다") {
          val active =
              guidelines.filter { it.match.patterns.isNotEmpty() }.map { it.id.value }.toSet()
          val covered =
              expectations.values
                  .groupBy { it.guidelineId }
                  .filterValues { cases ->
                    cases.any { it.mustMatch.isNotEmpty() } &&
                        cases.any { it.mustNotMatch.isNotEmpty() }
                  }
          covered.keys shouldBe active
        }
      }
      for ((file, contract) in expectations) {
        val cases = contract.cases(sources, byId.keys)
        val guideline = byId.getValue(contract.guidelineId)
        val repository =
            RepositoryIdentity(
                contract.repository.substringBefore('/'),
                contract.repository.substringAfter('/', ""),
            )
        val search =
            SearchGuidelinesUseCase(
                object : InputReader by FileSystemInputReader() {
                  override fun readRepositoryIdentity(cwd: Path) = repository

                  override fun readGuidelines(root: Path) = guidelines
                }
            )
        feature("${contract.guidelineId} (${corpus.relativize(file)})") {
          for ((path, expected) in cases) {
            val label = "${contract.guidelineId} ${sources.relativize(path)}"
            scenario("정규식 $label") {
              withClue(label) { guideline.matches(path.readText()) shouldBe expected }
            }
            scenario("파일 변경 검색 $label") {
              val matches = search(SearchRequest(root, listOf(path)))
              withClue(label) { matches.any { it.id == guideline.id } shouldBe expected }
            }
          }
        }
      }
    })
