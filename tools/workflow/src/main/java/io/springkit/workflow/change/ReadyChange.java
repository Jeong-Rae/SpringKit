package io.springkit.workflow.change;

import io.springkit.workflow.infra.Github;

public record ReadyChange(Github hub) {
  public String execute() throws Exception {
    return hub.gh("ready", hub.number());
  }
}
