package com.springkit.agentguidebook.provision

import com.springkit.agentguidebook.provision.sqlite.SqliteConfig
import com.springkit.agentguidebook.provision.sqlite.SqliteRepository
import com.springkit.agentguidebook.provision.sqlite.TransactionInterceptor
import com.springkit.agentguidebook.snapshot.Capture
import java.time.Clock

object Factory {
  fun fileSystem(
      config: SqliteConfig = SqliteConfig(),
      clock: Clock = Clock.systemUTC(),
  ): ProvideGuidelinesUseCase {
    val transactions = TransactionInterceptor(config)

    return ProvideGuidelinesUseCase(
        guidelineSearchService = com.springkit.agentguidebook.search.Factory.fileSystem(),
        bind = transactions::bind,
        provisionRepository = SqliteRepository(),
        clock = clock,
        capture = { request -> Capture.open(config.databasePath, request) },
    )
  }
}
