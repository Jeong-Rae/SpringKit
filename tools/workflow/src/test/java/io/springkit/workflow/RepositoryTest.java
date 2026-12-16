package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.infra.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

abstract class RepositoryTest {
  @TempDir Path repo;
  private Path executable;

  @BeforeEach
  void setup() throws Exception {
    var c = new Commands(repo);
    Files.writeString(repo.resolve(".gitignore"), "origin.git/\n.worktree/\n");
    c.git("init", "-b", "main");
    String archive = System.getProperty("workflow.archive");
    if (archive != null) {
      var unpack = Files.createDirectory(repo.resolve(".git/dist"));
      c.exec("tar", "-xzf", archive, "-C", unpack.toString());
      executable = unpack.resolve("workflow/workflow");
    }
    c.git("config", "user.name", "Tester");
    c.git("config", "user.email", "tester@example.org");
    c.git("add", ".gitignore");
    c.git("commit", "--allow-empty", "-m", "base");
    c.git("init", "--bare", "origin.git");
    c.git("remote", "add", "origin", repo.resolve("origin.git").toString());
    c.git("push", "origin", "main");
  }

  String run(String line) throws Exception {
    return runAt(repo, line);
  }

  String runAt(Path cwd, String line) throws Exception {
    if (executable == null) return Main.execute(cwd, line.split(" "));
    var args = new java.util.ArrayList<String>();
    args.add(executable.toString());
    args.addAll(java.util.List.of(line.split(" ")));
    return new Commands(cwd).exec(args.toArray(String[]::new));
  }
}
