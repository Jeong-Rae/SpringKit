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
    Files.move(state.resolve("pr"), state.resolve("new"));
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

  @Test
  void conversation() throws Exception {
    execute("review comment create --body-file FILE");
    execute("review comment update --id 1 --body-file FILE");
    execute("review comment delete --id 1");
    execute("review reply create --id 2 --body-file FILE");
    execute("review reply update --id 3 --body-file FILE");
    execute("review reply delete --id 3");
    assertThrows(IllegalArgumentException.class, () -> execute("review reply delete --id 2"));
    assertTrue(calls().contains("issues/42/comments -X POST"));
    assertTrue(calls().contains("pulls/42/comments/2/replies -X POST"));
    for (String path : new String[] {"issues/comments/1", "pulls/comments/3"}) {
      assertTrue(calls().contains(path + " -X PATCH"));
      assertTrue(calls().contains(path + " -X DELETE"));
    }
  }

  @Test
  void decisions() throws Exception {
    Files.writeString(at.resolve("work"), "보존");
    assertEquals("A drop", execute("change drop"));
    assertTrue(run("space list").contains("drop"));
    assertThrows(IllegalStateException.class, () -> execute("change ready"));
    assertEquals("보존", Files.readString(at.resolve("work")));
    assertEquals("A keep", execute("change keep"));
    assertFalse(Files.exists(state.resolve("calls")));
    assertEquals("ready", execute("change ready"));
    assertTrue(calls().contains("pr ready 42"));
  }

  @Test
  void retryOpen() throws Exception {
    Files.move(state.resolve("pr"), state.resolve("new"));
    var failure = Files.createFile(state.resolve("fail"));
    String open = "review open --title 제목 --body-file FILE";
    assertThrows(java.io.IOException.class, () -> execute(open));
    Files.delete(failure);
    assertEquals("draft", execute(open));
    assertThrows(IllegalStateException.class, () -> execute(open));
    var file = state.resolve("pr");
    Files.writeString(
        file,
        Files.readString(file)
            .replace("\"state\":\"OPEN\"", "\"state\":\"CLOSED\",\"isDraft\":true"));
    execute(open);
    assertTrue(calls().contains("pr reopen 42"));
  }
}
