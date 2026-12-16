plugins {
  application
  kotlin("plugin.serialization") version "2.3.21"
  kotlin("jvm") version "2.3.21"
  id("com.diffplug.spotless") version "8.10.2"
}

group = "com.springkit.agentguidebook"

version = "0.0.1-SNAPSHOT"

layout.buildDirectory.set(
    layout.projectDirectory
        .dir("../tools/agent-guidebook/build")
        .asFile
        .toPath()
        .normalize()
        .toFile(),
)

application {
  mainClass.set("com.springkit.agentguidebook.provision.codex.MainKt")
}

distributions {
  main {
    contents {
      from("../tools/agent-guidebook/bin/post-tool-use.sh") {
        into("hooks")
        filePermissions {
          unix("rwxr-xr-x")
        }
      }
      from("../tools/agent-guidebook/bin/hooks.example.json") {
        into("hooks")
      }
    }
  }
}

repositories {
  mavenCentral()
}

java {
  toolchain {
    languageVersion = JavaLanguageVersion.of(17)
  }
}

kotlin {
  compilerOptions {
    freeCompilerArgs.addAll(
        "-Xjdk-release=17",
        "-Xjsr305=strict",
        "-Xannotation-default-target=param-property",
    )
  }
}

dependencies {
  implementation(kotlin("reflect"))
  implementation("org.tomlj:tomlj:1.1.1")
  implementation(platform("io.ktor:ktor-bom:3.4.4"))
  implementation("io.ktor:ktor-server-cio")
  implementation("io.ktor:ktor-server-content-negotiation")
  implementation("io.ktor:ktor-server-status-pages")
  implementation("io.ktor:ktor-serialization-kotlinx-json")
  implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")
  implementation("org.eclipse.jgit:org.eclipse.jgit:7.8.0.202609011348-r")
  runtimeOnly("org.slf4j:slf4j-nop:2.0.18")
  implementation("org.jetbrains.exposed:exposed-core:1.6.0")
  implementation("org.jetbrains.exposed:exposed-jdbc:1.6.0")
  implementation("org.xerial:sqlite-jdbc:3.53.4.0")
  implementation("org.yaml:snakeyaml:2.6")

  testImplementation("io.kotest:kotest-assertions-core:6.2.4")
  testImplementation("io.kotest:kotest-runner-junit5:6.2.4")
  testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
  useJUnitPlatform()
  inputs.dir("../.agents/guides")
  dependsOn(tasks.named("installDist"))
  systemProperty(
      "agentGuidebook.applicationExecutable",
      layout.buildDirectory
          .file("install/agent-guidebook/bin/agent-guidebook")
          .get()
          .asFile
          .absolutePath,
  )
  systemProperty("agentGuidebook.testRuntimeClasspath", sourceSets["test"].runtimeClasspath.asPath)
}

spotless {
  isEnforceCheck = false

  kotlin {
    target("src/*/kotlin/**/*.kt")
    ktfmt("0.63").metaStyle()
  }

  kotlinGradle {
    target("**/*.gradle.kts")
    targetExclude("**/.gradle/**", "**/build/**")
    ktfmt("0.63").metaStyle()
  }
}

tasks.register<Exec>("nativeClient") {
  dependsOn("installDist")
  val installation = layout.buildDirectory.dir("install/agent-guidebook")
  val binary = layout.buildDirectory.file("guidebook-client")
  inputs.dir(installation)
  outputs.file(binary)
  commandLine(
      "native-image",
      "-Ob",
      "-march=compatibility",
      "--no-fallback",
      "-J-Xmx2400m",
      "--parallelism=2",
      "-cp",
      installation.get().dir("lib").asFile.absolutePath + "/*",
      "-o",
      binary.get().asFile.absolutePath,
      "com.springkit.agentguidebook.provision.codex.SocketClient",
  )
}

tasks.register<Tar>("releaseTar") {
  dependsOn("nativeClient")
  archiveFileName.set("agent-guidebook-linux-x64.tar.gz")
  compression = Compression.GZIP
  filesMatching(
      listOf("**/*.sh", "**/guidebook", "**/bin/agent-guidebook", "**/guidebook-client")
  ) {
    permissions { unix("rwxr-xr-x") }
  }
  destinationDirectory.set(layout.buildDirectory.dir("distributions"))
  into("agent-guidebook") {
    from("../tools/agent-guidebook/bin") {
      into("bin")
      include(
          "guidebook",
          "install-local.sh",
          "java-min-version",
          "score.py",
          "snapshot_worker.py",
          "snapshot_mail.py",
          "inspect-db.sh",
      )
    }
    from(layout.buildDirectory.dir("install/agent-guidebook")) {
      into("build/install/agent-guidebook")
    }
    from(layout.buildDirectory.file("guidebook-client")) {
      into("build")
    }
    from("README.md")
  }
}
