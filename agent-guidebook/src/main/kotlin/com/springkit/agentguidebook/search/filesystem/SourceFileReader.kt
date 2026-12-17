package com.springkit.agentguidebook.search.filesystem

import com.springkit.agentguidebook.domain.Language
import com.springkit.agentguidebook.domain.SourceFile
import com.springkit.agentguidebook.search.SourceReadException
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import org.tomlj.Toml

internal class SourceFileReader {

  fun readSources(
      filepaths: Collection<Path>,
      allowed: Set<String>,
  ): List<SourceFile> = buildList {
    for (filepath in filepaths) {
      val extension = extensionOf(filepath)
      if (extension !in allowed) {
        continue
      }

      add(readSource(filepath, languageOf(extension)))
    }
  }

  private fun extensionOf(filepath: Path): String {
    val filename = filepath.fileName?.toString().orEmpty()
    val separator = filename.lastIndexOf('.')
    if (separator <= 0 || separator == filename.lastIndex) {
      return ""
    }

    return filename.substring(separator + 1).lowercase(Locale.ROOT)
  }

  private fun languageOf(extension: String): Language =
      when (extension) {
        "kt",
        "kts" -> Language("kotlin")
        else -> Language(extension)
      }

  private fun readSource(filepath: Path, language: Language): SourceFile {
    val isRegularFile =
        try {
          Files.isRegularFile(filepath)
        } catch (exception: SecurityException) {
          throw SourceReadException("검색 대상 소스 파일을 확인할 수 없습니다: $filepath", exception)
        }

    if (!isRegularFile) {
      throw SourceReadException("검색 대상 소스 파일이 없거나 일반 파일이 아닙니다: $filepath")
    }

    val content =
        try {
          Files.readString(filepath, StandardCharsets.UTF_8)
        } catch (exception: IOException) {
          throw SourceReadException("검색 대상 소스 파일을 읽을 수 없습니다: $filepath", exception)
        } catch (exception: SecurityException) {
          throw SourceReadException("검색 대상 소스 파일을 읽을 수 없습니다: $filepath", exception)
        }

    return SourceFile(filepath, content, language)
  }
}

private val DEFAULT_EXTENSIONS = setOf("java", "kt", "kts")

internal fun allowedExtensions(cwd: Path): Set<String> {
  val file = cwd.resolve(".guidebook.toml")
  val config =
      try {
        Toml.parse(file)
      } catch (_: java.nio.file.NoSuchFileException) {
        return DEFAULT_EXTENSIONS
      } catch (error: IOException) {
        throw SourceReadException("설정 파일을 읽을 수 없습니다: $file", error)
      }
  if (config.hasErrors()) throw SourceReadException("$file: ${config.errors()}")
  if (!config.isArray("allowed_extensions")) {
    throw SourceReadException("$file: allowed_extensions에 문자열 배열을 지정하세요.")
  }
  return config
      .getArray("allowed_extensions")!!
      .toList()
      .map { value ->
        if (
            value !is String || value.isBlank() || value.any { it.isWhitespace() || it in "./\\" }
        ) {
          throw SourceReadException("$file: 잘못된 확장자입니다: $value")
        }
        value.lowercase(Locale.ROOT)
      }
      .toSet()
}
