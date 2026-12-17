package com.springkit.agentguidebook.search.filesystem

import com.springkit.agentguidebook.domain.Language
import com.springkit.agentguidebook.domain.SourceFile
import com.springkit.agentguidebook.search.SourceReadException
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale

internal class SourceFileReader {

  fun readSources(filepaths: Collection<Path>): List<SourceFile> = buildList {
    for (filepath in filepaths) {
      val extension = extensionOf(filepath)
      if (extension in IGNORED_EXTENSIONS) {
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
        "" -> Language("unknown")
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

  private companion object {
    val IGNORED_EXTENSIONS =
        setOf(
            "class",
            "jar",
            "war",
            "ear",
            "zip",
            "gz",
            "tar",
            "bz2",
            "xz",
            "7z",
            "rar",
            "png",
            "jpg",
            "jpeg",
            "gif",
            "webp",
            "ico",
            "bmp",
            "tif",
            "tiff",
            "pdf",
            "doc",
            "docx",
            "xls",
            "xlsx",
            "ppt",
            "pptx",
            "exe",
            "dll",
            "so",
            "dylib",
            "o",
            "a",
            "bin",
            "mp3",
            "mp4",
            "wav",
            "flac",
            "ogg",
            "mov",
            "avi",
            "woff",
            "woff2",
            "ttf",
            "otf",
            "db",
            "sqlite",
            "sqlite3",
        )
  }
}
