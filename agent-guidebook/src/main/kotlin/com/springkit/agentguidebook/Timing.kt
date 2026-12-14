package com.springkit.agentguidebook

import java.io.File

internal object Timing {
  private val trace = System.getenv("GUIDEBOOK_TRACE")?.takeIf { it.isNotBlank() }?.let(::File)
  private val id = System.getenv("GUIDEBOOK_CALL") ?: ProcessHandle.current().pid().toString()

  fun boot(enteredAtMillis: Long) {
    val started = System.getenv("GUIDEBOOK_STARTED_US")?.toLongOrNull() ?: return
    write("boot", "ok", (enteredAtMillis * 1000 - started) * 1000)
  }

  fun <T> measure(stage: String, action: () -> T): T {
    if (trace == null) return action()
    write(stage, "start", 0)
    val start = System.nanoTime()
    var status = "error"
    try {
      val result = action()
      status = "ok"
      return result
    } finally {
      write(stage, status, System.nanoTime() - start)
    }
  }

  private fun write(stage: String, status: String, nanos: Long) {
    try {
      trace?.appendText("$id\t$stage\t$status\t$nanos\n")
    } catch (_: Exception) {
      // 계측 파일 오류가 Hook의 결과를 바꾸지 않도록 합니다.
    }
  }
}
