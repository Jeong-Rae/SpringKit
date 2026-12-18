package com.springkit.agentguidebook.provision.codex

import java.io.DataInputStream
import java.net.UnixDomainSocketAddress
import java.nio.channels.Channels
import java.nio.channels.SocketChannel
import kotlin.system.exitProcess

/** 벤치마크에서 JVM과 Native Image가 같은 전송 코드를 실행합니다. */
object SocketClient {
  @JvmStatic
  fun main(args: Array<String>) {
    if (args.isEmpty()) return
    val address = UnixDomainSocketAddress.of(args.single())
    val status =
        SocketChannel.open(address).use { socket ->
          System.`in`.copyTo(Channels.newOutputStream(socket))
          socket.shutdownOutput()
          val input = DataInputStream(Channels.newInputStream(socket))
          val code = input.readUnsignedByte()
          val body = ByteArray(input.readInt())
          input.readFully(body)
          val stream = if (code == 0) System.out else System.err
          stream.write(body)
          stream.flush()
          code
        }
    exitProcess(status)
  }
}
