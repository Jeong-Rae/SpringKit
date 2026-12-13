package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.domain.SourceFile

/** 각 메서드는 활성 UnitOfWork 경계 안에서 사용합니다. */
interface Repository {
  fun recordIfNew(sessionId: SessionId, source: SourceFile): Boolean

  fun provisions(sessionId: SessionId): List<Provision>

  fun record(provisions: Collection<Provision>)
}
