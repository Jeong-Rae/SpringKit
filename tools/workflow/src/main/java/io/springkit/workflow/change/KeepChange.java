package io.springkit.workflow.change;

import io.springkit.workflow.infra.Workspace;

public record KeepChange(Workspace w) {
  public String execute() throws Exception {
    var c = w.current();
    w.save(c.decide("keep"));
    return c.id() + " keep";
  }
}
