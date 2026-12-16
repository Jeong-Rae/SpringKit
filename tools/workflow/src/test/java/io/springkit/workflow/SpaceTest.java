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
}
