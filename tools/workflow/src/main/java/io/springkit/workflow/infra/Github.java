package io.springkit.workflow.infra;

import static io.springkit.workflow.infra.Workspace.JSON;

import com.google.gson.JsonParser;
import io.springkit.workflow.domain.Change;
import java.nio.file.*;
import java.util.*;

public record Github(Workspace w, Change change, String repo) {
  private static final String PR_FIELDS =
      "number,state,headRefName,headRefOid,baseRefName,title,body,isDraft,isCrossRepository,reviewDecision,author,mergeCommit";

  public static Github current(Workspace w) throws Exception {
    return forChange(w, w.current());
  }

  public static Github forChange(Workspace w, Change c) throws Exception {
    if ("drop".equals(c.decision()))
      throw new IllegalStateException("폐기한 Change입니다. 유지하려면 change keep을 실행하세요.");
    return new Github(w, c, repository(w));
  }

  public static Github select(Workspace w, String selector) throws Exception {
    if (selector == null) return current(w);

    var local = w.findByIdOrBranch(selector);
    if (local != null) return forChange(w, local);

    var repo = repository(w);
    var reference = selector.matches("#[0-9]+") ? selector.substring(1) : selector;
    var pr = lookup(w, repo, reference);
    var id = Change.idFromPullRequestTitle(pr.title());
    var hub = forChange(w, w.get(id));
    hub.validateAssociation(pr);
    return new Github(w, hub.change.linkPullRequest(pr.number()), repo);
  }

  public PullRequest changePullRequest() throws Exception {
    var number = change.prNumber();
    if (number == null) return pr();
    return pullRequest(number);
  }

  public void rememberPullRequest(PullRequest pr) throws Exception {
    var stored = w.get(change.id());
    var linked = stored.linkPullRequest(pr.number());
    if (!linked.equals(stored)) w.save(linked);
  }

