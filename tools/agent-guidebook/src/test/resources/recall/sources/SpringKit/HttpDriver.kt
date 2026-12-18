internal class HttpDriver(private val project: ProvisionProject) : ProvisionDriver {
  private val token = UUID.randomUUID().toString()
  val config = SqliteConfig(project.cwd.resolve("history.sqlite"))
  private val server = localHttp(project.cwd, 0, token, config).start()
  private val port = runBlocking { server.engine.resolvedConnectors().single().port }
  private val client = HttpClient.newHttpClient()
