package io.springkit.workflow.change;

import com.google.gson.*;
import io.springkit.workflow.domain.Change;
import io.springkit.workflow.infra.*;
import java.io.*;
import java.nio.file.*;

public record FinishChange(Workspace w) {
  public String execute(String id) throws Exception {
    var localId = id != null && id.startsWith("feature/") ? id.substring("feature/".length()) : id;
    Github.PullRequest selected = null;
    Change c;
    if (id == null) {
      c = w.current();
    } else if (localId.matches("[A-Za-z0-9][A-Za-z0-9_-]*") && Files.exists(w.file(localId))) {
      c = w.get(localId);
    } else {
      selected = Github.lookup(w, id.matches("#[0-9]+") ? id.substring(1) : id);
      var title = selected.title();
      int end = title == null ? -1 : title.indexOf("] ");
      if (end < 2 || !title.startsWith("["))
        throw new IllegalArgumentException("PR 제목에 Change ID가 필요합니다");
      c = w.get(title.substring(1, end));
    }
    var path = w.path(c.id());
    var main = new Commands(w.root);
    if (c.after() != null) throw new IllegalStateException("선행 Change를 먼저 통합하세요");
    if (!main.git("branch", "--show-current").equals(w.target))
      throw new IllegalStateException("기본 작업 공간에서 " + w.target + " 브랜치를 확인하세요");
    w.clean(w.root);
    var hub = Github.forChange(w, c);
    var pr = selected == null ? hub.forFinish() : hub.validateForFinish(selected);
    var number = pr.id();
    var head = pr.headRefOid();
    var remoteBranch = pr.headRefName();
    boolean merged = pr.merged();
    if (!merged && !pr.open()) throw new IllegalStateException("열렸거나 병합된 PR이 필요합니다");
    String localRef = "refs/heads/" + c.branch();
    if (!merged || Files.exists(path)) {
      w.verify(c);
      w.clean(path);
    }
    var local = main.run("git", "rev-parse", "--verify", "--quiet", localRef);
    if (local.status() != 0 && local.status() != 1) throw new IOException("로컬 브랜치를 확인할 수 없습니다");
    if (local.status() == 0) verifyHead(main, c, pr, local.output());
    var base = pr.baseRefName();
    if (!base.equals(w.target)) {
      if (merged || c.stack() == null || !base.equals(c.base(w.target)) || !pr.open())
        throw new IllegalStateException("잘못된 PR 대상");
      w.save(c.linkPullRequest(pr.number()));
      hub.gh("edit", number, "--base", w.target);
      return "PR 대상을 변경했습니다. Diff와 CI를 확인한 후 다시 종료하세요.";
    }
    w.save(c.linkPullRequest(pr.number()));
    if (!merged) {
      if (!pr.approved()) throw new IllegalStateException("리뷰 승인이 필요합니다");
      var checks =
          JsonParser.parseString(hub.gh("checks", number, "--json", "bucket")).getAsJsonArray();
      if (checks.isEmpty()
          || checks.asList().stream()
              .anyMatch(v -> !"pass".equals(v.getAsJsonObject().get("bucket").getAsString())))
        throw new IllegalStateException("CI 통과를 확인하세요");
      hub.gh("merge", number, "--squash", "--match-head-commit", head, "--subject", pr.title());
      pr = hub.validateForFinish(Github.lookup(w, number));
      if (!pr.merged()
          || !number.equals(pr.id())
          || !head.equals(pr.headRefOid())
          || !remoteBranch.equals(pr.headRefName())
          || !w.target.equals(pr.baseRefName())) throw new IllegalStateException("병합 결과를 확인하세요");
    }
    var squash = pr.mergeCommit().oid();
    main.git("fetch", "origin", "refs/heads/" + w.target);
    var tip = main.git("rev-parse", "FETCH_HEAD");
    main.git("merge-base", "--is-ancestor", squash, tip);
    if (!main.git("show", "-s", "--format=%s", squash).equals(pr.title())
        || main.git("show", "-s", "--format=%P", squash).contains(" "))
      throw new IllegalStateException("Squash Commit 불일치");
    main.git("merge", "--ff-only", tip);
    if (!main.git("rev-parse", "HEAD").equals(tip)) throw new IllegalStateException("원격과 로컬이 다릅니다");
    verifyBuild();
    w.clean(w.root);
    if (c.stack() != null) new AdvanceStack(w).execute(c, squash);
    removeRemote(main, remoteBranch, head);
    if (Files.exists(path)) {
      w.verify(c);
      w.clean(path);
      main.git("worktree", "remove", path.toString());
    }
    if (local.status() == 0) main.git("update-ref", "-d", localRef, local.output());
    Files.delete(w.file(c.id()));
    return c.id() + " " + squash;
  }

  private void verifyHead(Commands main, Change c, Github.PullRequest pr, String localHead)
      throws Exception {
    var remoteHead = pr.headRefOid();
    if (localHead.equals(remoteHead)) return;
    if (!c.branch().equals(pr.headRefName())) {
      if (main.run("git", "cat-file", "-e", remoteHead + "^{commit}").status() != 0)
        main.git("fetch", "origin", "refs/pull/" + pr.id() + "/head");
      var targetRef = "refs/heads/" + w.target;
      if (main.git("rev-parse", localHead + "^{tree}")
              .equals(main.git("rev-parse", remoteHead + "^{tree}"))
          && main.git("merge-base", localHead, targetRef)
              .equals(main.git("merge-base", remoteHead, targetRef))) return;
    }
    throw new IllegalStateException("게시되지 않은 변경이 있습니다");
  }

  private void verifyBuild() throws Exception {
    for (String dir : new String[] {"tools/workflow", ".", "agent-guidebook"}) {
      var project = w.root.resolve(dir);
      if (!Files.isExecutable(project.resolve("gradlew"))) continue;
      var cmd = new Commands(project);
      for (String task : new String[] {"spotlessApply", "test", "build"})
        System.err.println(cmd.exec("./gradlew", task));
      return;
    }
    throw new IOException("Gradle 프로젝트가 없습니다");
  }

  static void removeRemote(Commands cmd, String branch, String expected) throws Exception {
    var ref = "refs/heads/" + branch;
    if (!cmd.git("ls-remote", "origin", ref).isEmpty())
      cmd.git("push", "--force-with-lease=" + ref + ":" + expected, "origin", ":" + ref);
  }
}
