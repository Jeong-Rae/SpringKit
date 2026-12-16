package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.*;

record Actor(String name, Path executable, Path directory) {
  Actor at(Path path) {
    return new Actor(name, executable, path);
  }

  Actor opens(String id, String... options) throws Exception {
    return at(Path.of(run("space open " + id, options)));
  }

  String publish(String title, Path body) throws Exception {
    return run("review open", "--title", title, "--body-file", body.toString());
  }

  String run(String command, String... options) throws Exception {
    return invoke(true, command, options);
  }

  void denied(String expected, String command, String... options) throws Exception {
    String error = invoke(false, command, options);
    assertTrue(error.contains(expected), () -> name + " " + command + " " + error);
  }

  private String invoke(boolean success, String command, String... options) throws Exception {
    var args = new ArrayList<String>();
    args.add(executable.toString());
    args.addAll(List.of(command.split(" ")));
    args.addAll(List.of(options));
    var error = Files.createTempFile("workflow-", ".err");
    try {
      var child =
          new ProcessBuilder(args)
              .directory(directory.toFile())
              .redirectError(error.toFile())
              .start();
      child.getOutputStream().close();
      var output =
          new String(child.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)
              .stripTrailing();
      int status = child.waitFor();
      var diagnostics = Files.readString(error);
      assertEquals(
          success, status == 0, () -> name + " " + args + " exit=" + status + " " + diagnostics);
      return success ? output : diagnostics;
    } finally {
      Files.deleteIfExists(error);
    }
  }
}
