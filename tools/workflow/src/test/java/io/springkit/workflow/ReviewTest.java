package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.infra.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class ReviewTest extends RepositoryTest {
  Path at, state;

  @BeforeEach
  void change() throws Exception {
    developer = developer.opens("A", "--goal", "G");
    at = developer.directory();
    maintainer = maintainer.at(at);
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
    return developer.run(args.replace("FILE", state.resolve("body").toString()));
  }

  String calls() throws Exception {
    return Files.readString(state.resolve("calls"));
  }

  @Test
  void developerPublishesRevisesAndWithdrawsDraft() throws Exception {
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
    developer.denied("PR과 Change", "review delete");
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
    developer.denied("PR 또는 댓글", "review reply delete --id 2");
    assertTrue(calls().contains("issues/42/comments -X POST"));
    assertTrue(calls().contains("pulls/42/comments/2/replies -X POST"));
    for (String path : new String[] {"issues/comments/1", "pulls/comments/3"}) {
      assertTrue(calls().contains(path + " -X PATCH"));
      assertTrue(calls().contains(path + " -X DELETE"));
    }
  }

  @Test
  void maintainerKeepsDiscardedWorkBeforeRequestingReview() throws Exception {
    Files.writeString(at.resolve("work"), "보존");
    assertEquals("A drop", maintainer.run("change drop"));
    assertTrue(maintainer.run("space list").contains("drop"));
    maintainer.denied("폐기", "change ready");
    assertEquals("보존", Files.readString(at.resolve("work")));
    assertEquals("A keep", maintainer.run("change keep"));
    assertFalse(Files.exists(state.resolve("calls")));
    assertEquals("ready", maintainer.run("change ready"));
    assertTrue(calls().contains("pr ready 42"));
  }

  @Test
  void retryOpen() throws Exception {
    Files.move(state.resolve("pr"), state.resolve("new"));
    var failure = Files.createFile(state.resolve("fail"));
    String open = "review open --title 제목 --body-file FILE";
    developer.denied("gh pr", open.replace("FILE", state.resolve("body").toString()));
    Files.delete(failure);
    assertEquals("draft", execute(open));
    developer.denied("기존 PR", open.replace("FILE", state.resolve("body").toString()));
    var file = state.resolve("pr");
    Files.writeString(
        file,
        Files.readString(file)
            .replace("\"state\":\"OPEN\"", "\"state\":\"CLOSED\",\"isDraft\":true"));
    execute(open);
    assertTrue(calls().contains("pr reopen 42"));
  }
}
