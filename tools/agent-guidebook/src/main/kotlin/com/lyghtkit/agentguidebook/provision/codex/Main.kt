package com.lyghtkit.agentguidebook.provision.codex

import com.lyghtkit.agentguidebook.Timing
import com.lyghtkit.agentguidebook.cli.resolveCommand
import com.lyghtkit.agentguidebook.provision.Factory
import java.io.FileDescriptor
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Path
import kotlin.system.exitProcess

fun main(args: Array<String>) {
  if (args.firstOrNull() == "--cli") {
    exitProcess(resolveCommand(args.drop(1).toTypedArray()))
  }
  Timing.boot(System.currentTimeMillis())
  if (args.size == 2 && args[0] == "--register-hook") {
    registerHook(Path.of(args[1]))
    return
  }
  if (args.size >= 3 && args[0] == "--snapshot-plan") {
    com.lyghtkit.agentguidebook.snapshot.plan(Path.of(args[1]), args.drop(2))
    return
  }
  if (args.size == 3 && args[0] == "--http") {
    val token =
        requireNotNull(System.getenv("GUIDEBOOK_HTTP_TOKEN")) { "GUIDEBOOK_HTTP_TOKEN이 필요합니다." }
    com.lyghtkit.agentguidebook.http
        .localHttp(Path.of(args[1]), args[2].toInt(), token)
        .start(wait = true)
    return
  }
  if (args.size == 2 && args[0] == "--investigate") {
    investigate(Path.of(args[1]))
    return
  }
  if (args.size == 2 && args[0] == "--serve") {
    serve(Path.of(args[1]))
    return
  }
  exitProcess(
      runHook(
          System.`in`,
          FileOutputStream(FileDescriptor.out),
          FileOutputStream(FileDescriptor.err),
      )
  )
}

internal fun runHook(stdin: InputStream, stdout: OutputStream, stderr: OutputStream): Int {
  val input = HookInput(stdin, PostToolUseInputAdapter())
  val output = HookOutput(stdout, stderr, PostToolUseOutputAdapter())
  val application = Timing.measure("factory") { HookApplication(Factory.fileSystem()::invoke) }
  return Timing.measure("application") { application.run(input, output) }
}
