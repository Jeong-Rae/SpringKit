package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.infra.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class SpaceTest {
  @TempDir Path repo;

  @BeforeEach
  void setup() throws Exception {
    var c = new Commands(repo);
    c.git("init", "-b", "main");
    c.git("config", "user.name", "Tester");
    c.git("config", "user.email", "tester@example.org");
    c.git("commit", "--allow-empty", "-m", "base");
    c.git("init", "--bare", "origin.git");
    c.git("remote", "add", "origin", repo.resolve("origin.git").toString());
    c.git("push", "origin", "main");
  }

  String run(String line) throws Exception {
    return Main.execute(repo, line.split(" "));
  }

  @Test
  void open() throws Exception {
    assertThrows(Exception.class, () -> run("space open A"));
    assertEquals(run("space open A --goal G"), run("space open A"));
    assertThrows(Exception.class, () -> run("space open A --goal H"));
    assertTrue(run("space list").contains("feature/A"));
  }

  @Test
  void stack() throws Exception {
    run("space open A --goal G --stack G");
    run("space open B --goal G --after A");
    assertThrows(Exception.class, () -> run("space open C --goal G --after A"));
    run("space open C --goal G --after B");
    assertEquals("B", new Workspace(repo).get("C").after());
  }
}
