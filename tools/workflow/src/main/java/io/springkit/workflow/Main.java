package io.springkit.workflow;

import io.springkit.workflow.infra.*;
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
      var opts = new HashMap<String, String>();
      while (!a.isEmpty()) {
        String key = a.remove();
        if (!command.equals("space open")
            || !Set.of("--goal", "--after", "--stack").contains(key)
            || a.isEmpty()
            || opts.put(key, a.remove()) != null)
          throw new IllegalArgumentException("잘못된 옵션 " + key);
      }
      return switch (command) {
        case "space open" -> new OpenSpace(w).execute(id, opts);
        case "space list" -> new ListSpaces(w).execute();
        default -> throw new IllegalArgumentException(command);
      };
    }
  }
}
