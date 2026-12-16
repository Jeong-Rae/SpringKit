package io.springkit.workflow.infra;

import static io.springkit.workflow.infra.Workspace.JSON;

import io.springkit.workflow.domain.Change;
import java.nio.file.*;
import java.util.*;

public record Github(Workspace w, Change change, String repo) {
  public static Github current(Workspace w) throws Exception {
    return forChange(w, w.current());
  }

  public static Github forChange(Workspace w, Change c) throws Exception {
    if ("drop".equals(c.decision()))
      throw new IllegalStateException("폐기한 Change입니다. 유지하려면 change keep을 실행하세요.");
    var remote = w.cmd.git("config", "--get", "remote.origin.url");
    var repo =
        remote
            .replaceFirst("^(https://github.com/|git@github.com:|ssh://git@github.com/)", "")
            .replaceFirst("[.]git$", "");
    if (remote.equals(repo) || !repo.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))
      throw new IllegalArgumentException("GitHub origin을 확인하세요");
    return new Github(w, c, repo);
  }

  public String gh(String... args) throws Exception {
    var cmd = new ArrayList<>(List.of("gh", "pr"));
    cmd.addAll(List.of(args));
    cmd.addAll(List.of("--repo", repo));
    return w.cmd.exec(cmd.toArray(String[]::new));
  }

  public String api(String path, String... args) throws Exception {
    var cmd = new ArrayList<>(List.of("gh", "api", "repos/" + repo + "/" + path));
    cmd.addAll(List.of(args));
    return w.cmd.exec(cmd.toArray(String[]::new));
  }

  public record PullRequest(
      int number,
      String state,
      String headRefName,
      String headRefOid,
      String baseRefName,
      String title,
      String body,
      Boolean isDraft,
      Boolean isCrossRepository,
      String reviewDecision,
      Commit mergeCommit) {
    public String id() {
      return Integer.toString(number);
    }

    public boolean open() {
      return "OPEN".equals(state);
    }

    public boolean merged() {
      return "MERGED".equals(state);
    }

    public boolean approved() {
      return open() && Boolean.FALSE.equals(isDraft) && "APPROVED".equals(reviewDecision);
    }
  }

  public record Commit(String oid) {}

  public PullRequest pr() throws Exception {
    var result = find();
    if (result == null) throw new IllegalStateException("PR을 찾을 수 없습니다");
    return result;
  }

  public PullRequest find() throws Exception {
    var pr =
        JSON.fromJson(
            gh(
                "list",
                "--state",
                "all",
                "--limit",
                "1",
                "--head",
                change.branch(),
                "--json",
                "number,state,headRefName,headRefOid,baseRefName,title,body,isDraft,isCrossRepository,reviewDecision,mergeCommit"),
            PullRequest[].class);
    if (pr.length == 0) return null;
    return validate(pr[0]);
  }

  private PullRequest validate(PullRequest pr) {
    if (pr.number() <= 0
        || !Boolean.FALSE.equals(pr.isCrossRepository())
        || pr.title() == null
        || pr.body() == null
        || !change.branch().equals(pr.headRefName())
        || !pr.title().startsWith("[" + change.id() + "] ")
        || pr.body().lines().noneMatch(("Goal: " + change.goal())::equals))
      throw new IllegalArgumentException("PR과 Change 불일치");
    return pr;
  }

  public String number() throws Exception {
    var p = pr();
    if (!p.open()) throw new IllegalStateException("열린 PR이 필요합니다");
    return p.id();
  }

  public String body(String file) throws Exception {
    String value = Files.readString(w.cmd.cwd().resolve(file));
    if (value.isBlank()) throw new IllegalArgumentException("빈 본문");
    return value;
  }

  public String title(String text) {
    if (text.isBlank() || text.lines().count() != 1 || text.contains("\n") || text.contains("\r"))
      throw new IllegalArgumentException("제목을 확인하세요");
    return "[" + change.id() + "] " + text;
  }

  public String description(String file) throws Exception {
    return "Goal: " + change.goal() + "\n\n" + body(file);
  }

  public void push() throws Exception {
    w.cmd.git("push", "origin", "HEAD:refs/heads/" + change.branch());
  }
}
