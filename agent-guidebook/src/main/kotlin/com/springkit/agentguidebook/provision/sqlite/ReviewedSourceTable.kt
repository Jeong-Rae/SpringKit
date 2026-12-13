package com.springkit.agentguidebook.provision.sqlite

import org.jetbrains.exposed.v1.core.Table

internal object ReviewedSourceTable : Table("reviewed_source") {
  val sessionId = text("session_id")
  val filepath = text("filepath")
  val contentHash = text("content_hash")

  override val primaryKey = PrimaryKey(sessionId, filepath, contentHash)
}
