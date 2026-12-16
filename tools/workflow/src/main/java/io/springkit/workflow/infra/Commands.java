package io.springkit.workflow.infra;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public record Commands(Path cwd) {
  public record Result(int status, String output) {}

  public Result run(String... args) throws Exception {
    var pb =
        new ProcessBuilder(args)
            .directory(cwd.toFile())
            .redirectError(ProcessBuilder.Redirect.INHERIT);
    pb.environment().put("GIT_TERMINAL_PROMPT", "0");
    pb.environment().put("GH_PROMPT_DISABLED", "1");
    var p = pb.start();
    p.getOutputStream().close();
    String out =
        new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).stripTrailing();
    return new Result(p.waitFor(), out);
  }

  public String exec(String... args) throws Exception {
    var r = run(args);
    if (r.status() != 0) throw new IOException(args[0] + " " + args[1] + " 실패 " + r.output());
    return r.output();
  }

  public String git(String... args) throws Exception {
    var cmd = new ArrayList<String>();
    cmd.add("git");
    cmd.addAll(List.of(args));
    return exec(cmd.toArray(String[]::new));
  }
}
