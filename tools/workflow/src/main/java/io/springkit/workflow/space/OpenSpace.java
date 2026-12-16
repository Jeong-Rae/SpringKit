package io.springkit.workflow.space;

import io.springkit.workflow.domain.Change;
import io.springkit.workflow.infra.Workspace;
import java.nio.file.*;
import java.util.*;

public record OpenSpace(Workspace w) {
  public String execute(String id, Map<String, String> options) throws Exception {
    var goal = options.get("--goal");
    var after = options.get("--after");
    var stack = options.get("--stack");
    if (Files.exists(w.file(id))) {
      var c = w.get(id);
      if (goal != null && !goal.equals(c.goal())
          || after != null && !after.equals(c.after())
          || stack != null && !stack.equals(c.stack()))
        throw new IllegalArgumentException("기존 Change와 옵션 불일치");
      w.verify(c);
      return w.path(id).toString();
    }
    if (after != null) {
      var parent = w.get(after);
      w.verify(parent);
      if (parent.stack() == null
          || "drop".equals(parent.decision())
          || !parent.goal().equals(goal)
          || stack != null && !stack.equals(parent.stack())
          || w.all().stream().anyMatch(c -> after.equals(c.after())))
        throw new IllegalArgumentException("선형 Stack의 마지막 Change를 지정하세요");
      stack = parent.stack();
    }
    var c = new Change(id, goal, stack, after, null);
    if (Files.exists(w.path(id))) throw new IllegalArgumentException("이미 존재하는 경로");
    var git = w.cmd;
    String start = c.base(w.target);
    if (after == null) {
      git.git("fetch", "origin", "refs/heads/" + w.target);
      var head = git.git("rev-parse", "FETCH_HEAD");
      if (stack == null) start = head;
      else {
        if (!stack.equals(goal) && !stack.equals(id))
          throw new IllegalArgumentException("Goal 또는 대표 Change ID가 필요합니다");
        git.git("branch", start, head);
      }
    }
    try {
      git.git("worktree", "add", "-b", c.branch(), w.path(id).toString(), start);
    } catch (Exception failure) {
      if (stack != null && after == null) git.git("branch", "-d", start);
      throw failure;
    }
    w.verify(c);
    w.save(c);
    return w.path(id).toString();
  }
}
