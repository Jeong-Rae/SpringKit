package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.infra.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class SpaceTest extends RepositoryTest {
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

  @Test
  void lateStack() throws Exception {
    var first = Path.of(run("space open C-101 --goal G-10"));
    var cmd = new Commands(first);
    cmd.git("commit", "--allow-empty", "-m", "first");
    run("space open C-102 --goal G-10 --after C-101");
    run("space open C-103 --goal G-10");
    var w = new Workspace(repo);
    assertEquals("C-101", w.get("C-101").stack());
    assertEquals(cmd.git("rev-parse", "main"), cmd.git("rev-parse", "stack/C-101"));
    assertEquals(cmd.git("rev-parse", "HEAD"), cmd.git("rev-parse", "feature/C-102"));
    assertEquals(cmd.git("rev-parse", "main"), cmd.git("rev-parse", "feature/C-103"));
  }

  @Test
  void rollback() throws Exception {
    var cmd = new Commands(repo);
    cmd.git("branch", "feature/A");
    assertThrows(java.io.IOException.class, () -> run("space open A --goal G --stack G"));
    assertEquals("", cmd.git("branch", "--list", "stack/G"));
    assertEquals("", run("space list"));
  }

  @Test
  void concurrentOpen() throws Exception {
    try (var workers = java.util.concurrent.Executors.newFixedThreadPool(2)) {
      var tasks = new java.util.ArrayList<java.util.concurrent.Future<Commands.Result>>();
      for (int i = 0; i < 2; i++)
        tasks.add(
            workers.submit(
                () ->
                    new Commands(repo)
                        .run(
                            "java",
                            "-cp",
                            System.getProperty("workflow.classpath"),
                            Main.class.getName(),
                            "space",
                            "open",
                            "A",
                            "--goal",
                            "G")));
      for (var task : tasks) assertEquals(0, task.get().status());
      assertEquals(1, run("space list").lines().count());
    }
  }

  @Test
  void target() throws Exception {
    assertEquals("main", new Workspace(repo).target);
    new Commands(repo).git("config", "--local", "workflow.target", "develop");
    assertEquals("develop", new Workspace(repo).target);
    Files.writeString(repo.resolve(".workflow.properties"), "target=integration\n");
    assertEquals("integration", new Workspace(repo).target);
  }
}
