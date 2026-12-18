plugins {
  `java-library`
  kotlin("jvm")
}

kotlin { jvmToolchain(24) }

dependencies {
  testImplementation("io.kotest:kotest-assertions-core:6.2.4")
  testImplementation("io.kotest:kotest-runner-junit5:6.2.4")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.0.3")
}

tasks.test { useJUnitPlatform() }
