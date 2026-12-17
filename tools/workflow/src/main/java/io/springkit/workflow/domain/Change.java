package io.springkit.workflow.domain;

public record Change(
    String id,
    String goal,
    String stack,
    String after,
    String decision,
    boolean promoted,
    Integer prNumber) {
  public Change(String id, String goal, String stack, String after, String decision) {
    this(id, goal, stack, after, decision, false, null);
  }

  public Change promote() {
    return new Change(id, goal, stack, null, decision, true, prNumber);
  }

  public Change {
    valid(id);
    valid(goal);
    if (stack != null) valid(stack);
    if (after != null) {
      valid(after);
      if (stack == null || id.equals(after)) throw new IllegalArgumentException("잘못된 선행 Change");
    }
  }

  private static final String FEATURE_BRANCH_PREFIX = "feature/";

  public static String idFromBranchOrId(String selector) {
    if (selector.startsWith(FEATURE_BRANCH_PREFIX))
      return selector.substring(FEATURE_BRANCH_PREFIX.length());
    return selector;
  }

  public static boolean isValidId(String id) {
    return id != null && id.matches("[A-Za-z0-9][A-Za-z0-9_-]*");
  }

  public static String valid(String id) {
    if (!isValidId(id)) throw new IllegalArgumentException("잘못된 식별자 " + id);
    return id;
  }

  public String branch() {
    return FEATURE_BRANCH_PREFIX + id;
  }

  public String base(String target) {
    return after != null
        ? FEATURE_BRANCH_PREFIX + after
        : stack != null && !promoted ? "stack/" + stack : target;
  }

  public static String idFromPullRequestTitle(String title) {
    int end = title == null ? -1 : title.indexOf("] ");
    if (end < 2 || !title.startsWith("["))
      throw new IllegalArgumentException("PR 제목에 Change ID가 필요합니다");
    return valid(title.substring(1, end));
  }

  public String pullRequestTitle(String description) {
    return "[" + id + "] " + description;
  }

  public String goalLine() {
    return "Goal: " + goal;
  }

  public boolean matchesPullRequest(String title, String body) {
    boolean hasChangeId = title != null && title.startsWith(pullRequestTitle(""));
    boolean hasGoal = body != null && body.lines().anyMatch(goalLine()::equals);
    return hasChangeId && hasGoal;
  }

  public Change startStack(String stackId) {
    return new Change(id, goal, stackId, after, decision, promoted, prNumber);
  }

  public Change linkPullRequest(int number) {
    verifyPullRequestNumber(number);
    return new Change(id, goal, stack, after, decision, promoted, number);
  }

  public void verifyPullRequestNumber(int number) {
    if (number <= 0 || (prNumber != null && prNumber != number))
      throw new IllegalArgumentException("이미 연결된 PR 번호를 확인하세요");
  }

  public Change decide(String value) {
    return new Change(id, goal, stack, after, value, promoted, prNumber);
  }
}
