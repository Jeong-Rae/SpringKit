package com.springkit.agentguidebook.provision.codex

import com.springkit.agentguidebook.Timing
import com.springkit.agentguidebook.provision.Factory
import java.io.FileDescriptor
import java.io.FileOutputStream
import kotlin.system.exitProcess

fun main() {
  Timing.boot(System.currentTimeMillis())
  val input =
      HookInput(
          input = System.`in`,
          inputAdapter = PostToolUseInputAdapter(),
      )
  val output =
      HookOutput(
          stdout = FileOutputStream(FileDescriptor.out),
          stderr = FileOutputStream(FileDescriptor.err),
          outputAdapter = PostToolUseOutputAdapter(),
      )
  val application = Timing.measure("factory") { HookApplication(Factory.fileSystem()::execute) }

  exitProcess(Timing.measure("application") { application.run(input, output) })
}
