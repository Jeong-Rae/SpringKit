package io.springkit.workflow;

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
      String id = command.equals("space open") ? a.remove() : null;
      var allowed =
          switch (command) {
            case "space open" -> Set.of("--goal", "--after", "--stack");
            case "review open", "review update" -> Set.of("--title", "--body-file");
            default -> Set.of();
          };
      var opts = new HashMap<String, String>();
      while (!a.isEmpty()) {
        String key = a.remove();
        if (!allowed.contains(key) || a.isEmpty() || opts.put(key, a.remove()) != null)
          throw new IllegalArgumentException("잘못된 옵션 " + key);
      }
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
        default -> throw new IllegalArgumentException(command);
      };
    }
  }
}
