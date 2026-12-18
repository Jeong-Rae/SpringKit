package com.lyghtkit.agentguidebook.provision

import com.lyghtkit.agentguidebook.provision.sqlite.SqliteConfig
import com.lyghtkit.agentguidebook.provision.sqlite.SqliteRepository
import com.lyghtkit.agentguidebook.provision.sqlite.TransactionInterceptor
import com.lyghtkit.agentguidebook.snapshot.Capture
import java.time.Clock

object Factory {
  fun fileSystem(
      config: SqliteConfig = SqliteConfig(),
      clock: Clock = Clock.systemUTC(),
  ): ProvideGuidelinesUseCase {
    val transactions = TransactionInterceptor(config)

    return ProvideGuidelinesUseCase(
        guidelineSearchService = com.lyghtkit.agentguidebook.search.Factory.fileSystem(),
        bind = transactions::bind,
        provisionRepository = SqliteRepository(),
        clock = clock,
        capture = { request -> Capture.open(config.databasePath, request) },
    )
  }
}
