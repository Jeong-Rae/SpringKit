interface Repository {
  fun recordIfNew(sessionId: SessionId, source: SourceFile): Boolean

  fun provisions(sessionId: SessionId): List<Provision>

  fun record(provisions: Collection<Provision>)
}
