package com.springkit.agentguidebook.provision.sqlite

import com.springkit.agentguidebook.Timing
import com.springkit.agentguidebook.domain.GuidelineId
import com.springkit.agentguidebook.domain.SourceFile
import com.springkit.agentguidebook.provision.Provision
import com.springkit.agentguidebook.provision.Repository
import com.springkit.agentguidebook.provision.SessionId
import java.security.MessageDigest
import java.time.Instant
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.selectAll

class SqliteRepository : Repository {
  override fun recordIfNew(sessionId: SessionId, source: SourceFile): Boolean {
    val hash =
        Timing.measure("hash") {
          MessageDigest.getInstance("SHA-256").digest(source.content.toByteArray())
        }
    return ReviewedSourceTable.insertIgnore {
          it[ReviewedSourceTable.sessionId] = sessionId.value
          it[filepath] = source.filepath.toString()
          it[contentHash] = hash.toHexString()
        }
        .insertedCount == 1
  }

  override fun provisions(sessionId: SessionId): List<Provision> =
      ProvisionTable.selectAll()
          .where { ProvisionTable.sessionId eq sessionId.value }
          .map(::restoreProvision)

  override fun record(provisions: Collection<Provision>) {
    for (provision in provisions) {
      ProvisionTable.insert {
        it[ProvisionTable.sessionId] = provision.sessionId.value
        it[ProvisionTable.guidelineId] = provision.guidelineId.value
        it[ProvisionTable.providedAt] = provision.providedAt.toString()
      }
    }
  }

  private fun restoreProvision(row: ResultRow): Provision =
      Provision(
          SessionId(row[ProvisionTable.sessionId]),
          GuidelineId(row[ProvisionTable.guidelineId]),
          Instant.parse(row[ProvisionTable.providedAt]),
      )
}