  public PullRequest squashMerge(PullRequest pr) throws Exception {
    requireMergeApproval(pr);
    rejectFailedChecks(pr);
    gh(
        "merge",
        pr.id(),
        "--squash",
        "--match-head-commit",
        pr.headRefOid(),
        "--subject",
        pr.title());

    var merged = pullRequest(pr.number());
    merged.verifyMergeOf(pr);
    return merged;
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
                PR_FIELDS),
            PullRequest[].class);
    if (pr.length == 0) return null;
    var found = pr[0];
    if (!change.branch().equals(found.headRefName()))
      throw new IllegalArgumentException("PR과 Change 불일치");
    return validateIdentity(found);
  }

  public String number() throws Exception {
    var p = pr();
    p.requireOpen();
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
    return change.pullRequestTitle(text);
  }

  public String description(String file) throws Exception {
    return change.goalLine() + "\n\n" + body(file);
  }

  public void push() throws Exception {
    w.cmd.git("push", "origin", "HEAD:refs/heads/" + change.branch());
  }

  private PullRequest pullRequest(int number) throws Exception {
    var pr = lookup(w, repo, Integer.toString(number));
    if (pr.number() != number) throw new IllegalArgumentException("PR 번호 불일치");
    validateAssociation(pr);
    return pr;
  }

  private void requireMergeApproval(PullRequest pr) throws Exception {
    if (pr.approved()) return;
    boolean canMergeOwnPullRequest = pr.isReadyWithoutReviewDecision() && isOwnerAndAuthor(pr);
    if (!canMergeOwnPullRequest) throw new IllegalStateException("리뷰 승인이 필요합니다");
  }

  private boolean isOwnerAndAuthor(PullRequest pr) throws Exception {
    var viewerId = w.cmd.exec("gh", "api", "user", "--jq", ".node_id");
    if (!pr.authoredBy(viewerId)) return false;

    var ownerId = w.cmd.exec("gh", "api", "repos/" + repo, "--jq", ".owner.node_id");
    return viewerId.equals(ownerId);
  }

  private void rejectFailedChecks(PullRequest pr) throws Exception {
    if (!hasChecks(pr)) return;

    var response = gh("checks", pr.id(), "--json", "name,bucket");
    var checks = JsonParser.parseString(response).getAsJsonArray();
    var failed = new ArrayList<String>();
    for (var result : checks) {
      var check = result.getAsJsonObject();
      if ("fail".equals(check.get("bucket").getAsString()))
        failed.add(check.get("name").getAsString());
    }
    if (!failed.isEmpty())
      throw new IllegalStateException("실패한 CI 검사: " + String.join(", ", failed));
  }

  private boolean hasChecks(PullRequest pr) throws Exception {
    // gh pr checks exits with an error when there are no checks.
    var response = gh("view", pr.id(), "--json", "headRefOid,statusCheckRollup");
    var snapshot = JsonParser.parseString(response).getAsJsonObject();
    var head = snapshot.get("headRefOid").getAsString();
    if (!pr.headRefOid().equals(head)) throw new IllegalStateException("PR의 최신 커밋을 다시 확인하세요");

    var checks = snapshot.getAsJsonArray("statusCheckRollup");
    return !checks.isEmpty();
  }

  private static String repository(Workspace w) throws Exception {
    var remote = w.cmd.git("config", "--get", "remote.origin.url");
    var repo =
        remote
            .replaceFirst("^(https://github.com/|git@github.com:|ssh://git@github.com/)", "")
            .replaceFirst("[.]git$", "");
    if (remote.equals(repo) || !repo.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))
      throw new IllegalArgumentException("GitHub origin을 확인하세요");
    return repo;
  }

  private static PullRequest lookup(Workspace w, String repo, String selector) throws Exception {
    var pr =
        JSON.fromJson(
            w.cmd.exec("gh", "pr", "view", "--repo", repo, "--json", PR_FIELDS, "--", selector),
            PullRequest.class);
    if (pr == null || !pr.matchesSelector(selector))
      throw new IllegalArgumentException("지정한 PR 번호 또는 브랜치를 확인하세요");
    return pr;
  }

  private void validateAssociation(PullRequest pr) throws Exception {
    validateIdentity(pr);
    change.verifyPullRequestNumber(pr.number());

    var branch = pr.headRefName();
    if (change.branch().equals(branch)) return;

    w.cmd.git("check-ref-format", "refs/heads/" + branch);
    boolean belongsToAnotherChange =
        w.all().stream().anyMatch(other -> other.branch().equals(branch));
    if (belongsToAnotherChange) throw new IllegalArgumentException("다른 Change의 브랜치입니다");
  }

  private PullRequest validateIdentity(PullRequest pr) {
    if (pr.number() <= 0
        || !Boolean.FALSE.equals(pr.isCrossRepository())
        || pr.headRefName() == null
        || !change.matchesPullRequest(pr.title(), pr.body()))
      throw new IllegalArgumentException("PR과 Change 불일치");
    return pr;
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
      Author author,
      Commit mergeCommit) {
    public String id() {
      return Integer.toString(number);
    }

    public boolean matchesSelector(String selector) {
      return selector.equals(id()) || selector.equals(headRefName);
    }

    public boolean open() {
      return "OPEN".equals(state);
    }

    public boolean merged() {
      return "MERGED".equals(state);
    }

    public void requireOpen() {
      if (!open()) throw new IllegalStateException("열린 PR이 필요합니다");
    }

    public boolean approved() {
      return isReady() && "APPROVED".equals(reviewDecision);
    }

    public boolean isReadyWithoutReviewDecision() {
      return isReady() && "".equals(reviewDecision);
    }

    public boolean authoredBy(String accountId) {
      return !accountId.isBlank() && author != null && accountId.equals(author.id());
    }

    public String squashCommit() {
      if (!merged() || mergeCommit == null) throw new IllegalStateException("병합 결과를 확인하세요");
      return mergeCommit.oid();
    }

    public void verifyMergeOf(PullRequest original) {
      boolean sameHead =
          headRefOid.equals(original.headRefOid) && headRefName.equals(original.headRefName);
      boolean sameTarget = baseRefName.equals(original.baseRefName);
      if (!merged() || number != original.number || !sameHead || !sameTarget)
        throw new IllegalStateException("병합 결과를 확인하세요");
    }

    private boolean isReady() {
      return open() && Boolean.FALSE.equals(isDraft);
    }
  }

  public record Commit(String oid) {}

  public record Author(String id) {}
}
