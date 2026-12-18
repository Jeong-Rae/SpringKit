class ProvisionAcceptanceTest :
    FeatureSpec({
      for ((name, create) in drivers) {
        feature("$name 지침 제공") {
          scenario("같은 세션에는 변경 후 새로 적용되는 지침만 제공한다") {
            withProvisionProject { project ->
              val developer = Developer(project)
              developer.writes("service-rule", "OrderService")
              developer.writes("audit-rule", "Audit")
              create(project).use { driver ->
                val agent = CodingAgent(project, driver, "session-a")
                agent.review() shouldProvide listOf("service-rule")
                agent.review() shouldProvide emptyList()
                developer.changesService("class OrderService : Audit")
