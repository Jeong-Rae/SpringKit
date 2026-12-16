package com.springkit.agentguidebook.provision.sqlite

import com.springkit.agentguidebook.Timing
import com.springkit.agentguidebook.provision.Transactional
import kotlin.reflect.KFunction1
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

internal class TransactionInterceptor(private val config: SqliteConfig) {
  fun <R, T> bind(action: KFunction1<R, T>): (R) -> T {
    require(action.annotations.any { it is Transactional }) { "트랜잭션 경계에 @Transactional 선언이 필요합니다." }
    return { request ->
      check(TransactionManager.currentOrNull() == null) { "중첩 트랜잭션을 지원하지 않습니다." }
      val database = Timing.measure("database") { config.openDatabase() }
      try {
        transaction(db = database) {
          maxAttempts = 1
          Timing.measure("schema") { config.initializeSchema() }
          action(request)
        }
      } finally {
        TransactionManager.closeAndUnregister(database)
      }
    }
  }
}
