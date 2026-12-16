package io.springkit.workflow.change;

import io.springkit.workflow.infra.Workspace;

public record DropChange(Workspace w) {
  public String execute(String id) throws Exception {
    var c = w.select(id);
    if (w.all().stream().anyMatch(child -> c.id().equals(child.after())))
      throw new IllegalStateException("후속 Change가 존재합니다");
    w.save(c.decide("drop"));
    return c.id() + " drop";
  }
}
