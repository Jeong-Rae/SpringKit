package com.springkit.agentguidebook.domain

import com.springkit.agentguidebook.Timing
import java.util.ArrayList
import java.util.Collections
import java.util.regex.PatternSyntaxException

class MatchCondition(patterns: Collection<String>) {
  val patterns: List<String> = Collections.unmodifiableList(ArrayList(patterns))

  private val regex: Regex?

  init {
    require(this.patterns.size <= 1) { "정규식은 최대 1개까지만 지정할 수 있습니다." }
    require(this.patterns.none(String::isBlank)) {
      "정규식은 비어 있거나 공백으로만 구성될 수 없습니다."
    }

    regex = this.patterns.singleOrNull()?.let(::compilePattern)
  }

  fun matches(source: String): Boolean = firstMatch(source) != null

  internal fun firstMatch(source: String): MatchResult? =
      Timing.measure("regex") { regex?.find(source) }

  internal fun occurrences(source: String): Sequence<MatchResult> =
      regex?.findAll(source) ?: emptySequence()

  override fun equals(other: Any?): Boolean =
      this === other || (other is MatchCondition && patterns == other.patterns)

  override fun hashCode(): Int = patterns.hashCode()

  private fun compilePattern(pattern: String): Regex =
      try {
        Timing.measure("compile") { Regex(pattern) }
      } catch (exception: PatternSyntaxException) {
        throw IllegalArgumentException("정규식 패턴이 올바르지 않습니다.", exception)
      }
}
