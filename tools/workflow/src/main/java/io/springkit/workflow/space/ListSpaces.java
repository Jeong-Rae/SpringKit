package io.springkit.workflow.space;

import io.springkit.workflow.infra.Workspace;

public record ListSpaces(Workspace w) {
  public String execute() throws Exception {
    var out = new StringBuilder();
    for (var c : w.all()) {
      out.append(c.goal() + " " + c.id() + " " + c.branch() + " " + w.path(c.id()));
      try {
        w.verify(c);
      } catch (Exception error) {
        out.append(" [확인 필요]");
      }
      if (c.stack() != null) out.append(" stack=" + c.stack());
      if (c.after() != null) out.append(" after=" + c.after());
      if (c.decision() != null) out.append(" " + c.decision());
      out.append("\n");
    }
    return out.toString().stripTrailing();
  }
}
