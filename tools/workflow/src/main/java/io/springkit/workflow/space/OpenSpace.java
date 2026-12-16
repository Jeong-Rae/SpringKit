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
    if (Files.exists(w.path(id))) throw new IllegalArgumentException("이미 존재하는 경로");
    var git = w.cmd;
    Change parent = null;
    if (after != null) {
      parent = w.get(after);
      w.verify(parent);
      if ("drop".equals(parent.decision())
          || !parent.goal().equals(goal)
          || w.all().stream().anyMatch(c -> after.equals(c.after())))
        throw new IllegalArgumentException("선형 Stack의 마지막 Change를 지정하세요");
      if (parent.stack() != null) {
        if (stack != null && !stack.equals(parent.stack()))
          throw new IllegalArgumentException("Stack 불일치");
        stack = parent.stack();
      } else if (stack == null) stack = parent.id();
    }
    var c = new Change(id, goal, stack, after, null);
    String start = c.base(w.target);
    String representative = null;
    String fork = null;
    if (parent == null || parent.stack() == null) {
      git.git("fetch", "origin", "refs/heads/" + w.target);
      String tip = git.git("rev-parse", "FETCH_HEAD");
      if (stack == null) start = tip;
      else {
        var first = parent == null ? c : parent;
        if (!stack.equals(goal) && !stack.equals(first.id()))
          throw new IllegalArgumentException("Goal 또는 대표 Change ID가 필요합니다");
        representative = "stack/" + stack;
        fork = parent == null ? tip : git.git("merge-base", tip, parent.branch());
        git.git("branch", representative, fork);
      }
    }
    boolean created = false;
    try {
      git.git("worktree", "add", "-b", c.branch(), w.path(id).toString(), start);
      created = true;
      w.verify(c);
      w.save(c);
      if (parent != null && parent.stack() == null)
        w.save(new Change(parent.id(), goal, stack, null, parent.decision()));
    } catch (Exception failure) {
      if (created) {
        git.git("worktree", "remove", w.path(id).toString());
        git.git("update-ref", "-d", "refs/heads/" + c.branch(), git.git("rev-parse", start));
        Files.deleteIfExists(w.file(id));
      }
      if (representative != null) git.git("update-ref", "-d", "refs/heads/" + representative, fork);
      throw failure;
    }
    return w.path(id).toString();
  }
}
