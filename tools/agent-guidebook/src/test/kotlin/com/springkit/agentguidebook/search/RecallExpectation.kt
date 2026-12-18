package com.springkit.agentguidebook.search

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
