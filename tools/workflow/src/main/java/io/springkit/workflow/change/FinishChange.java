package io.springkit.workflow.change;

import com.google.gson.*;
import io.springkit.workflow.infra.*;
import java.io.*;
import java.nio.file.*;

public record FinishChange(Workspace w) {
  public String execute(String id) throws Exception {
    var c = id == null ? w.current() : w.get(id);
    var path = w.path(c.id());
    var main = new Commands(w.root);
    if (c.after() != null) throw new IllegalStateException("선행 Change를 먼저 통합하세요");
    if (!main.git("branch", "--show-current").equals(w.target))
      throw new IllegalStateException("기본 작업 공간에서 " + w.target + " 브랜치를 확인하세요");
    w.clean(w.root);
    var hub = Github.forChange(w, c);
    var pr = hub.pr();
    var number = pr.get("number").getAsString();
    var head = pr.get("headRefOid").getAsString();
    boolean merged = "MERGED".equals(pr.get("state").getAsString());
    if (!merged || Files.exists(path)) {
      w.verify(c);
      w.clean(path);
      if (!head.equals(main.git("rev-parse", c.branch())))
        throw new IllegalStateException("게시되지 않은 변경이 있습니다");
    }
    var base = pr.get("baseRefName").getAsString();
    if (!base.equals(w.target)) {
      if (merged
          || c.stack() == null
          || !base.equals(c.base(w.target))
          || !"OPEN".equals(pr.get("state").getAsString()))
        throw new IllegalStateException("잘못된 PR 대상");
      hub.gh("edit", number, "--base", w.target);
      return "PR 대상을 변경했습니다. Diff와 CI를 확인한 후 다시 종료하세요.";
    }
    if (!merged) {
      if (!"OPEN".equals(pr.get("state").getAsString())
          || pr.get("isDraft").getAsBoolean()
          || !"APPROVED".equals(pr.get("reviewDecision").getAsString()))
        throw new IllegalStateException("리뷰 승인이 필요합니다");
      var checks =
          JsonParser.parseString(hub.gh("checks", number, "--json", "bucket")).getAsJsonArray();
      if (checks.isEmpty()
          || checks.asList().stream()
              .anyMatch(v -> !"pass".equals(v.getAsJsonObject().get("bucket").getAsString())))
        throw new IllegalStateException("CI 통과를 확인하세요");
      hub.gh(
          "merge",
          number,
          "--squash",
          "--match-head-commit",
          head,
          "--subject",
          pr.get("title").getAsString());
      pr = hub.pr();
      if (!"MERGED".equals(pr.get("state").getAsString())
          || !number.equals(pr.get("number").getAsString())
          || !head.equals(pr.get("headRefOid").getAsString())
          || !w.target.equals(pr.get("baseRefName").getAsString()))
        throw new IllegalStateException("병합 결과를 확인하세요");
    }
    var squash = pr.getAsJsonObject("mergeCommit").get("oid").getAsString();
    main.git("fetch", "origin", "refs/heads/" + w.target);
    var tip = main.git("rev-parse", "FETCH_HEAD");
    main.git("merge-base", "--is-ancestor", squash, tip);
    if (!main.git("show", "-s", "--format=%s", squash).equals(pr.get("title").getAsString())
        || main.git("show", "-s", "--format=%P", squash).contains(" "))
      throw new IllegalStateException("Squash Commit 불일치");
    main.git("merge", "--ff-only", tip);
    if (!main.git("rev-parse", "HEAD").equals(tip)) throw new IllegalStateException("원격과 로컬이 다릅니다");
    verifyBuild();
    w.clean(w.root);
    if (w.all().stream().anyMatch(child -> c.id().equals(child.after())))
      throw new IllegalStateException("후속 Change 갱신이 필요합니다");
    removeRemote(main, c.branch(), head);
    if (Files.exists(path)) {
      w.verify(c);
      w.clean(path);
      main.git("worktree", "remove", path.toString());
    }
    main.git("update-ref", "-d", "refs/heads/" + c.branch(), head);
    Files.delete(w.file(c.id()));
    return c.id() + " " + squash;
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
