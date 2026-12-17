package io.springkit.workflow;

import io.springkit.workflow.change.*;
import io.springkit.workflow.infra.*;
import io.springkit.workflow.review.*;
import io.springkit.workflow.space.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import picocli.CommandLine;
import picocli.CommandLine.Model.*;

public final class Main {
  @FunctionalInterface
  interface Action {
    String run(Workspace w, CommandLine.ParseResult args) throws Exception;
  }

  public static void main(String[] args) {
    try {
      var cli = new CommandLine(commands()).setExpandAtFiles(false);
      var parsed = cli.parseArgs(args.length == 0 ? new String[] {"--help"} : args);
      if (CommandLine.printHelpIfRequested(parsed)) return;
      while (parsed.hasSubcommand()) parsed = parsed.subcommand();
      if (!(parsed.commandSpec().userObject() instanceof Action action)) {
        parsed.commandSpec().commandLine().usage(System.err);
        System.exit(2);
        return;
      }
      var w = new Workspace(Path.of("."));
      try (var channel =
              FileChannel.open(
                  w.dir.resolve("lock"), StandardOpenOption.WRITE, StandardOpenOption.CREATE);
          var lock = channel.lock()) {
        System.out.println(action.run(w, parsed));
      }
    } catch (Exception error) {
      System.err.println(error.getMessage());
      System.exit(1);
    }
  }

  static CommandSpec commands() {
    var root = group("workflow");
    var space = group("space");
    var review = group("review");
    var change = group("change");
    root.addSubcommand("space", space)
        .addSubcommand("review", review)
        .addSubcommand("change", change);

    bind(
        space,
        "open",
        (w, a) ->
            new OpenSpace(w)
                .execute(
                    a.matchedPositionalValue(0, null),
                    a.matchedOptionValue("--goal", null),
                    a.matchedOptionValue("--after", null),
                    a.matchedOptionValue("--stack", null)),
        PositionalParamSpec.builder().arity("1").paramLabel("ID").build(),
        optional("--goal"),
        optional("--after"),
        optional("--stack"));
    bind(space, "list", (w, a) -> new ListSpaces(w).execute());

    bind(
        review,
        "open",
        (w, a) ->
            new OpenReview(Github.current(w))
                .execute(a.matchedOptionValue("--title", null), body(a)),
        required("--title"),
        required("--body-file"));
    bind(
        review,
        "update",
        (w, a) ->
            new UpdateReview(Github.current(w))
                .execute(a.matchedOptionValue("--title", null), body(a)),
        optional("--title"),
        optional("--body-file"));
    bind(review, "show", (w, a) -> new ShowReview(Github.current(w)).execute());
    bind(review, "delete", (w, a) -> new DeleteReview(Github.current(w)).execute());
    var comment = group("comment");
    var reply = group("reply");
    review.addSubcommand("comment", comment).addSubcommand("reply", reply);
    bind(
        comment,
        "create",
        (w, a) -> conversation(w).createComment(body(a)),
        required("--body-file"));
    bind(
        comment,
        "update",
        (w, a) -> conversation(w).updateComment(id(a), body(a)),
        required("--id"),
        required("--body-file"));
    bind(comment, "delete", (w, a) -> conversation(w).deleteComment(id(a)), required("--id"));
    bind(
        reply,
        "create",
        (w, a) -> conversation(w).createReply(id(a), body(a)),
        required("--id"),
        required("--body-file"));
    bind(
        reply,
        "update",
        (w, a) -> conversation(w).updateReply(id(a), body(a)),
        required("--id"),
        required("--body-file"));
    bind(reply, "delete", (w, a) -> conversation(w).deleteReply(id(a)), required("--id"));

    bind(change, "id", (w, a) -> new IssueChangeId(w).execute());
    bind(
        change,
        "ready",
        (w, a) -> new ReadyChange(w).execute(changeId(a)),
        reviewSelector(),
        optional("--id"));
    bind(change, "keep", (w, a) -> new KeepChange(w).execute(changeId(a)), changeArg());
    bind(change, "drop", (w, a) -> new DropChange(w).execute(changeId(a)), changeArg());
    bind(
        change,
        "finish",
        (w, a) -> new FinishChange(w).execute(changeId(a)),
        reviewSelector(),
        optional("--id"));
    return root;
  }

  private static PositionalParamSpec changeArg() {
    return PositionalParamSpec.builder().arity("0..1").paramLabel("CHANGE_ID").build();
  }

  private static PositionalParamSpec reviewSelector() {
    return PositionalParamSpec.builder().arity("0..1").paramLabel("CHANGE_ID|BRANCH|PR").build();
  }

  private static String changeId(CommandLine.ParseResult args) {
    String positional = args.matchedPositionalValue(0, null);
    if (positional != null && args.hasMatchedOption("--id"))
      throw new IllegalArgumentException("Change ID는 한 번만 지정하세요");
    return positional == null ? id(args) : positional;
  }

  private static CommandSpec group(String name) {
    return help(CommandSpec.create().name(name));
  }

  private static CommandSpec help(CommandSpec spec) {
    return spec.addOption(
        OptionSpec.builder("-h", "--help").usageHelp(true).description("사용법 표시").build());
  }

  private static void bind(CommandSpec parent, String name, Action action, ArgSpec... args) {
    var spec = help(CommandSpec.wrapWithoutInspection(action).name(name));
    for (var arg : args) spec.add(arg);
    parent.addSubcommand(name, spec);
  }

  private static OptionSpec optional(String key) {
    return OptionSpec.builder(key).type(String.class).build();
  }

  private static OptionSpec required(String key) {
    return OptionSpec.builder(key).type(String.class).required(true).build();
  }

  private static String body(CommandLine.ParseResult args) {
    return args.matchedOptionValue("--body-file", null);
  }

  private static String id(CommandLine.ParseResult args) {
    return args.matchedOptionValue("--id", null);
  }

  private static Conversation conversation(Workspace w) throws Exception {
    return new Conversation(Github.current(w));
  }
}
