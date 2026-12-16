package com.springkit.agentguidebook.http

import com.springkit.agentguidebook.Timing
import com.springkit.agentguidebook.search.guidelineRoot
import java.nio.file.Files
import java.nio.file.Path

internal class ProjectFiles(directory: Path) {
  val root = directory.toRealPath()

  init {
    require(
        Files.isDirectory(root.resolve(".git")) && !Files.isSymbolicLink(root.resolve(".git"))
    ) {
      "HTTP 서버는 일반 Git 저장소 루트에서 시작해야 합니다."
    }
  }

  fun resolve(paths: List<String>): List<Path> {
    require(paths.isNotEmpty())
    Timing.measure("discover") { validateGuides() }
    return Timing.measure("sources") { paths.map(::resolveSource) }
  }

  private fun validateGuides() {
    val guides = guidelineRoot(root)
    if (Files.exists(guides)) {
      require(guides.toRealPath() == guides)
      Files.walk(guides).use { files ->
        require(files.noneMatch { Files.isSymbolicLink(it) })
      }
    }
  }

  private fun resolveSource(name: String): Path {
    val relative = Path.of(name)
    require(!relative.isAbsolute && relative.none { it.toString() in setOf("..", ".git") })
    val file = root.resolve(relative).normalize()
    require(file.startsWith(root) && Files.isRegularFile(file) && file.toRealPath() == file)
    return file
  }
}
