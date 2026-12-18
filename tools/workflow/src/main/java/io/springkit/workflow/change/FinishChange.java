package io.springkit.workflow.change;

import io.springkit.workflow.domain.Change;
import io.springkit.workflow.infra.*;
import java.io.*;
import java.nio.file.*;

public record FinishChange(Workspace w) {
  public String execute(String selector) throws Exception {
    var github = Github.select(w, selector);
    var change = github.change();
    var main = verifyFinishWorkspace(change);

    var pr = github.changePullRequest();
    var localHead = verifyPublishedChange(main, change, pr);
    boolean shouldRetarget = shouldRetarget(change, pr);
    github.rememberPullRequest(pr);

    if (shouldRetarget) {
      github.gh("edit", pr.id(), "--base", w.config.target());
      return "PR 대상을 변경했습니다. Diff와 CI를 확인한 후 다시 종료하세요.";
    }

    var merged = pr.merged() ? pr : github.squashMerge(pr);
    var squash = synchronizeTarget(main, merged);
    verifyBuild();
    cleanUp(main, change, merged, localHead, squash);
    return change.id() + " " + squash;
  }

  private Commands verifyFinishWorkspace(Change change) throws Exception {
    if (change.after() != null) throw new IllegalStateException("선행 Change를 먼저 통합하세요");

    var main = new Commands(w.root);
    var branch = main.git("branch", "--show-current");
    if (!branch.equals(w.config.target()))
      throw new IllegalStateException("기본 작업 공간에서 " + w.config.target() + " 브랜치를 확인하세요");
    w.clean(w.root);
    return main;
  }

  private String verifyPublishedChange(Commands main, Change change, Github.PullRequest pr)
      throws Exception {
    if (!pr.merged() && !pr.open()) throw new IllegalStateException("열렸거나 병합된 PR이 필요합니다");
    var path = w.path(change.id());
    if (!pr.merged() || Files.exists(path)) {
      w.verify(change);
      w.clean(path);
    }

    var localRef = "refs/heads/" + change.branch();
    var local = main.run("git", "rev-parse", "--verify", "--quiet", localRef);
    if (local.status() == 1) return null;
    if (local.status() != 0) throw new IOException("로컬 브랜치를 확인할 수 없습니다");

    var localHead = local.output();
    verifyHead(main, change, pr, localHead);
    return localHead;
  }

  private boolean shouldRetarget(Change change, Github.PullRequest pr) {
    var base = pr.baseRefName();
    if (base.equals(w.config.target())) return false;

    boolean isStackBase = change.stack() != null && base.equals(change.base(w.config.target()));
    if (!pr.open() || !isStackBase) throw new IllegalStateException("잘못된 PR 대상");
    return true;
  }

  private String synchronizeTarget(Commands main, Github.PullRequest pr) throws Exception {
    var squash = pr.squashCommit();
    main.git("fetch", "origin", "refs/heads/" + w.config.target());
    var tip = main.git("rev-parse", "FETCH_HEAD");
    main.git("merge-base", "--is-ancestor", squash, tip);

    var subject = main.git("show", "-s", "--format=%s", squash);
    var parents = main.git("show", "-s", "--format=%P", squash);
    if (!subject.equals(pr.title()) || parents.contains(" "))
      throw new IllegalStateException("Squash Commit 불일치");

    main.git("merge", "--ff-only", tip);
    var head = main.git("rev-parse", "HEAD");
    if (!head.equals(tip)) throw new IllegalStateException("원격과 로컬이 다릅니다");
    return squash;
  }

  private void cleanUp(
      Commands main, Change change, Github.PullRequest pr, String localHead, String squash)
      throws Exception {
    w.clean(w.root);
    if (change.stack() != null) new AdvanceStack(w).execute(change, squash);
    removeRemote(main, pr.headRefName(), pr.headRefOid());

    var path = w.path(change.id());
    if (Files.exists(path)) {
      w.verify(change);
      w.clean(path);
      main.git("worktree", "remove", path.toString());
    }
    if (localHead != null) main.git("update-ref", "-d", "refs/heads/" + change.branch(), localHead);
    Files.delete(w.file(change.id()));
  }

  private void verifyHead(Commands main, Change change, Github.PullRequest pr, String localHead)
      throws Exception {
    var remoteHead = pr.headRefOid();
    if (localHead.equals(remoteHead)) return;
    boolean hasMatchingContents =
        !change.branch().equals(pr.headRefName())
            && hasSameChanges(main, pr, localHead, remoteHead);
    if (!hasMatchingContents) throw new IllegalStateException("게시되지 않은 변경이 있습니다");
  }

  private void verifyBuild() throws Exception {
    for (String dir :
        new String[] {"tools/workflow", ".", "tools/agent-guidebook", "agent-guidebook"}) {
      var project = w.root.resolve(dir);
      if (!Files.isExecutable(project.resolve("gradlew"))) continue;
      var cmd = new Commands(project);
      for (String task : new String[] {"spotlessApply", "test", "build"})
        System.err.println(cmd.exec("./gradlew", task));
      return;
    }
    throw new IOException("Gradle 프로젝트가 없습니다");
  }

  private boolean hasSameChanges(
      Commands main, Github.PullRequest pr, String localHead, String remoteHead) throws Exception {
    var object = main.run("git", "cat-file", "-e", remoteHead + "^{commit}");
    if (object.status() != 0) main.git("fetch", "origin", "refs/pull/" + pr.id() + "/head");

    var localTree = main.git("rev-parse", localHead + "^{tree}");
    var remoteTree = main.git("rev-parse", remoteHead + "^{tree}");
    if (!localTree.equals(remoteTree)) return false;

    var targetRef = "refs/heads/" + w.config.target();
    var localBase = main.git("merge-base", localHead, targetRef);
    var remoteBase = main.git("merge-base", remoteHead, targetRef);
    return localBase.equals(remoteBase);
  }

  static void removeRemote(Commands cmd, String branch, String expected) throws Exception {
    var ref = "refs/heads/" + branch;
    if (!cmd.git("ls-remote", "origin", ref).isEmpty())
      cmd.git("push", "--force-with-lease=" + ref + ":" + expected, "origin", ":" + ref);
  }
}
