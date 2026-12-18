package io.lyghtkit.workflow.change;

import io.lyghtkit.workflow.infra.Workspace;

public record KeepChange(Workspace w) {
  public String execute(String id) throws Exception {
    var c = w.select(id);
    w.save(c.decide("keep"));
    return c.id() + " keep";
  }
}
