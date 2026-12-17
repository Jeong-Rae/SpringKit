package io.springkit.workflow;

import static org.junit.jupiter.api.Assertions.*;

import io.springkit.workflow.infra.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;

class SpaceTest extends RepositoryTest {
  @Test
  void developerReopensChangeOnlyWithMatchingGoal() throws Exception {
    developer.denied("잘못된 식별자", "space open A");
    assertEquals(developer.run("space open A --goal G"), developer.run("space open A"));
    developer.denied("기존 Change", "space open A --goal H");
    assertTrue(developer.run("space list").contains("feature/A"));
  }

  @Test
  void developerCanExtendOnlyTheLastStackMember() throws Exception {
    developer.run("space open A --goal G --stack G");
    developer.run("space open B --goal G --after A");
    developer.denied("선형 Stack", "space open C --goal G --after A");
    developer.run("space open C --goal G --after B");
    assertTrue(developer.run("space list").contains("after=B"));
  }

  @Test
  void developerAddsDependencyWithoutAffectingIndependentWork() throws Exception {
    var first = Path.of(developer.run("space open C-101 --goal G-10"));
    var cmd = new Commands(first);
    cmd.git("commit", "--allow-empty", "-m", "first");
    developer.run("space open C-102 --goal G-10 --after C-101");
    developer.run("space open C-103 --goal G-10");
    assertTrue(developer.run("space list").contains("stack=C-101"));
    assertEquals(cmd.git("rev-parse", "main"), cmd.git("rev-parse", "stack/C-101"));
    assertEquals(cmd.git("rev-parse", "HEAD"), cmd.git("rev-parse", "feature/C-102"));
    assertEquals(cmd.git("rev-parse", "main"), cmd.git("rev-parse", "feature/C-103"));
  }

  @Test
  void developerKeepsOriginalBranchWhenSpaceCreationFails() throws Exception {
    var cmd = new Commands(repo);
    cmd.git("branch", "feature/A");
    developer.denied("git worktree", "space open A --goal G --stack G");
    assertEquals("", cmd.git("branch", "--list", "stack/G"));
    assertEquals("", developer.run("space list"));
  }

  @Test
  void twoActorsOpenTheSameSpace() throws Exception {
    try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
      var one = pool.submit(() -> developer.opens("A", "--goal", "G"));
      var two = pool.submit(() -> maintainer.opens("A", "--goal", "G"));
      assertEquals(one.get().directory(), two.get().directory());
      assertEquals(1, developer.run("space list").lines().count());
    }
  }

  @Test
  void developerBranchesFromConfiguredTarget() throws Exception {
    var cmd = new Commands(repo);
    for (String branch : new String[] {"main", "develop", "integration"}) {
      if (!branch.equals("main")) {
        cmd.git("checkout", "-b", branch);
        cmd.git("commit", "--allow-empty", "-m", branch);
        cmd.git("push", "origin", branch);
      }
      if (branch.equals("develop")) cmd.git("config", "--local", "workflow.target", branch);
      if (branch.equals("integration"))
        Files.writeString(repo.resolve(".workflow.toml"), "target = 'integration' # branch\n");
      var space = developer.opens(branch, "--goal", "G");
      assertEquals(
          cmd.git("rev-parse", branch), new Commands(space.directory()).git("rev-parse", "HEAD"));
    }
  }

  @Test
  void invalidTargetDoesNotFallBackToMain() throws Exception {
    for (String contents : new String[] {"target = ", "target = 42", "branch = 'wrong'"}) {
      Files.writeString(repo.resolve(".workflow.toml"), contents);
      developer.denied(".workflow.toml", "space list");
    }
  }

  @Test
  void invalidChangeSettingsIdentifyTheConfigFile() throws Exception {
    for (String setting :
        new String[] {"change = 1", "change.prefix = 42", "change.prefix = '../'"}) {
      Files.writeString(repo.resolve(".workflow.toml"), "target = 'main'\n" + setting);
      developer.denied(".workflow.toml", "space list");
    }
  }

  @Test
  void developerCannotEscapeOrDependOnSelf() throws Exception {
    developer.denied("잘못된 식별자", "space open ../x --goal G");
    developer.denied("잘못된 선행 Change", "space open A --goal G --after A");
    assertEquals("", developer.run("space list"));
  }

  @Test
  void developerChecksUsageBeforeOpeningASpace() throws Exception {
    assertTrue(developer.run("review open --help").contains("--body-file"));
    developer.denied("--goal", "space open A --goal G --goal H");
    developer.denied("--unknown", "space open A --unknown X");
    developer.denied("--body-file", "review open --title 제목");
    assertEquals("", developer.run("space list"));
  }
}
