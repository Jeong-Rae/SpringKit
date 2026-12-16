package io.springkit.workflow;

import io.springkit.workflow.change.*;
import io.springkit.workflow.infra.*;
import io.springkit.workflow.review.*;
import io.springkit.workflow.space.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;

public class Main {
  public static void main(String[] args) {
    try {
      System.out.println(execute(Path.of("."), args));
    } catch (Exception error) {
      System.err.println(error.getMessage());
      System.exit(1);
    }
  }

  public static String execute(Path cwd, String... args) throws Exception {
    if (args.length == 0 || args[0].equals("--help"))
      return "workflow space open ID [--goal GOAL] [--stack ID] [--after ID] | space list";
    var w = new Workspace(cwd);
    try (var f =
            FileChannel.open(
                w.dir.resolve("lock"), StandardOpenOption.WRITE, StandardOpenOption.CREATE);
        var lock = f.lock()) {
      var a = new ArrayDeque<>(List.of(args));
      String command = a.remove() + " " + a.remove();
      if (command.equals("review comment") || command.equals("review reply"))
        command += " " + a.remove();
      String id = command.equals("space open") ? a.remove() : null;
      var allowed =
          switch (command) {
            case "change finish" -> Set.of("--id");
            case "space open" -> Set.of("--goal", "--after", "--stack");
            case "review open", "review update" -> Set.of("--title", "--body-file");
            case "review comment create" -> Set.of("--body-file");
            case "review comment update" -> Set.of("--id", "--body-file");
            case "review comment delete" -> Set.of("--id");
            case "review reply create" -> Set.of("--id", "--body-file");
            case "review reply update" -> Set.of("--id", "--body-file");
            case "review reply delete" -> Set.of("--id");
            default -> Set.of();
          };
      var opts = new HashMap<String, String>();
      while (!a.isEmpty()) {
        String key = a.remove();
        if (!allowed.contains(key) || a.isEmpty() || opts.put(key, a.remove()) != null)
          throw new IllegalArgumentException("잘못된 옵션 " + key);
      }
      if (!command.equals("change finish")
          && !command.equals("space open")
          && !command.equals("review update")
          && !opts.keySet().containsAll(allowed))
        throw new IllegalArgumentException("필수 옵션 " + allowed);
      return switch (command) {
        case "space open" -> new OpenSpace(w).execute(id, opts);
        case "space list" -> new ListSpaces(w).execute();
        case "review open" ->
            new OpenReview(Github.current(w)).execute(opts.get("--title"), opts.get("--body-file"));
        case "review update" ->
            new UpdateReview(Github.current(w))
                .execute(opts.get("--title"), opts.get("--body-file"));
        case "review show" -> new ShowReview(Github.current(w)).execute();
        case "review delete" -> new DeleteReview(Github.current(w)).execute();
        case "review comment create" ->
            new Conversation(Github.current(w)).createComment(opts.get("--body-file"));
        case "review comment update" ->
            new Conversation(Github.current(w))
                .updateComment(opts.get("--id"), opts.get("--body-file"));
        case "review comment delete" ->
            new Conversation(Github.current(w)).deleteComment(opts.get("--id"));
        case "review reply create" ->
            new Conversation(Github.current(w))
                .createReply(opts.get("--id"), opts.get("--body-file"));
        case "review reply update" ->
            new Conversation(Github.current(w))
                .updateReply(opts.get("--id"), opts.get("--body-file"));
        case "review reply delete" ->
            new Conversation(Github.current(w)).deleteReply(opts.get("--id"));
        case "change ready" -> new ReadyChange(Github.current(w)).execute();
        case "change keep" -> new KeepChange(w).execute();
        case "change drop" -> new DropChange(w).execute();
        case "change finish" -> new FinishChange(w).execute(opts.get("--id"));
        default -> throw new IllegalArgumentException(command);
      };
    }
  }
}
