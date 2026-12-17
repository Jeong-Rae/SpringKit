package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.infra.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class FinishTest extends RepositoryTest {
  Path state, at;
  Commands main;
  String head, squash;

  void prepare(boolean stack) throws Exception {
    main = new Commands(repo);
    at = Path.of(developer.run("space open A --goal G" + (stack ? " --stack G" : "")));
    state = Files.createDirectory(repo.resolve(".git/mock"));
    var cmd = new Commands(at);
    Files.writeString(
        at.resolve("gradlew"),
        """
 #!/bin/sh
 echo "$1" >> .git/mock/tasks
 test ! -f .git/mock/fail
 """);
    at.resolve("gradlew").toFile().setExecutable(true);
    cmd.git("add", "gradlew");
    cmd.git("commit", "-m", "Feature: 작업");
    head = cmd.git("rev-parse", "HEAD");
    cmd.git("push", "origin", "feature/A");
    squash = cmd.git("commit-tree", "HEAD^{tree}", "-p", "main", "-m", "[A] 제목");
    Files.writeString(state.resolve("squash"), squash);
    String url = "https://github.com/example/project.git";
    cmd.git("remote", "set-url", "origin", url);
    cmd.git("config", "url." + repo.resolve("origin.git") + ".insteadOf", url);
    String open =
        """
 {"number":101,"state":"OPEN","headRefName":"feature/A","isCrossRepository":false,"title":"[A] 제목","body":"Goal: G","baseRefName":"main","headRefOid":"%s","reviewDecision":"APPROVED","isDraft":false,"mergeCommit":{"oid":"%s"}}
 """
            .formatted(head, squash);
    Files.writeString(state.resolve("pr"), open);
    Files.writeString(state.resolve("merged"), open.replace("OPEN", "MERGED"));
    Files.writeString(state.resolve("checks"), "[{\"bucket\":\"pass\"}]");
  }

  String finish() throws Exception {
    return maintainer.at(at).run("change finish");
  }

  @Test
  void maintainerCannotMergeWithFailedChecksOrLocalChanges() throws Exception {
    prepare(false);
    Files.writeString(state.resolve("checks"), "[{\"bucket\":\"fail\",\"name\":\"package\"}]");
    maintainer.at(at).denied("실패한 CI 검사: package", "change finish");
    assertFalse(Files.readString(state.resolve("calls")).contains("pr merge"));
    assertTrue(
        main.git("ls-remote", "origin", "refs/heads/main")
            .startsWith(main.git("rev-parse", "main")));
    Files.writeString(at.resolve("dirty"), "보존");
    maintainer.at(at).denied("미커밋", "change finish");
    assertTrue(Files.isDirectory(at));
  }

  @Test
  void maintainerMustWaitForApprovalAfterRetargeting() throws Exception {
    prepare(true);
    var file = state.resolve("pr");
    var initial = Files.readString(file);
    Files.writeString(file, initial.replace("main", "stack/G"));
    assertTrue(finish().contains("PR 대상"));
    assertTrue(Files.readString(state.resolve("calls")).contains("pr edit 101 --base main"));
    Files.writeString(file, initial.replace("APPROVED", "CHANGES_REQUESTED"));
    maintainer.at(at).denied("리뷰 승인", "change finish");
    Files.writeString(file, initial.replace("isDraft\":false", "isDraft\":true"));
    maintainer.at(at).denied("리뷰 승인", "change finish");
    assertFalse(Files.readString(state.resolve("calls")).contains("pr merge"));
  }

  @Test
  void maintainerResumesAfterBuildFailureWithoutMergingTwice() throws Exception {
    prepare(false);
    var fail = Files.createFile(state.resolve("fail"));
    maintainer.at(at).denied("gradlew spotlessApply", "change finish");
    assertTrue(Files.exists(at));
    assertEquals(squash, main.git("rev-parse", "HEAD"));
    Files.delete(fail);
    assertEquals("A " + squash, maintainer.run("change finish 101"));
    assertFalse(Files.exists(at));
    assertEquals("", developer.run("space list"));
    assertEquals("", main.git("ls-remote", "origin", "refs/heads/feature/A"));
    assertEquals(
        1,
        Files.readAllLines(state.resolve("calls")).stream()
            .filter(s -> s.startsWith("pr merge"))
            .count());
    assertEquals(
        "spotlessApply\nspotlessApply\ntest\nbuild\n", Files.readString(state.resolve("tasks")));
  }

  void renamePublishedBranch(String remoteHead) throws Exception {
    main.git("push", "origin", ":refs/heads/feature/A", remoteHead + ":refs/heads/feature/legacy");
    for (String name : new String[] {"pr", "merged"}) {
      var file = state.resolve(name);
      Files.writeString(
          file,
          Files.readString(file).replace("feature/A", "feature/legacy").replace(head, remoteHead));
    }
  }

  @Test
  void maintainerLinksLegacyBranchAndRetriesByChangeId() throws Exception {
    prepare(false);
    var remoteHead = main.git("commit-tree", head + "^{tree}", "-p", "main", "-m", "Published");
    renamePublishedBranch(remoteHead);
    var fail = Files.createFile(state.resolve("fail"));
    maintainer.denied("gradlew spotlessApply", "change finish feature/legacy");
    assertTrue(Files.readString(repo.resolve(".git/workflow/A.json")).contains("\"prNumber\":101"));
    Files.delete(fail);
    assertEquals("A " + squash, maintainer.run("change finish A"));
    assertFalse(Files.exists(at));
    assertEquals("", main.git("ls-remote", "origin", "refs/heads/feature/legacy"));
    assertEquals("", developer.run("space list"));
  }

  @Test
  void maintainerRejectsUnpublishedChangesWhenSelectingPullRequestByNumber() throws Exception {
    prepare(false);
    renamePublishedBranch(main.git("rev-parse", "main"));
    maintainer.denied("게시되지 않은 변경", "change finish 101");
    assertFalse(Files.readString(state.resolve("calls")).contains("pr merge"));
    assertTrue(Files.exists(at));
    assertFalse(Files.readString(repo.resolve(".git/workflow/A.json")).contains("prNumber"));
  }

  @Test
  void maintainerRejectsPullRequestWithDifferentGoal() throws Exception {
    prepare(false);
    var file = state.resolve("pr");
    Files.writeString(file, Files.readString(file).replace("Goal: G", "Goal: OTHER"));
    maintainer.denied("PR과 Change 불일치", "change finish #101");
    assertFalse(Files.readString(state.resolve("calls")).contains("pr merge"));
  }

  @Test
  void maintainerFindsTheSameLegacyPullRequestForReadyAndFinish() throws Exception {
    prepare(false);
    renamePublishedBranch(head);
    var pr = state.resolve("pr");
    var draft = Files.readString(pr).replace("\"isDraft\":false", "\"isDraft\":true");

    Files.writeString(pr, draft);
    assertEquals("ready", maintainer.run("change ready #101"));

    Files.writeString(pr, draft);
    assertEquals("ready", maintainer.run("change ready A"));
    assertEquals("A " + squash, maintainer.run("change finish A"));
  }

  @Test
  void ownerFinishesOwnChangeWhenTheFailedCheckIsResolved() throws Exception {
    prepare(false);
    var owner = new Actor("저장소 소유자", maintainer.executable(), repo);
    stageOwnerDraft();

    assertEquals("draft", owner.at(at).publish("제목", state.resolve("description.md")));
    owner.denied("리뷰 승인", "change finish A");

    var publishedHead = main.git("commit-tree", head + "^{tree}", "-p", "main", "-m", "Published");
    renamePublishedBranch(publishedHead);
    assertEquals("ready", owner.run("change ready feature/legacy"));
    owner.denied("실패한 CI 검사: package", "change finish A");
    assertNotEquals(squash, main.git("rev-parse", "main"));

    Files.writeString(state.resolve("checks"), "[{\"bucket\":\"pass\"}]");
    assertEquals("A " + squash, owner.run("change finish A"));
    assertEquals(squash, main.git("rev-parse", "main"));
    assertTrue(main.git("ls-remote", "origin", "refs/heads/main").startsWith(squash));
    assertEquals("", main.git("ls-remote", "origin", "refs/heads/feature/legacy"));
    assertFalse(Files.exists(at));
    assertEquals("", owner.run("space list"));
  }

  @Test
  void maintainerFinishesWithoutRegisteredChecks() throws Exception {
    prepare(false);
    Files.writeString(state.resolve("checks"), "[]");

    assertEquals("A " + squash, maintainer.run("change finish A"));
    assertFalse(Files.readString(state.resolve("calls")).contains("pr checks"));
  }

  @Test
  void maintainerFinishesWithSkippedPendingAndCancelledChecks() throws Exception {
    prepare(false);
    Files.writeString(
        state.resolve("checks"),
        """
        [{"bucket":"pass","name":"package"},
         {"bucket":"skipping","name":"draft-release"},
         {"bucket":"pending","name":"lint"},
         {"bucket":"cancel","name":"report"}]
        """);

    assertEquals("A " + squash, maintainer.run("change finish A"));
  }

  private void stageOwnerDraft() throws Exception {
    var pr = state.resolve("pr");
    var draft =
        Files.readString(pr)
            .replace("\"isDraft\":false", "\"isDraft\":true")
            .replace(
                "\"reviewDecision\":\"APPROVED\"",
                "\"reviewDecision\":\"\",\"author\":{\"id\":\"owner\"}");
    Files.writeString(pr, draft);
    Files.move(pr, state.resolve("new"));
    Files.writeString(state.resolve("description.md"), "변경 내용");
    Files.writeString(state.resolve("viewer"), "owner");
    Files.writeString(state.resolve("owner"), "owner");
    Files.writeString(state.resolve("checks"), "[{\"bucket\":\"fail\",\"name\":\"package\"}]");
  }

  @Test
  void ownerCannotSubstituteForAnOutstandingReviewOrAnotherAuthor() throws Exception {
    prepare(false);
    var pr = state.resolve("pr");
    var unreviewed =
        Files.readString(pr)
            .replace(
                "\"reviewDecision\":\"APPROVED\"",
                "\"reviewDecision\":\"\",\"author\":{\"id\":\"owner\"}");
    Files.writeString(state.resolve("viewer"), "owner");
    Files.writeString(state.resolve("owner"), "owner");

    Files.writeString(pr, unreviewed.replace("\"isDraft\":false", "\"isDraft\":true"));
    maintainer.denied("리뷰 승인", "change finish A");

    for (var decision : new String[] {"CHANGES_REQUESTED", "REVIEW_REQUIRED"}) {
      Files.writeString(
          pr,
          unreviewed.replace("\"reviewDecision\":\"\"", "\"reviewDecision\":\"" + decision + "\""));
      maintainer.denied("리뷰 승인", "change finish A");
    }

    Files.writeString(pr, unreviewed.replace("\"id\":\"owner\"", "\"id\":\"contributor\""));
    maintainer.denied("리뷰 승인", "change finish A");

    Files.writeString(pr, unreviewed);
    Files.writeString(state.resolve("owner"), "someone-else");
    maintainer.denied("리뷰 승인", "change finish A");
    assertFalse(Files.readString(state.resolve("calls")).contains("pr merge"));
  }

  @Test
  void maintainerIntegratesThreeDeveloperChangesInOrder() throws Exception {
    prepare(true);
    String parent = "A";
    for (String id : new String[] {"B", "C"}) {
      var path = Path.of(developer.run("space open " + id + " --goal G --after " + parent));
      var git = new Commands(path);
      Files.writeString(path.resolve(id), id);
      git.git("add", id);
      git.git("commit", "-m", id);
      git.git("push", "origin", "feature/" + id);
      Files.writeString(state.resolve(id), id.equals("B") ? "43" : "44");
      Files.writeString(state.resolve(id + ".base"), "feature/" + parent);
      parent = id;
    }
    assertEquals("A " + squash, maintainer.run("change finish A"));
    assertEquals("main", Files.readString(state.resolve("B.base")).trim());
    assertTrue(Files.readString(state.resolve("calls")).contains("pr diff 44 --name-only"));
    assertEquals("B", main.git("diff", "--name-only", squash, "feature/B"));
    assertEquals("C", main.git("diff", "--name-only", "feature/B", "feature/C"));
    assertFalse(developer.run("space list").contains("after=A"));
    assertTrue(developer.run("space list").contains("after=B"));
    assertEquals("", main.git("branch", "--list", "stack/G"));
    for (String id : new String[] {"B", "C"}) {
      String branch = "feature/" + id;
      String sha =
          main.git("commit-tree", branch + "^{tree}", "-p", "main", "-m", "[" + id + "] 제목");
      main.git("push", "origin", sha + ":refs/heads/main");
      Files.writeString(
          state.resolve(id + ".merged"),
          """
        {"number":%s,"state":"MERGED","headRefName":"%s","headRefOid":"%s","isCrossRepository":false,"title":"[%s] 제목","body":"Goal: G","baseRefName":"main","mergeCommit":{"oid":"%s"}}
        """
              .formatted(
                  Files.readString(state.resolve(id)),
                  branch,
                  main.git("rev-parse", branch),
                  id,
                  sha));
      assertEquals(id + " " + sha, maintainer.run("change finish --id " + id));
      assertEquals("", main.git("ls-remote", "origin", "refs/heads/" + branch));
    }
    assertEquals("", developer.run("space list"));
    assertEquals("[C] 제목\n[B] 제목\n[A] 제목\nbase", main.git("log", "--format=%s"));
    assertEquals("main", main.git("branch", "--format=%(refname:short)"));
  }

  @Test
  void developerResolvesConflictBeforeMaintainerRetries() throws Exception {
    prepare(true);
    var child = Path.of(developer.run("space open B --goal G --after A"));
    var git = new Commands(child);
    Files.writeString(child.resolve("same"), "child");
    git.git("add", "same");
    git.git("commit", "-m", "child");
    var parent = new Commands(at);
    Files.writeString(at.resolve("same"), "parent");
    parent.git("add", "same");
    parent.git("commit", "-m", "parent");
    parent.git("push", "origin", "feature/A");
    var newHead = parent.git("rev-parse", "HEAD");
    var newSquash = parent.git("commit-tree", "HEAD^{tree}", "-p", "main", "-m", "[A] 제목");
    Files.writeString(state.resolve("squash"), newSquash);
    for (String name : new String[] {"pr", "merged"}) {
      var file = state.resolve(name);
      Files.writeString(
          file, Files.readString(file).replace(head, newHead).replace(squash, newSquash));
    }
    maintainer.at(at).denied("git rebase", "change finish");
    assertTrue(Files.exists(at));
    assertTrue(git.git("status", "--porcelain").contains("AA same"));
    Files.writeString(child.resolve("same"), "resolved");
    git.git("add", "same");
    git.git("-c", "core.editor=true", "rebase", "--continue");
    assertEquals("A " + newSquash, finish());
    assertEquals("resolved", Files.readString(child.resolve("same")));
  }
}
