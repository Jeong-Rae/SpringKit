package com.lyghtkit.agentguidebook.cli

import java.io.PrintWriter
import java.io.StringWriter
import picocli.CommandLine
import picocli.CommandLine.Command
import picocli.CommandLine.ITypeConverter
import picocli.CommandLine.Option
import picocli.CommandLine.Parameters
import picocli.CommandLine.TypeConversionException

private enum class Operation(val nameOnWire: String) {
  SERVE("serve"),
  HTTP("http"),
  HOOK("hook"),
  INVESTIGATE("investigate"),
  SCORE("score"),
  SNAPSHOT_PLAN("snapshot-plan"),
  EVALUATE("evaluate"),
  NOTIFY("notify"),
}

private abstract class Action(val operation: Operation) {
  open fun arguments(): List<String> = emptyList()
}

@Command(
    name = "guidebook",
    description = ["인수 없이 실행하면 Codex Hook이 사용하는 로컬 서버를 시작합니다."],
)
private class Guidebook : Action(Operation.SERVE)

@Command(name = "serve", hidden = true) private class Serve : Action(Operation.SERVE)

@Command(
    name = "http",
    description = ["현재 Git 저장소의 지침을 조회하고 제공하는 로컬 HTTP 서버를 시작합니다."],
)
private class Http : Action(Operation.HTTP) {
  @Parameters(
      arity = "0..1",
      paramLabel = "<PORT>",
      defaultValue = "8787",
      converter = [Port::class],
      description = ["수신 포트. 기본값은 \${DEFAULT-VALUE}입니다."],
  )
  var port: Int = 8787

  override fun arguments() = listOf(port.toString())
}

private class Port : ITypeConverter<Int> {
  override fun convert(value: String): Int =
      value.toIntOrNull()?.takeIf { it in 0..65535 }
          ?: throw TypeConversionException("포트는 0부터 65535까지의 정수여야 합니다.")
}

@Command(name = "hook", description = ["현재 Git 저장소에 Codex PostToolUse Hook을 등록합니다."])
private class Hook : Action(Operation.HOOK)

@Command(name = "dev", description = ["지침을 조사하고 평가하는 개발 명령을 표시합니다."]) private class Development

@Command(name = "investigate", description = ["현재 저장소의 파일과 지침 정규식 일치 결과를 조사 자료로 저장합니다."])
private class Investigate : Action(Operation.INVESTIGATE)

@Command(name = "score", description = ["조사 자료의 판정과 정규식 결과를 비교해 정밀도와 재현율을 계산합니다."])
private class Score : Action(Operation.SCORE) {
  @Parameters(index = "0", paramLabel = "<DIR>", description = ["조사 자료와 판정 파일이 있는 디렉터리."])
  lateinit var directory: String

  override fun arguments() = listOf(directory)
}

@Command(name = "snapshot-plan", description = ["지정한 파일에서 편집 후 수집을 승인할 지침과 패턴을 제안합니다."])
private class SnapshotPlan : Action(Operation.SNAPSHOT_PLAN) {
  @Parameters(arity = "1..*", paramLabel = "<FILE>", description = ["조사할 저장소 파일."])
  lateinit var files: List<String>

  override fun arguments() = files
}

@Command(name = "evaluate", description = ["승인된 정규식 일치 증거를 별도 Codex 프로세스로 평가합니다."])
private class Evaluate : Action(Operation.EVALUATE) {
  @Option(
      names = ["--model"],
      required = true,
      paramLabel = "<MODEL>",
      description = ["평가에 사용할 Codex 모델."],
  )
  lateinit var model: String

  @Option(
      names = ["--run-key"],
      paramLabel = "<KEY>",
      description = ["평가 실행 식별자. 기본값은 initial입니다."],
  )
  var runKey: String? = null

  @Option(names = ["--only"], paramLabel = "<SNAPSHOT_ID>", description = ["지정한 증거만 평가합니다."])
  var snapshotId: String? = null

  @Option(
      names = ["--limit"],
      paramLabel = "<COUNT>",
      description = ["한 번에 평가할 최대 건수. 기본값은 10입니다."],
  )
  var limit: Int? = null

  override fun arguments() = buildList {
    add("--model=$model")
    runKey?.let { add("--run-key=$it") }
    snapshotId?.let { add("--only=$it") }
    limit?.let { add("--limit=$it") }
  }
}

@Command(name = "notify", description = ["발송 대기 중인 평가 결과의 집계를 메일로 보냅니다."])
private class Notify : Action(Operation.NOTIFY)

private class Help {
  @Option(names = ["-h", "--help"], usageHelp = true, description = ["이 명령의 도움말을 표시합니다."])
  var requested = false
}

internal fun resolveCommand(args: Array<String>): Int {
  val root = CommandLine(Guidebook())
  val dev = CommandLine(Development())
  root.addSubcommand(Http()).addSubcommand(Hook()).addSubcommand(dev).addSubcommand(Serve())
  for (command in listOf(::Investigate, ::Score, ::SnapshotPlan, ::Evaluate, ::Notify)) {
    dev.addSubcommand(command())
    root.addSubcommand(CommandLine(command()).apply { commandSpec.usageMessage().hidden(true) })
  }
  configureHelp(root)
  root.isExpandAtFiles = false

  val help = StringWriter()
  root.out = PrintWriter(help)
  root.executionStrategy = CommandLine.IExecutionStrategy { parsed ->
    val commandLine = parsed.asCommandLineList().last()
    if (!CommandLine.printHelpIfRequested(parsed)) {
      val action = commandLine.getCommand<Any>()
      if (action is Action) {
        writeInvocation(listOf(action.operation.nameOnWire) + action.arguments())
      } else {
        commandLine.usage(commandLine.out)
      }
    }
    0
  }
  val status = root.execute(*args)
  if (help.buffer.isNotEmpty()) writeInvocation(listOf("help", help.toString()))
  return status
}

private fun configureHelp(command: CommandLine) {
  command.addMixin("help", Help())
  command.commandSpec
      .usageMessage()
      .synopsisHeading("사용법%n")
      .parameterListHeading("%n인자%n")
      .optionListHeading("%n옵션%n")
      .commandListHeading("%n명령%n")
      .sortOptions(false)
      .width(100)
  command.subcommands.values.forEach(::configureHelp)
}

// The launcher reads NUL-separated arguments and executes the selected operation in place.
private fun writeInvocation(words: List<String>) {
  System.out.write(words.joinToString(separator = "\u0000", postfix = "\u0000").toByteArray())
}
