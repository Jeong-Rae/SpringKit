package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.infra.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

abstract class RepositoryTest {
  @TempDir Path repo;
  Actor developer, maintainer;

  @BeforeEach
  void setup() throws Exception {
    var c = new Commands(repo);
    Files.writeString(repo.resolve(".gitignore"), "origin.git/\n.worktree/\n");
    c.git("init", "-b", "main");
    Path executable;
    String archive = System.getProperty("workflow.archive");
    if (archive != null) {
      var unpack = Files.createDirectory(repo.resolve(".git/dist"));
      c.exec("tar", "-xzf", archive, "-C", unpack.toString());
      executable = unpack.resolve("workflow/workflow");
    } else executable = Path.of(System.getProperty("workflow.executable"));
    developer = new Actor("개발자", executable, repo);
    maintainer = new Actor("관리자", executable, repo);
    c.git("config", "user.name", "Tester");
    c.git("config", "user.email", "tester@example.org");
    c.git("add", ".gitignore");
    c.git("commit", "--allow-empty", "-m", "base");
    c.git("init", "--bare", "origin.git");
    c.git("remote", "add", "origin", repo.resolve("origin.git").toString());
    c.git("push", "origin", "main");
  }
}
