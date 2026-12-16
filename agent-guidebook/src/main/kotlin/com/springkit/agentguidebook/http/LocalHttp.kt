package com.springkit.agentguidebook.http

import com.springkit.agentguidebook.Timing
import com.springkit.agentguidebook.domain.MatchedGuideline
import com.springkit.agentguidebook.provision.ProvisionEndpoint
import com.springkit.agentguidebook.provision.sqlite.SqliteConfig
import com.springkit.agentguidebook.search.SearchEndpoint
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.*
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.*
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import java.nio.file.Path
import java.security.MessageDigest
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable internal data class GuidelineOutput(val id: String, val content: String)

internal fun localHttp(
    directory: Path,
    port: Int,
    token: String,
    config: SqliteConfig = SqliteConfig(),
) =
    embeddedServer(CIO, host = "127.0.0.1", port = port) {
      require(token.length >= 32 && token.none(Char::isWhitespace)) {
        "GUIDEBOOK_HTTP_TOKEN에 32자 이상의 임의 토큰을 지정하세요."
      }
      val authorization = "Bearer $token".toByteArray()
      val project = ProjectFiles(directory)
      val search = SearchEndpoint(project, com.springkit.agentguidebook.search.Factory.fileSystem())
      val provide =
          ProvisionEndpoint(
              project,
              com.springkit.agentguidebook.provision.Factory.fileSystem(config),
          )
      install(ContentNegotiation) { json() }
      install(StatusPages) {
        exception<BadRequestException> { call, _ -> call.respond(HttpStatusCode.BadRequest) }
        exception<IllegalArgumentException> { call, _ -> call.respond(HttpStatusCode.BadRequest) }
        exception<Exception> { call, _ -> call.respond(HttpStatusCode.InternalServerError) }
      }
      routing {
        command("/guidelines/search", authorization, search::invoke)
        command("/guidelines/provide", authorization, provide::invoke)
      }
    }

private inline fun <reified I : Any> Route.command(
    path: String,
    authorization: ByteArray,
    crossinline execute: (I) -> List<MatchedGuideline>,
) {
  post(path) {
    val header = call.request.header(HttpHeaders.Authorization).orEmpty()
    if (!MessageDigest.isEqual(authorization, header.toByteArray())) {
      call.respond(HttpStatusCode.Unauthorized)
      return@post
    }
    if (
        (call.request.contentLength() ?: -1) !in 1L..65536L ||
            call.request.header(HttpHeaders.TransferEncoding) != null
    ) {
      call.respond(HttpStatusCode.PayloadTooLarge)
      return@post
    }
    if (!call.request.contentType().match(ContentType.Application.Json)) {
      call.respond(HttpStatusCode.UnsupportedMediaType)
      return@post
    }
    withContext(Timing.context(UUID.randomUUID().toString())) {
      Timing.measure("application") {
        val request = Timing.measure("input") { call.receive<I>() }
        val results =
            withContext(Dispatchers.IO) {
              Timing.measure("provide") { execute(request) }
            }
        Timing.measure("response") {
          call.respond(results.map { GuidelineOutput(it.id.value, it.content) })
        }
      }
    }
  }
}
