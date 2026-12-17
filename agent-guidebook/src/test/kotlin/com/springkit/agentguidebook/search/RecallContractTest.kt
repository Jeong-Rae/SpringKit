package com.springkit.agentguidebook.search

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FeatureSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.writeText

class RecallContractTest :
    FeatureSpec({
      val sources = Path.of("src/test/resources/recall/sources")
      val path = "java/OrderSubmission.java"
      val contract = RecallExpectation("test", setOf(path), emptySet())
      val ids = setOf("test")
      feature("Recall 계약 검사") {
        scenario("등록한 파일만 판정한다") {
          contract.cases(sources, ids) shouldBe mapOf(sources.resolve(path) to true)
        }
        scenario("없는 지침을 거부한다") {
          shouldThrow<IllegalArgumentException> { contract.cases(sources, emptySet()) }
              .message shouldContain "test"
        }
        scenario("금지 목록의 파일도 존재해야 한다") {
          shouldThrow<IllegalArgumentException> {
                contract.copy(mustNotMatch = setOf("missing.java")).cases(sources, ids)
              }
              .message shouldContain "missing.java"
        }
        scenario("같은 파일에 상충하는 기대를 허용하지 않는다") {
          shouldThrow<IllegalArgumentException> {
                contract.copy(mustNotMatch = setOf(path)).cases(sources, ids)
              }
              .message shouldContain path
        }
        scenario("잘못된 JSON의 경로를 알린다") {
          val file = Files.createTempFile("recall", ".json")
          try {
            file.writeText("{")
            shouldThrow<IllegalArgumentException> { readExpectation(file) }.message shouldContain
                file.toString()
          } finally {
            Files.deleteIfExists(file)
          }
        }
      }
    })
