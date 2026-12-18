plugins {
  kotlin("jvm") version "2.2.21" apply false
  id("com.diffplug.spotless") version "8.10.2"
}

allprojects {
  group = "io.springkit.restdocs"
  version = "0.0.1-SNAPSHOT"
  repositories { mavenCentral() }
}

spotless {
  providers
      .gradleProperty("spotlessRatchetFrom")
      .orElse(providers.environmentVariable("SPOTLESS_RATCHET_FROM"))
      .orNull
      ?.let { ratchetFrom(it) }
  kotlin {
    target("*/src/*/kotlin/**/*.kt")
    ktfmt("0.63").metaStyle()
  }
  kotlinGradle {
    target("*.gradle.kts", "*/*.gradle.kts")
    ktfmt("0.63").metaStyle()
  }
}
