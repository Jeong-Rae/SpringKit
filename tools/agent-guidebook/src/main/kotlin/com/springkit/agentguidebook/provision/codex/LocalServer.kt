package com.springkit.agentguidebook.provision.codex

import com.springkit.agentguidebook.Timing
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.channels.Channels
import java.nio.channels.ServerSocketChannel
import java.nio.channels.SocketChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

internal fun serve(path: Path) {
  require(path.isAbsolute && Files.getOwner(path.parent).name == System.getProperty("user.name"))
  require(
      Files.getPosixFilePermissions(path.parent) == PosixFilePermissions.fromString("rwx------")
  )
  ServerSocketChannel.open(StandardProtocolFamily.UNIX).use { server ->
    server.bind(UnixDomainSocketAddress.of(path))
    Runtime.getRuntime().addShutdownHook(Thread { Files.deleteIfExists(path) })
    val timer = ScheduledThreadPoolExecutor(1)
    try {
      timer.removeOnCancelPolicy = true
      while (true) {
        server.accept().use { socket ->
          val deadline = timer.schedule(Runnable { socket.close() }, 8, TimeUnit.SECONDS)
          try {
            respond(socket)
          } catch (e: IOException) {
            System.err.println("Guidebook 연결 종료: ${e.message}")
          } finally {
            deadline.cancel(false)
          }
        }
      }
    } finally {
      timer.shutdownNow()
    }
  }
}

private fun respond(socket: SocketChannel) {
  val input = Channels.newInputStream(socket).buffered()
  val call = StringBuilder()
  while (true) {
    val next = input.read()
    if (next == 10) break
    if (next < 0 || call.length >= 80 || next.toChar() !in "0123456789-.") return
    call.append(next.toChar())
  }
  val stdout = ByteArrayOutputStream()
  val stderr = ByteArrayOutputStream()
  Timing.forCall(call.toString()) {
    val code = runHook(input, stdout, stderr)
    val body = if (code == 0) stdout else stderr
    Timing.measure("transfer") {
      val output = DataOutputStream(Channels.newOutputStream(socket))
      output.writeByte(code)
      output.writeInt(body.size())
      body.writeTo(output)
      output.flush()
    }
  }
}
