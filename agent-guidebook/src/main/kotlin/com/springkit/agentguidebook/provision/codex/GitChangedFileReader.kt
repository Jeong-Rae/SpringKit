package com.springkit.agentguidebook.provision.codex

import com.springkit.agentguidebook.Timing
import java.nio.file.Files
import java.nio.file.Path
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.storage.file.FileRepositoryBuilder

internal class GitChangedFileReader {

  /** 명령 실행 후 Worktree에 남아 있는 추가, 수정 및 충돌 파일을 반환합니다. */
  fun read(cwd: Path): List<Path> {
    val repository =
        Timing.measure("gitOpen") {
          FileRepositoryBuilder().setMustExist(true).findGitDir(cwd.toFile()).build()
        }

    return repository.use {
      val root = it.workTree.toPath().toAbsolutePath().normalize()
      val status = Git(it).use { git -> Timing.measure("gitStatus") { git.status().call() } }

      buildSet {
            addAll(status.added)
            addAll(status.changed)
            addAll(status.modified)
            addAll(status.untracked)
            addAll(status.conflicting)
          }
          .sorted()
          .map { relativePath -> root.resolve(relativePath).normalize() }
          .filter { filepath -> filepath.startsWith(root) && Files.isRegularFile(filepath) }
    }
  }
}
