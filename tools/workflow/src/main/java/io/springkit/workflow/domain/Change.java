package io.springkit.workflow.domain;

public record Change(String id, String goal, String stack, String after, String decision) {
  public Change {
    valid(id);
    valid(goal);
    if (stack != null) valid(stack);
    if (after != null) {
      valid(after);
      if (stack == null || id.equals(after)) throw new IllegalArgumentException("잘못된 선행 Change");
    }
  }

  public static String valid(String s) {
    if (s == null || !s.matches("[a-zA-Z0-9][a-zA-Z0-9_-]*"))
      throw new IllegalArgumentException("잘못된 식별자 " + s);
    return s;
  }

  public String branch() {
    return "feature/" + id;
  }

  public String base(String target) {
    return after != null ? "feature/" + after : stack != null ? "stack/" + stack : target;
  }

  public Change decide(String value) {
    return new Change(id, goal, stack, after, value);
  }
}
