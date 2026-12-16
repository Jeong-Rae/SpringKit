package io.springkit.workflow.change;

import io.springkit.workflow.domain.Change;
import io.springkit.workflow.infra.*;
import java.nio.file.*;
import java.util.*;

record AdvanceStack(Workspace w) {
  // 재시도 시에도 rebase 전의 각 분기점을 사용한다.
  record Step(String id, String head, String fork) {}

  void execute(Change first, String squash) throws Exception {
    var main = new Commands(w.root);
    var journal = w.dir.resolve(first.id() + ".stack");
    if (!Files.exists(journal)) {
      var steps = new ArrayList<Step>();
      var changes = w.all();
      String parent = first.id();
      while (true) {
        var previous = parent;
        var next = changes.stream().filter(c -> previous.equals(c.after())).findFirst();
        if (next.isEmpty()) break;
        var c = next.get();
        w.verify(c);
        w.clean(w.path(c.id()));
        String head = main.git("rev-parse", c.branch());
        String fork = main.git("merge-base", head, w.get(parent).branch());
        steps.add(new Step(c.id(), head, fork));
        parent = c.id();
      }
      var temp = Files.createTempFile(w.dir, "stack", ".tmp");
      Files.writeString(temp, Workspace.JSON.toJson(steps));
      Files.move(temp, journal, StandardCopyOption.ATOMIC_MOVE);
    }
    var steps = Workspace.JSON.fromJson(Files.readString(journal), Step[].class);
    String base = squash;
    for (int i = 0; i < steps.length; i++) {
      var step = steps[i];
      var c = w.get(step.id());
      w.verify(c);
      var at = new Commands(w.path(c.id()));
      w.clean(at.cwd());
      String head = at.git("rev-parse", "HEAD");
      if (head.equals(step.head())) at.git("rebase", "--onto", base, step.fork());
      at.git("merge-base", "--is-ancestor", base, "HEAD");
      var hub = Github.forChange(w, c);
      var pr = hub.find();
      if (pr != null && "OPEN".equals(pr.get("state").getAsString())) {
        String ref = "refs/heads/" + c.branch();
        var updated = at.git("rev-parse", "HEAD");
        if (!updated.equals(pr.get("headRefOid").getAsString())) {
          if (!step.head().equals(pr.get("headRefOid").getAsString()))
            throw new IllegalStateException("후속 PR에 동기화되지 않은 변경이 있습니다");
          at.git("push", "--force-with-lease=" + ref + ":" + step.head(), "origin", "HEAD:" + ref);
        }
        String id = pr.get("number").getAsString();
        String target = i == 0 ? w.target : c.base(w.target);
        if (!target.equals(pr.get("baseRefName").getAsString()))
          hub.gh("edit", id, "--base", target);
        var actual = hub.pr();
        if (!target.equals(actual.get("baseRefName").getAsString())
            || !updated.equals(actual.get("headRefOid").getAsString())
            || !hub.gh("diff", id, "--name-only")
                .lines()
                .sorted()
                .toList()
                .equals(at.git("diff", "--name-only", base, "HEAD").lines().sorted().toList()))
          throw new IllegalStateException("후속 PR Diff 확인 실패");
      }
      base = at.git("rev-parse", "HEAD");
    }
    if (!first.promoted()) {
      String branch = "stack/" + first.stack();
      if (main.run("git", "show-ref", "--verify", "--quiet", "refs/heads/" + branch).status()
          == 0) {
        String original = main.git("rev-parse", branch);
        main.git("merge-base", "--is-ancestor", original, squash);
        FinishChange.removeRemote(main, branch, original);
        main.git("update-ref", "-d", "refs/heads/" + branch, original);
      }
    }
    if (steps.length > 0) w.save(w.get(steps[0].id()).promote());
    Files.delete(journal);
  }
}
