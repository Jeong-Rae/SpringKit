package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.infra.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class ReviewTest extends RepositoryTest {
  Path at, state;

  @BeforeEach
  void change() throws Exception {
    at = Path.of(run("space open A --goal G"));
    state = Files.createDirectory(repo.resolve(".git/mock"));
    var cmd = new Commands(at);
    cmd.git("remote", "set-url", "origin", "https://github.com/example/project.git");
    cmd.git("remote", "set-url", "--push", "origin", repo.resolve("origin.git").toString());
    Files.writeString(
        state.resolve("pr"),
        """
 {"number":42,"state":"OPEN","headRefName":"feature/A","isCrossRepository":false,"title":"[A] 제목","body":"Goal: G"}
 """);
    Files.writeString(state.resolve("body"), "내용");
  }

  String execute(String args) throws Exception {
    return Main.execute(at, args.replace("FILE", state.resolve("body").toString()).split(" "));
  }

  String calls() throws Exception {
    return Files.readString(state.resolve("calls"));
  }

  @Test
  void lifecycle() throws Exception {
    assertEquals("draft", execute("review open --title 제목 --body-file FILE"));
    assertTrue(
        calls().contains("--draft --head feature/A --base main --title [A] 제목 --body Goal: G"));
    assertTrue(execute("review update --title 수정").contains("diff"));
    assertTrue(calls().contains("edit 42 --title [A] 수정"));
    assertTrue(execute("review show").contains("diff"));
    assertTrue(calls().contains("statusCheckRollup"));
    assertEquals("closed", execute("review delete"));
    assertTrue(Files.isDirectory(at));
  }

  @Test
  void mismatch() throws Exception {
    var file = state.resolve("pr");
    Files.writeString(file, Files.readString(file).replace("Goal: G", "Goal: X"));
    assertThrows(IllegalArgumentException.class, () -> execute("review delete"));
    assertFalse(calls().contains("pr close"));
  }
}
