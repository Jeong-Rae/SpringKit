package com.springkit.agentguidebook.search

import com.springkit.agentguidebook.search.filesystem.GuidelineReader
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.Path

class RecallTest :
    FeatureSpec({
      val root = Path.of("../..").toAbsolutePath().normalize()
      val corpus = root.resolve("tools/agent-guidebook/src/test/resources/recall")
      val sources = corpus.resolve("sources")
      val guidelines = GuidelineReader().read(root.resolve(".agents/guides"))
      val byId = guidelines.associateBy { it.id.value }
      val contracts =
          Files.walk(corpus.resolve("expectations")).use { files ->
            files
                .filter { Files.isRegularFile(it) && it.toString().endsWith(".json") }
                .sorted()
                .toList()
          }
      require(contracts.isNotEmpty()) { "Recall 계약이 없습니다: $corpus" }
      val expectations = contracts.associateWith(::readExpectation)
      feature("운영 지침별 계약") {
        scenario("검색 정규식이 있는 모든 운영 지침에 필수 매칭과 금지 매칭 사례가 있습니다") {
          val active =
              guidelines.filter { it.match.patterns.isNotEmpty() }.map { it.id.value }.toSet()
          val covered =
              expectations.values
                  .groupBy { it.guidelineId }
                  .filterValues { cases ->
                    cases.any { it.mustMatch.isNotEmpty() } &&
                        cases.any { it.mustNotMatch.isNotEmpty() }
                  }
          covered.keys shouldBe active
        }
      }
      for ((file, contract) in expectations) {
        val cases = contract.cases(sources, byId.keys)
        val id = contract.guidelineId
        val drivers = recallDrivers(contract.repository, guidelines)
        feature("$id (${corpus.relativize(file)})") {
          for ((path, expected) in cases) {
            val outcome = if (expected) "포함한다" else "제외한다"
            for ((name, driver) in drivers) {
              scenario("[$name] ${sources.relativize(path)} 변경 시 $id 지침을 $outcome") {
                withRecallProject { project ->
                  val developer = Developer(project)
                  val agent = CodingAgent(project, driver)

                  val change = developer.changes(path)
                  val received = agent.review(change)

                  if (expected) received shouldContain id else received shouldNotContain id
                }
              }
            }
          }
        }
      }
    })
