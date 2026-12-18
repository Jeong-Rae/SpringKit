package com.springkit.agentguidebook.provision.codex

import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import org.tomlj.Toml

private const val command = "\"\$HOME/.local/bin/guidebook\" post-tool-use"
private const val previous = "\"\$HOME/.local/bin/guidebook\" hook"
private const val matcher = "^(apply_patch|Bash)$"
private val block =
    """
    [[hooks.PostToolUse]]
    matcher = "$matcher"

    [[hooks.PostToolUse.hooks]]
    type = "command"
    command = '$command'
    timeout = 10
"""
        .trimIndent() + "\n"

internal fun registerHook(path: Path) {
  require(!Files.exists(path, NOFOLLOW_LINKS) || Files.isRegularFile(path, NOFOLLOW_LINKS)) {
    "일반 파일인 Codex 설정만 변경할 수 있습니다."
  }
  val text = if (Files.exists(path)) Files.readString(path) else ""
  val updated = updateHookConfig(text)
  if (text != updated) {
    val temp = Files.createTempFile(path.parent, ".guidebook-", ".toml")
    try {
      Files.writeString(temp, updated)
      Files.move(temp, path, ATOMIC_MOVE, REPLACE_EXISTING)
    } finally {
      Files.deleteIfExists(temp)
    }
  }
  println(path)
}

private fun parse(text: String) =
    Toml.parse(text).also {
      require(!it.hasErrors()) { "Codex 설정에 잘못된 TOML이 있습니다." }
    }

internal fun updateHookConfig(text: String): String {
  val groups = parse(text).getArray("hooks.PostToolUse")
  var legacyLine: String? = null
  if (groups != null)
      for (index in 0 until groups.size()) {
        val group = groups.getTable(index)
        if (group.getString("matcher") != matcher) continue
        val hooks = group.getArray("hooks") ?: continue
        for (hookIndex in 0 until hooks.size()) {
          val existing = hooks.getTable(hookIndex).getString("command") ?: continue
          if (existing == command) return text
          if (
              existing == previous ||
                  ("AGENT_GUIDEBOOK_APP_EXECUTABLE=" in existing &&
                      "tools/agent-guidebook/bin/post-tool-use.sh" in existing)
          ) {
            val line = "command = '$existing'"
            require(legacyLine == null && text.lineSequence().count { it == line } == 1) {
              "기존 Guidebook 명령의 위치를 확인해 주세요."
            }
            legacyLine = line
          }
        }
      }
  val updated =
      legacyLine?.let { text.replaceFirst(it, "command = '$command'") }
          ?: text + (if (text.isEmpty()) "" else "\n") + block
  parse(updated)
  return updated
}
